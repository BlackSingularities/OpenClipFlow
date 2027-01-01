package com.openclipflow.app.model

import java.util.Locale

/** Napisy w formacie SubRip (.srt): odczyt do napisów na osi czasu i zapis. */
object Srt {
    const val MAX_FILE_BYTES = 5 * 1024 * 1024
    private const val MAX_CUES = 5_000
    private val TIME = Regex("(?:(\\d{1,3}):)?(\\d{1,2}):(\\d{1,2})[,.](\\d{1,3})\\s*-->\\s*(?:(\\d{1,3}):)?(\\d{1,2}):(\\d{1,2})[,.](\\d{1,3})")
    private val TAG = Regex("</?[a-zA-Z][^>]*>|\\{\\\\[^}]*\\}")

    data class Cue(val startMs: Long, val endMs: Long, val text: String)

    /** UTF-8, a gdy plik nim nie jest – Windows-1250 (częste w starszych polskich napisach). */
    fun decodeText(bytes: ByteArray): String = runCatching {
        Charsets.UTF_8.newDecoder().decode(java.nio.ByteBuffer.wrap(bytes)).toString()
    }.getOrElse { String(bytes, charset("windows-1250")) }

    fun parse(text: String): List<Cue> {
        val lines = text.removePrefix("\uFEFF").replace("\r\n", "\n").replace('\r', '\n').split('\n')
        val out = mutableListOf<Cue>()
        var i = 0
        while (i < lines.size && out.size < MAX_CUES) {
            val m = TIME.find(lines[i++]) ?: continue
            val body = mutableListOf<String>()
            while (i < lines.size && lines[i].isNotBlank() && !TIME.containsMatchIn(lines[i])) body += lines[i++].replace(TAG, "").trim()
            // Brak pustej linii przed następnym napisem: ostatni wiersz to jego numer.
            if (i < lines.size && TIME.containsMatchIn(lines[i]) && body.lastOrNull()?.all(Char::isDigit) == true) body.removeAt(body.size - 1)
            val g = m.groupValues
            val start = time(g[1], g[2], g[3], g[4])
            val end = time(g[5], g[6], g[7], g[8])
            val content = body.filter { it.isNotEmpty() }.joinToString("\n")
            if (content.isNotEmpty() && end > start) out += Cue(start, end, content)
        }
        return out
    }

    private fun time(h: String, m: String, s: String, ms: String): Long =
        (h.toLongOrNull() ?: 0) * 3_600_000 + m.toLong() * 60_000 + s.toLong() * 1000 + ms.padEnd(3, '0').toLong()

    fun encode(titles: List<TitleClip>): String = titles.filter { it.text.isNotBlank() }.sortedBy { it.startMs }.mapIndexed { i, t ->
        "${i + 1}\n${stamp(t.startMs)} --> ${stamp(t.endMs)}\n${t.text.lines().filter { it.isNotBlank() }.joinToString("\n")}\n"
    }.joinToString("\n")

    private fun stamp(ms: Long) = String.format(Locale.ROOT, "%02d:%02d:%02d,%03d", ms / 3_600_000, ms / 60_000 % 60, ms / 1000 % 60, ms % 1000)
}
