package com.openclipflow.app.update

import com.openclipflow.app.tr
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull
import java.io.File

data class ReleaseInfo(
    val version: String,
    val notes: String,
    val assetUrl: String,
    val sizeBytes: Long,
    val pageUrl: String,
)

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Available(val info: ReleaseInfo) : UpdateState
    data class Downloading(val info: ReleaseInfo, val progress: Float) : UpdateState
    data class Ready(val info: ReleaseInfo, val file: File) : UpdateState
    data class Installing(val info: ReleaseInfo) : UpdateState
    data class Failed(val message: String) : UpdateState
}

object Updates {
    private val VERSION = Regex("\\d{1,6}(\\.\\d{1,6}){1,3}(-[A-Za-z0-9.]{1,20})?")

    /** Najnowsze wydanie z odpowiedzi GitHub API (plik .apk z wydania). */
    fun parseRelease(json: String, assetSuffix: String = ".apk"): ReleaseInfo {
        val o = Json.parseToJsonElement(json).jsonObject
        fun JsonObject.str(k: String) = (get(k) as? JsonPrimitive)?.takeIf { it.isString }?.content ?: ""
        var url = ""
        var size = 0L
        for (e in o["assets"] as? JsonArray ?: JsonArray(emptyList())) {
            val a = e as? JsonObject ?: continue
            if (a.str("name").endsWith(assetSuffix)) {
                url = a.str("browser_download_url")
                size = (a["size"] as? JsonPrimitive)?.longOrNull ?: 0L
                break
            }
        }
        if (url.isEmpty()) error(tr("Wydanie nie zawiera pliku APK", "The release contains no APK file"))
        if (!url.startsWith("https://")) error(tr("Nieprawidłowy adres aktualizacji", "Invalid update address"))
        // Numer trafia do nazwy pliku, więc nie może zawierać niczego poza wersją.
        val version = o.str("tag_name").removePrefix("v")
        if (!VERSION.matches(version)) error(tr("Nieprawidłowy numer wersji", "Invalid version number"))
        return ReleaseInfo(
            version = version,
            notes = "",
            assetUrl = url,
            sizeBytes = size,
            pageUrl = "",
        )
    }

    /** Porównanie numeryczne wersji „1.1.12” > „1.1.9”; przyrostki typu „-dev” są pomijane. */
    fun isNewer(remote: String, local: String): Boolean {
        fun parts(v: String) = v.substringBefore('-').split('.').mapNotNull { it.toIntOrNull() }
        val r = parts(remote)
        val l = parts(local)
        for (i in 0 until maxOf(r.size, l.size)) {
            val a = r.getOrElse(i) { 0 }
            val b = l.getOrElse(i) { 0 }
            if (a != b) return a > b
        }
        return false
    }
}
