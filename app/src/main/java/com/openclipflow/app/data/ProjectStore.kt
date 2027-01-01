package com.openclipflow.app.data

import com.openclipflow.app.tr
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.openclipflow.app.model.ExportSettings
import com.openclipflow.app.model.Project
import com.openclipflow.app.model.ProjectJson
import com.openclipflow.app.model.newId
import kotlinx.serialization.Serializable
import java.io.File
import java.io.InputStream

/** Krótki opis projektu na ekran główny (bez wczytywania całej osi czasu). */
@Serializable
data class ProjectSummary(
    val id: String,
    val name: String,
    val updatedAt: Long,
    val durationMs: Long,
    val clipCount: Int,
    val aspect: String,
)

/**
 * Projekty jako pliki JSON w pamięci aplikacji (projects/<id>.json) z miniaturą (<id>.jpg).
 * Zapis atomowy: najpierw plik tymczasowy, potem zamiana – przerwany zapis nie psuje projektu.
 */
class ProjectStore(private val context: Context) {
    private val dir = File(context.filesDir, "projects").apply { mkdirs() }

    /** Kopie plików: z „Udostępnij”, z paczek projektów i odwrócone ujęcia. */
    val mediaDir = File(context.filesDir, "media").apply { mkdirs() }

    /** Jedyne katalogi aplikacji z materiałami projektów: nagrania lektora, stop-klatki i kopie plików. */
    private val ownMedia = listOf(File(context.filesDir, "voice"), File(context.filesDir, "frames"), mediaDir)
    private val ownAuthority = context.packageName + ".files"

    private fun ownMediaFile(uri: String): File? = runCatching {
        val u = Uri.parse(uri)
        if (u.scheme != "file") return null
        File(u.path ?: return null).canonicalFile.takeIf { f -> ownMedia.any { it.canonicalFile == f.parentFile } }
    }.getOrNull()

    /**
     * Czy projekt może odwoływać się do tego adresu. Plik projektu bywa cudzy, więc dozwolone są
     * tylko pliki udostępnione przez system (content://) i własne nagrania – żadnych adresów
     * sieciowych ani innych prywatnych plików aplikacji.
     */
    fun isAllowedSource(uri: String): Boolean = isForeignContent(Uri.parse(uri)) || ownMediaFile(uri) != null

    /** Adres content:// innej aplikacji (jedyny rodzaj przyjmowany z „Udostępnij”). */
    fun isForeignContent(uri: Uri): Boolean = uri.scheme == "content" && uri.authority?.substringAfterLast('@') != ownAuthority

    /**
     * Usuwa nagrania, stop-klatki i kopie plików, których nie używa żaden zapisany projekt ani [inUse].
     * Gdy któregoś projektu nie da się odczytać, nie usuwa niczego.
     */
    fun deleteUnusedRecordings(inUse: List<String>) {
        val used = inUse.mapNotNull(::ownMediaFile).toMutableSet()
        val uris = inUse.toMutableSet()
        dir.listFiles { f -> f.extension == "json" }.orEmpty().forEach { f ->
            val p = runCatching { ProjectJson.decode(f.readText()) }.getOrNull() ?: return
            p.assets.mapNotNullTo(used) { ownMediaFile(it.uri) }
            p.assets.mapTo(uris) { it.uri }
        }
        // System pozwala trzymać ograniczoną liczbę trwałych dostępów – niepotrzebne oddajemy.
        context.contentResolver.persistedUriPermissions.filter { it.uri.toString() !in uris }.forEach {
            runCatching { context.contentResolver.releasePersistableUriPermission(it.uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        }
        ownMedia.flatMap { it.listFiles().orEmpty().toList() }.forEach { if (it.canonicalFile !in used) it.delete() }
    }

    /** Kopiuje plik do pamięci aplikacji (gdy dostęp do oryginału jest tylko chwilowy) i zwraca jego nowy adres. */
    fun copyMedia(uri: Uri, name: String): Uri {
        val target = File(mediaDir, newId() + extension(name))
        try {
            context.contentResolver.openInputStream(uri)?.use { copyLimited(it, target) } ?: error(tr("Nie można odczytać pliku", "Can't read the file"))
        } catch (e: Exception) {
            target.delete()
            throw e
        }
        return Uri.fromFile(target)
    }

    fun extension(name: String): String = name.substringAfterLast('.', "").lowercase().takeIf { it.length in 1..5 && it.all { c -> c in 'a'..'z' || c in '0'..'9' } }?.let { ".$it" } ?: ""

    /** Kopiowanie z kontrolą wolnego miejsca w trakcie – rozmiar źródła bywa nieznany. */
    fun copyLimited(input: InputStream, target: File) {
        target.outputStream().use { out ->
            val buf = ByteArray(256 * 1024)
            var sinceCheck = MIN_FREE
            while (true) {
                if (sinceCheck >= 16L * 1024 * 1024) {
                    if (mediaDir.usableSpace < MIN_FREE) error(tr("Za mało wolnego miejsca", "Not enough free space"))
                    sinceCheck = 0
                }
                val n = input.read(buf)
                if (n < 0) break
                out.write(buf, 0, n)
                sinceCheck += n
            }
        }
    }

    private fun file(id: String) = File(dir, "$id.json")
    fun thumbFile(id: String) = File(dir, "$id.jpg")

    fun list(): List<ProjectSummary> = dir.listFiles { f -> f.extension == "json" }.orEmpty()
        .mapNotNull { f -> runCatching { summary(ProjectJson.decode(f.readText())) }.getOrNull() }
        .sortedByDescending { it.updatedAt }

    fun summary(p: Project) = ProjectSummary(p.id, p.name, p.updatedAt, p.durationMs, p.clips.size + p.titles.size, p.settings.aspect.label)

    fun load(id: String): Project? = runCatching { ProjectJson.decode(file(id).readText(), ::isAllowedSource) }.getOrNull()

    @Synchronized
    fun save(p: Project) {
        val tmp = File(dir, "${p.id}.json.tmp")
        tmp.writeText(ProjectJson.encode(p))
        if (!tmp.renameTo(file(p.id))) {
            file(p.id).delete()
            tmp.renameTo(file(p.id))
        }
    }

    fun saveThumb(id: String, bmp: Bitmap) = runCatching {
        thumbFile(id).outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 82, it) }
    }

