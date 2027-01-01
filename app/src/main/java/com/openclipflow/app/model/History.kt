package com.openclipflow.app.model

import com.openclipflow.app.appLocale
import com.openclipflow.app.tr
import kotlinx.serialization.json.Json
import java.util.Locale

/** Historia zmian projektu (cofnij / ponów) – migawki niezmiennych obiektów, więc tania. */
class History(private val limit: Int = 120) {
    private val undo = ArrayDeque<Project>()
    private val redo = ArrayDeque<Project>()

    val canUndo: Boolean get() = undo.isNotEmpty()
    val canRedo: Boolean get() = redo.isNotEmpty()

    fun record(before: Project) {
        undo.addLast(before)
        while (undo.size > limit) undo.removeFirst()
        redo.clear()
    }

    fun undo(current: Project): Project? {
        val prev = undo.removeLastOrNull() ?: return null
        redo.addLast(current)
        return prev
    }

    fun redo(current: Project): Project? {
        val next = redo.removeLastOrNull() ?: return null
        undo.addLast(current)
        return next
    }

    fun clear() {
        undo.clear()
        redo.clear()
    }
}

object ProjectJson {
    val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        coerceInputValues = true
        prettyPrint = false
    }

    fun encode(p: Project): String = json.encodeToString(Project.serializer(), p)

    /** Największy przyjmowany plik projektu. */
    const val MAX_FILE_BYTES = 16 * 1024 * 1024

    /** Najdłuższy czas na osi i w źródle (doba) – dalej liczby z pliku przestają mieć sens. */
    private const val MAX_MS = 86_400_000L

    /**
     * Wczytuje projekt. Adresy, na które [allowSource] się nie zgadza, są czyszczone – klip zostaje
     * na osi jako brakujący plik, który można podmienić.
     */
    fun decode(text: String, allowSource: (String) -> Boolean = { true }): Project {
        val p = json.decodeFromString(Project.serializer(), text).normalized().withinLimits()
        return p.copy(assets = p.assets.map { if (it.uri.isEmpty() || allowSource(it.uri)) it else it.copy(uri = "") })
    }

    /** Nazwa pliku z biblioteki czcionek i LUT-ów bez możliwości wyjścia poza jej katalog. */
    fun safeFileName(name: String): String =
        name.takeIf { it.length <= 120 && !it.startsWith(".") && it.none { c -> c == '/' || c == '\\' || c.code < 32 } } ?: ""

    /** Sprowadza liczby z pliku do zakresów obsługiwanych przez silnik i usuwa powtórzone identyfikatory. */
    private fun Project.withinLimits(): Project = copy(
        name = name.take(200),
        settings = settings.copy(shortSide = settings.shortSide.coerceIn(240, 2160), fps = settings.fps.coerceIn(10, 60)),
        tracks = tracks.distinctBy { it.id },
        assets = assets.distinctBy { it.id }.map { a ->
            a.copy(
                durationMs = a.durationMs.coerceIn(if (a.isStill) 0 else 1, MAX_MS),
                width = a.width.coerceIn(0, 32_768),
                height = a.height.coerceIn(0, 32_768),
            )
        },
        clips = clips.distinctBy { it.id }.map { c ->
            val t = c.transform
            val r = t.region
            c.copy(
                startMs = c.startMs.coerceIn(0, MAX_MS),
                durationMs = c.durationMs.coerceIn(1, MAX_MS),
                sourceInMs = c.sourceInMs.coerceIn(0, MAX_MS),
                speed = c.speed.coerceIn(TimelineOps.MIN_SPEED, TimelineOps.MAX_SPEED),
                volume = c.volume.coerceIn(0f, 2f),
                opacity = c.opacity.coerceIn(0f, 1f),
                audioFadeInMs = c.audioFadeInMs.coerceIn(0, MAX_MS),
                audioFadeOutMs = c.audioFadeOutMs.coerceIn(0, MAX_MS),
                transitionMs = c.transitionMs.coerceIn(0, MAX_MS),
                dissolveInMs = c.dissolveInMs.coerceIn(0, MAX_MS),
                filterStrength = c.filterStrength.coerceIn(0f, 1f),
                lut = safeFileName(c.lut),
                lutStrength = c.lutStrength.coerceIn(0f, 1f),
                denoise = c.denoise.coerceIn(0f, 1f),
                chroma = c.chroma?.let { it.copy(similarity = it.similarity.coerceIn(0f, 1f), softness = it.softness.coerceIn(0f, 1f)) },
                keyframes = c.keyframes.take(1_000).map { k ->
                    Keyframe(k.atMs.coerceIn(-MAX_MS, MAX_MS), k.scale.coerceIn(0.05f, 10f), k.rotation.coerceIn(-3_600f, 3_600f), k.offsetX.coerceIn(-2f, 2f), k.offsetY.coerceIn(-2f, 2f), k.opacity.coerceIn(0f, 1f))
                }.distinctBy { it.atMs }.sortedBy { it.atMs },
                color = c.color.copy(hue = c.color.hue.coerceIn(-180f, 180f)),
                transform = t.copy(
                    scale = t.scale.coerceIn(0.05f, 10f),
                    offsetX = t.offsetX.coerceIn(-2f, 2f),
                    offsetY = t.offsetY.coerceIn(-2f, 2f),
                    rotation = t.rotation % 360f,
                    region = Frame(r.x.coerceIn(0f, 0.95f), r.y.coerceIn(0f, 0.95f), r.w.coerceIn(0.05f, 1f), r.h.coerceIn(0.05f, 1f)),
                ),
            )
        },
        titles = titles.distinctBy { it.id }.map { t ->
            t.copy(
                text = t.text.take(5_000),
                startMs = t.startMs.coerceIn(0, MAX_MS),
                durationMs = t.durationMs.coerceIn(1, MAX_MS),
                x = t.x.coerceIn(0f, 1f),
                y = t.y.coerceIn(0f, 1f),
                size = t.size.coerceIn(0.01f, 0.5f),
                animationMs = t.animationMs.coerceIn(0, MAX_MS),
                font = safeFileName(t.font),
            )
        },
        markers = markers.distinctBy { it.id }.map { it.copy(timeMs = it.timeMs.coerceIn(0, MAX_MS)) },
    )

    /** Po wczytaniu: zawsze jest główna ścieżka wideo i co najmniej jedna audio. */
    fun Project.normalized(): Project {
        var tracks = tracks
        if (tracks.none { it.kind == TrackKind.VIDEO }) tracks = listOf(Track(Project.MAIN_TRACK, TrackKind.VIDEO, tr("Wideo", "Video"))) + tracks
        if (tracks.none { it.kind == TrackKind.AUDIO }) tracks = tracks + Track("a1", TrackKind.AUDIO, "Audio")
        val trackIds = tracks.map { it.id }.toSet()
        val assetIds = assets.map { it.id }.toSet()
        val audioTrackIds = tracks.filter { it.kind == TrackKind.AUDIO }.map { it.id }.toSet()
        val byId = assets.associateBy { it.id }
        // Projekty sprzed 1.2: wideo na ścieżce audio = wyodrębniony dźwięk.
        val fixed = clips.filter { it.trackId in trackIds && it.assetId in assetIds }.map { c ->
            if (c.trackId in audioTrackIds && byId[c.assetId]?.kind == MediaKind.VIDEO && !c.audioOnly) c.copy(audioOnly = true) else c
        }
        return copy(tracks = tracks, clips = fixed)
    }
}

