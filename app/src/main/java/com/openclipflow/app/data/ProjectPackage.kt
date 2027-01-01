package com.openclipflow.app.data

import com.openclipflow.app.tr
import android.content.Context
import android.net.Uri
import com.openclipflow.app.engine.CubeLut
import com.openclipflow.app.engine.Library
import com.openclipflow.app.model.Project
import com.openclipflow.app.model.ProjectJson
import com.openclipflow.app.model.newId
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** Projekt w jednym pliku .ocfz (ZIP): oś czasu razem z filmami, zdjęciami, dźwiękiem, czcionkami i LUT-ami. */
object ProjectPackage {
    private const val PROJECT = "project.json"
    private const val MAX_ENTRIES = 5_000
    private val MEDIA = Regex("media/[A-Za-z0-9._-]{1,100}")

    /** Zwraca liczbę plików, których nie udało się dołączyć. */
    fun write(context: Context, store: ProjectStore, project: Project, output: OutputStream): Int {
        var missing = 0
        ZipOutputStream(output.buffered(256 * 1024)).use { zip ->
            // Filmy i zdjęcia są już skompresowane.
            zip.setLevel(Deflater.NO_COMPRESSION)
            val names = project.assets.mapIndexed { i, a -> a.id to "media/$i${store.extension(a.name)}" }.toMap()
            zip.entry(PROJECT) { it.write(ProjectJson.encode(project.copy(assets = project.assets.map { a -> a.copy(uri = names.getValue(a.id)) })).toByteArray()) }
            project.assets.forEach { a ->
                val input = runCatching { context.contentResolver.openInputStream(Uri.parse(a.uri)) }.getOrNull()
                if (input == null) missing++ else input.use { src -> zip.entry(names.getValue(a.id)) { src.copyTo(it, 256 * 1024) } }
            }
            project.titles.map { it.font }.filter { it.isNotEmpty() }.distinct().forEach { zip.file("fonts/$it", File(Library.fontDir, it)) }
            project.clips.map { it.lut }.filter { it.isNotEmpty() }.distinct().forEach { zip.file("luts/$it", File(Library.lutDir, it)) }
        }
        return missing
    }

    private fun ZipOutputStream.entry(name: String, body: (OutputStream) -> Unit) {
        putNextEntry(ZipEntry(name))
        body(this)
        closeEntry()
    }

    private fun ZipOutputStream.file(name: String, f: File) {
        if (f.isFile) entry(name) { out -> f.inputStream().use { it.copyTo(out) } }
    }

    /** Nazwa wpisu, którą wolno rozpakować: bez podkatalogów i wychodzenia poza bibliotekę. */
    fun isSafeEntry(name: String): Boolean = name == PROJECT || (MEDIA.matches(name) && ".." !in name) ||
        listOf("fonts/", "luts/").any { name.startsWith(it) && ProjectJson.safeFileName(name.removePrefix(it)).isNotEmpty() }

    /** Rozpakowuje paczkę (bywa cudza): znane nazwy, limity, własne nazwy plików na dysku. */
    fun read(store: ProjectStore, input: InputStream): Project {
        var json: String? = null
        val media = mutableMapOf<String, File>()
        val fonts = mutableMapOf<String, String>()
        val luts = mutableMapOf<String, String>()
        try {
            ZipInputStream(input).use { zip ->
                var count = 0
                while (true) {
                    val e = zip.nextEntry ?: break
                    if (++count > MAX_ENTRIES) error(tr("Za dużo plików w paczce", "Too many files in the package"))
                    val name = e.name
                    if (e.isDirectory || !isSafeEntry(name)) continue
                    when {
                        name == PROJECT -> json = zip.readLimited(ProjectJson.MAX_FILE_BYTES).decodeToString()
                        name.startsWith("media/") -> if (name !in media) {
                            val f = File(store.mediaDir, newId() + store.extension(name))
                            media[name] = f
                            store.copyLimited(zip, f)
                        }
                        name.startsWith("fonts/") -> name.removePrefix("fonts/").let { fonts[it] = Library.store(Library.fontDir, it, zip.readLimited(32 * 1024 * 1024)) }
                        else -> name.removePrefix("luts/").let { luts[it] = Library.store(Library.lutDir, it, zip.readLimited(CubeLut.MAX_FILE_BYTES)) }
                    }
                }
            }
            // Jedyne dozwolone adresy to pliki z tej paczki.
            val p = ProjectJson.decode(json ?: error(tr("Brak projektu w paczce", "The package contains no project"))) { it in media }
            return p.copy(
                assets = p.assets.map { a -> a.copy(uri = media[a.uri]?.let { Uri.fromFile(it).toString() } ?: "") },
                titles = p.titles.map { it.copy(font = fonts[it.font] ?: "") },
                clips = p.clips.map { it.copy(lut = luts[it.lut] ?: "") },
            )
        } catch (e: Exception) {
            media.values.forEach { it.delete() }
            throw e
        }
    }
}