    fun thumb(id: String): Bitmap? = thumbFile(id).takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.path) }

    fun delete(id: String) {
        file(id).delete()
        thumbFile(id).delete()
    }

    fun duplicate(id: String): Project? {
        val p = load(id) ?: return null
        val now = System.currentTimeMillis()
        val copy = p.copy(id = newId(), name = p.name + tr(" (kopia)", " (copy)"), createdAt = now, updatedAt = now)
        save(copy)
        thumbFile(id).takeIf { it.exists() }?.copyTo(thumbFile(copy.id), overwrite = true)
        return copy
    }

    fun rename(id: String, name: String) {
        val p = load(id) ?: return
        save(p.copy(name = name, updatedAt = System.currentTimeMillis()))
    }

    private companion object {
        const val MIN_FREE = 200L * 1024 * 1024
    }
}

/** Odczyt całości strumienia, ale najwyżej [limit] bajtów (ochrona pamięci przed obcym plikiem). */
fun InputStream.readLimited(limit: Int): ByteArray {
    val out = java.io.ByteArrayOutputStream()
    val buf = ByteArray(64 * 1024)
    while (true) {
        val n = read(buf)
        if (n < 0) return out.toByteArray()
        if (out.size() + n > limit) error(tr("Plik jest za duży", "The file is too large"))
        out.write(buf, 0, n)
    }
}

/** Ustawienia aplikacji (SharedPreferences). */
class AppSettings(context: Context) {
    private val prefs = context.getSharedPreferences("openclipflow", Context.MODE_PRIVATE)

    var haptics: Boolean
        get() = prefs.getBoolean("haptics", true)
        set(v) = prefs.edit().putBoolean("haptics", v).apply()

    var autoUpdateCheck: Boolean
        get() = prefs.getBoolean("autoUpdate", true)
        set(v) = prefs.edit().putBoolean("autoUpdate", v).apply()

    var showSafeArea: Boolean
        get() = prefs.getBoolean("safeArea", false)
        set(v) = prefs.edit().putBoolean("safeArea", v).apply()

    var showWaveforms: Boolean
        get() = prefs.getBoolean("waveforms", true)
        set(v) = prefs.edit().putBoolean("waveforms", v).apply()

    var rippleDelete: Boolean
        get() = prefs.getBoolean("ripple", true)
        set(v) = prefs.edit().putBoolean("ripple", v).apply()

    var export: ExportSettings
        get() = runCatching { ProjectJson.json.decodeFromString(ExportSettings.serializer(), prefs.getString("export", null)!!) }.getOrDefault(ExportSettings())
        set(v) = prefs.edit().putString("export", ProjectJson.json.encodeToString(ExportSettings.serializer(), v)).apply()

    /** Pytanie o powiadomienia pojawia się samo tylko raz. */
    var askedNotifications: Boolean
        get() = prefs.getBoolean("askedNotifications", false)
        set(v) = prefs.edit().putBoolean("askedNotifications", v).apply()

    var lastUpdateCheck: Long
        get() = prefs.getLong("lastUpdateCheck", 0L)
        set(v) = prefs.edit().putLong("lastUpdateCheck", v).apply()
}