object TimeFormat {
    /** 1:23.45 – minuty, sekundy, setne; od godziny: 1:02:03. */
    fun short(ms: Long): String {
        val total = ms.coerceAtLeast(0)
        val h = total / 3_600_000
        val m = (total / 60_000) % 60
        val s = (total / 1000) % 60
        val cs = (total % 1000) / 10
        return if (h > 0) String.format(Locale.ROOT, "%d:%02d:%02d", h, m, s)
        else String.format(Locale.ROOT, "%d:%02d.%02d", m, s, cs)
    }

    /** Kod czasowy z numerem klatki: 00:01:23:12. */
    fun timecode(ms: Long, fps: Int): String {
        val total = ms.coerceAtLeast(0)
        val f = ((total % 1000) * fps / 1000).toInt()
        val s = (total / 1000) % 60
        val m = (total / 60_000) % 60
        val h = total / 3_600_000
        return String.format(Locale.ROOT, "%02d:%02d:%02d:%02d", h, m, s, f)
    }

    /** Długość do opisu: „12,5 s”, „3 min 05 s”. */
    fun duration(ms: Long): String {
        val s = ms / 1000.0
        return if (s < 60) String.format(appLocale, "%.1f s", s)
        else String.format(Locale.ROOT, "%d min %02d s", (ms / 60_000), (ms / 1000) % 60)
    }

    fun bytes(b: Long): String = when {
        b >= 1L shl 30 -> String.format(appLocale, "%.2f GB", b / (1L shl 30).toDouble())
        b >= 1L shl 20 -> String.format(appLocale, "%.1f MB", b / (1L shl 20).toDouble())
        b >= 1L shl 10 -> String.format(appLocale, "%d kB", b / (1L shl 10))
        else -> "$b B"
    }

    /** Czas jednej klatki w ms (do kroków klatka po klatce). */
    fun frameMs(fps: Int): Long = (1000.0 / fps.coerceAtLeast(1)).toLong().coerceAtLeast(1)
}
