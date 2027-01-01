package com.openclipflow.app.model

import com.openclipflow.app.tr
import kotlinx.serialization.Serializable
import java.util.UUID
import kotlin.math.roundToLong

fun newId(): String = UUID.randomUUID().toString()

@Serializable
enum class MediaKind { VIDEO, AUDIO, IMAGE }

/** Plik źródłowy w bibliotece projektu (URI z trwałym dostępem albo kopia w pamięci aplikacji). */
@Serializable
data class MediaAsset(
    val id: String = newId(),
    val uri: String,
    val name: String,
    val kind: MediaKind,
    val durationMs: Long,
    val width: Int = 0,
    val height: Int = 0,
    val rotation: Int = 0,
    val hasAudio: Boolean = kind != MediaKind.IMAGE,
    val sizeBytes: Long = 0,
    val frameRate: Float = 0f,
    val addedAt: Long = System.currentTimeMillis(),
) {
    /** Wymiary po uwzględnieniu obrotu z metadanych (np. pionowe nagranie z telefonu). */
    val displayWidth: Int get() = if (rotation % 180 != 0) height else width
    val displayHeight: Int get() = if (rotation % 180 != 0) width else height

    /** Zdjęcia można rozciągać dowolnie; wideo i audio mają skończoną długość. */
    val isStill: Boolean get() = kind == MediaKind.IMAGE
}

@Serializable
enum class TrackKind { VIDEO, AUDIO }

@Serializable
data class Track(
    val id: String = newId(),
    val kind: TrackKind,
    val name: String,
    val muted: Boolean = false,
    val locked: Boolean = false,
    val hidden: Boolean = false,
    /** Ścieżka audio przycisza się, gdy gra inna ścieżka audio (muzyka pod lektorem). */
    val duck: Boolean = false,
)

/** Gotowe filtry kolorystyczne (macierze RGB + nasycenie). */
@Serializable
enum class FilterPreset(val label: String) {
    NONE(tr("Brak", "None")),
    VIVID(tr("Żywy", "Vivid")),
    WARM(tr("Ciepły", "Warm")),
    COOL(tr("Chłodny", "Cool")),
    TEAL_ORANGE(tr("Kino", "Cinema")),
    VINTAGE("Retro"),
    SEPIA("Sepia"),
    FADE(tr("Wyblakły", "Faded")),
    MONO(tr("Cz-b", "B&W")),
    NOIR("Noir"),
}

@Serializable
data class ColorAdjust(
    /** -1..1 */
    val brightness: Float = 0f,
    /** -1..1 */
    val contrast: Float = 0f,
    /** -1..1 */
    val saturation: Float = 0f,
    /** Przesunięcie barwy w stopniach, -180..180. */
    val hue: Float = 0f,
    /** -1 (zimno) .. 1 (ciepło) */
    val temperature: Float = 0f,
    /** Rozmycie: 0..1 (sigma do 20 px). */
    val blur: Float = 0f,
) {
    val isIdentity: Boolean get() = this == ColorAdjust()
}

@Serializable
enum class KenBurns(val label: String) { NONE(tr("Brak", "None")), ZOOM_IN(tr("Przybliżenie", "Zoom in")), ZOOM_OUT(tr("Oddalenie", "Zoom out")), PAN_LEFT(tr("Panorama ←", "Pan ←")), PAN_RIGHT(tr("Panorama →", "Pan →")) }

/** Prostokąt w kadrze sekwencji (ułamki 0..1 od lewego górnego rogu). */
@Serializable
data class Frame(val x: Float = 0f, val y: Float = 0f, val w: Float = 1f, val h: Float = 1f) {
    val isFull: Boolean get() = x <= 0.0001f && y <= 0.0001f && w >= 0.9999f && h >= 0.9999f

    companion object {
        val FULL = Frame()
    }
}

/** Gotowe układy ekranu dla kilku ścieżek wideo naraz. */
enum class LayoutPreset(val label: String, val frame: Frame) {
    FULL(tr("Pełny kadr", "Full frame"), Frame.FULL),
    LEFT(tr("Lewa połowa", "Left half"), Frame(0f, 0f, 0.5f, 1f)),
    RIGHT(tr("Prawa połowa", "Right half"), Frame(0.5f, 0f, 0.5f, 1f)),
    TOP(tr("Górna połowa", "Top half"), Frame(0f, 0f, 1f, 0.5f)),
    BOTTOM(tr("Dolna połowa", "Bottom half"), Frame(0f, 0.5f, 1f, 0.5f)),
    Q_TL(tr("Ćwiartka ↖", "Quarter ↖"), Frame(0f, 0f, 0.5f, 0.5f)),
    Q_TR(tr("Ćwiartka ↗", "Quarter ↗"), Frame(0.5f, 0f, 0.5f, 0.5f)),
    Q_BL(tr("Ćwiartka ↙", "Quarter ↙"), Frame(0f, 0.5f, 0.5f, 0.5f)),
    Q_BR(tr("Ćwiartka ↘", "Quarter ↘"), Frame(0.5f, 0.5f, 0.5f, 0.5f)),
    PIP_TL(tr("Okienko ↖", "Window ↖"), Frame(0.04f, 0.05f, 0.34f, 0.34f)),
    PIP_TR(tr("Okienko ↗", "Window ↗"), Frame(0.62f, 0.05f, 0.34f, 0.34f)),
    PIP_BL(tr("Okienko ↙", "Window ↙"), Frame(0.04f, 0.61f, 0.34f, 0.34f)),
    PIP_BR(tr("Okienko ↘", "Window ↘"), Frame(0.62f, 0.61f, 0.34f, 0.34f)),
    ;

    companion object {
        fun of(f: Frame): LayoutPreset? = entries.firstOrNull { it.frame == f }
    }
}

/** Ekran dzielony: układ dla dwóch ujęć naraz (główna ścieżka + ścieżka nad nią). */
enum class SplitLayout(val label: String, val main: LayoutPreset, val upper: LayoutPreset) {
    SIDE_BY_SIDE(tr("Obok siebie", "Side by side"), LayoutPreset.LEFT, LayoutPreset.RIGHT),
    STACKED(tr("Jeden nad drugim", "Stacked"), LayoutPreset.TOP, LayoutPreset.BOTTOM),
    PIP(tr("Obraz w obrazie", "Picture in picture"), LayoutPreset.FULL, LayoutPreset.PIP_BR),
    PIP_TOP(tr("Okienko u góry", "Window at the top"), LayoutPreset.FULL, LayoutPreset.PIP_TR),
    RESET(tr("Bez podziału", "No split"), LayoutPreset.FULL, LayoutPreset.FULL),
}

@Serializable
data class Transform(
    val scale: Float = 1f,
    /** Stopnie, zgodnie z ruchem wskazówek zegara. */
    val rotation: Float = 0f,
    /** Przesunięcie w ułamkach kadru: -1..1 (0 = środek). */
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val flipH: Boolean = false,
    val flipV: Boolean = false,
    /** Wypełnij kadr (przytnij) zamiast zmieścić z pasami. */
    val fill: Boolean = false,
    val kenBurns: KenBurns = KenBurns.NONE,
    /** Obszar kadru, w którym leży klip (układy: ekran dzielony, okienko). */
    val region: Frame = Frame.FULL,
) {
    val isIdentity: Boolean get() = this == Transform()
}

@Serializable
enum class Transition(val label: String) { NONE(tr("Brak", "None")), FADE_BLACK(tr("Przez czerń", "Through black")), FADE_WHITE(tr("Przez biel", "Through white")), ZOOM("Zoom"), SLIDE(tr("Wjazd", "Slide")) }

/**
 * Klatka kluczowa: położenie, skala, obrót i krycie klipu w chwili [atMs] od jego początku.
 * Może leżeć poza klipem (po przycięciu) – nadal wyznacza wtedy tor ruchu.
 */
@Serializable
data class Keyframe(
    val atMs: Long,
    val scale: Float = 1f,
    val rotation: Float = 0f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val opacity: Float = 1f,
)

/** Usuwanie jednolitego tła (zielony ekran). */
@Serializable
data class ChromaKey(
    val color: Int = 0xFF00FF00.toInt(),
    /** Zakres usuwanego koloru, 0..1. */
    val similarity: Float = 0.35f,
    /** Miękkość krawędzi, 0..1. */
    val softness: Float = 0.15f,
)

/**
 * Klip na osi czasu. [startMs]/[durationMs] – położenie na osi (czas wyjściowy),
 * [sourceInMs] – początek fragmentu w pliku źródłowym, [speed] – tempo odtwarzania.
 * Fragment źródła zajmuje durationMs × speed.
 */
@Serializable
data class Clip(
    val id: String = newId(),
    val assetId: String,
    val trackId: String,
    val startMs: Long,
    val durationMs: Long,
    val sourceInMs: Long = 0,
    val speed: Float = 1f,
    /** 0..2 (100% = 1). */
    val volume: Float = 1f,
    val muted: Boolean = false,
    val audioFadeInMs: Long = 0,
    val audioFadeOutMs: Long = 0,
    val transitionIn: Transition = Transition.NONE,
    val transitionOut: Transition = Transition.NONE,
    val transitionMs: Long = 600,
    /**
     * Przenikanie z poprzedniego klipu głównej ścieżki (ms, 0 = twarde cięcie). Oś czasu się nie
     * zmienia – przenikanie korzysta z zapasu materiału przed wejściem tego klipu i/lub za
     * wyjściem poprzedniego (patrz [Dissolves]).
     */
    val dissolveInMs: Long = 0,
    val filter: FilterPreset = FilterPreset.NONE,
    val filterStrength: Float = 1f,
    val color: ColorAdjust = ColorAdjust(),
    val transform: Transform = Transform(),
    /** Krycie warstwy (ścieżki nakładek). */
    val opacity: Float = 1f,
    /** Sam dźwięk wyodrębniony z nagrania wideo (leży na ścieżce audio). */
    val audioOnly: Boolean = false,
    /** Ruch w czasie; puste = stały kadr z [transform] i [opacity]. */
    val keyframes: List<Keyframe> = emptyList(),
    val chroma: ChromaKey? = null,
    /** Plik LUT (.cube) z biblioteki aplikacji. */
    val lut: String = "",
    val lutStrength: Float = 1f,
    /** Redukcja szumu tła, 0..1. */
    val denoise: Float = 0f,
) {
    val endMs: Long get() = startMs + durationMs
    val sourceDurationMs: Long get() = (durationMs * speed).roundToLong()
    val sourceOutMs: Long get() = sourceInMs + sourceDurationMs

    /** Położenie, skala, obrót i krycie w chwili [localMs] od początku klipu. */
    fun poseAt(localMs: Long): Keyframe {
        if (keyframes.isEmpty()) return Keyframe(localMs, transform.scale, transform.rotation, transform.offsetX, transform.offsetY, opacity)
        val next = keyframes.indexOfFirst { it.atMs > localMs }
        if (next == 0) return keyframes.first()
        if (next < 0) return keyframes.last()
        val a = keyframes[next - 1]
        val b = keyframes[next]
        val x = (localMs - a.atMs).toFloat() / (b.atMs - a.atMs)
        val k = x * x * (3 - 2 * x)
        fun mix(p: Float, q: Float) = p + (q - p) * k
        return Keyframe(localMs, mix(a.scale, b.scale), mix(a.rotation, b.rotation), mix(a.offsetX, b.offsetX), mix(a.offsetY, b.offsetY), mix(a.opacity, b.opacity))
    }

    fun transformAt(localMs: Long): Transform {
        if (keyframes.isEmpty()) return transform
        val k = poseAt(localMs)
        return transform.copy(scale = k.scale, rotation = k.rotation, offsetX = k.offsetX, offsetY = k.offsetY)
    }

    fun keyframeNear(localMs: Long): Keyframe? = keyframes.filter { kotlin.math.abs(it.atMs - localMs) <= KEYFRAME_SNAP_MS }.minByOrNull { kotlin.math.abs(it.atMs - localMs) }

    /** Zmiana kadru w chwili [localMs]: klip z klatkami kluczowymi dostaje klatkę w tym miejscu, zwykły – stały kadr. */
    fun withPose(localMs: Long, t: Transform, opacity: Float = poseAt(localMs).opacity): Clip =
        if (keyframes.isEmpty()) copy(transform = t, opacity = opacity) else copy(transform = t).withKeyframe(localMs, t, opacity)

    fun withKeyframe(localMs: Long, t: Transform = transformAt(localMs), opacity: Float = poseAt(localMs).opacity): Clip {
        val old = keyframeNear(localMs)
        val k = Keyframe(old?.atMs ?: localMs, t.scale, t.rotation, t.offsetX, t.offsetY, opacity)
        return copy(keyframes = (keyframes.filter { it != old } + k).sortedBy { it.atMs })
    }

    /** Usunięcie ostatniej klatki zostawia jej kadr jako stały. */
    fun withoutKeyframe(k: Keyframe): Clip {
        val rest = keyframes - k
        return if (rest.isEmpty()) copy(transform = transformAt(k.atMs), opacity = k.opacity, keyframes = rest) else copy(keyframes = rest)
    }

    fun shiftKeyframes(deltaMs: Long): Clip = if (keyframes.isEmpty() || deltaMs == 0L) this else copy(keyframes = keyframes.map { it.copy(atMs = it.atMs + deltaMs) })

    companion object {
        const val KEYFRAME_SNAP_MS = 60L
    }
}

@Serializable
enum class TitleStyle(val label: String) { PLAIN(tr("Zwykły", "Plain")), SHADOW(tr("Cień", "Shadow")), BOX(tr("Tło", "Box")), OUTLINE(tr("Kontur", "Outline")), LOWER_THIRD(tr("Belka", "Lower third")), SUBTITLE(tr("Napisy", "Subtitles")) }

@Serializable
enum class TitleAnimation(val label: String) { NONE(tr("Brak", "None")), FADE(tr("Zanikanie", "Fade")), SLIDE_UP(tr("Wjazd", "Slide")), POP(tr("Wyskok", "Pop")), TYPEWRITER(tr("Maszyna", "Typewriter")) }

@Serializable
enum class TitleAlign { START, CENTER, END }

/** Napis na ścieżce tekstu. Pozycja i rozmiar względne do kadru, więc działają w każdej rozdzielczości. */
@Serializable
data class TitleClip(
    val id: String = newId(),
    val text: String,
    val startMs: Long,
    val durationMs: Long = 3000,
    /** Środek napisu w kadrze, 0..1. */
    val x: Float = 0.5f,
    val y: Float = 0.5f,
    /** Wysokość liter jako ułamek wysokości kadru. */
    val size: Float = 0.07f,
    val color: Int = 0xFFFFFFFF.toInt(),
    val accent: Int = 0xCC000000.toInt(),
    val style: TitleStyle = TitleStyle.SHADOW,
    val bold: Boolean = true,
    val italic: Boolean = false,
    val align: TitleAlign = TitleAlign.CENTER,
    val animation: TitleAnimation = TitleAnimation.FADE,
    val animationMs: Long = 400,
    /** Plik czcionki z biblioteki aplikacji; puste = systemowa. */
    val font: String = "",
) {
    val endMs: Long get() = startMs + durationMs
}

@Serializable
data class Marker(
    val id: String = newId(),
    val timeMs: Long,
    val label: String = "",
    val color: Int = 0xFFFFD54F.toInt(),
)

@Serializable
enum class AspectRatio(val label: String, val w: Int, val h: Int) {
    WIDE("16:9", 16, 9),
    PORTRAIT("9:16", 9, 16),
    SQUARE("1:1", 1, 1),
    SOCIAL("4:5", 4, 5),
    CLASSIC("4:3", 4, 3),
    CINEMA("21:9", 21, 9),
}

/** Tło kadru tam, gdzie obraz go nie wypełnia (np. pionowe nagranie w poziomym filmie). */
@Serializable
enum class BackgroundMode(val label: String) { BLACK(tr("Czarne", "Black")), COLOR(tr("Kolor", "Color")), BLUR(tr("Rozmyte wideo", "Blurred video")) }

/** Parametry sekwencji: proporcje, rozdzielczość (krótszy bok), klatkaż i tło. */
@Serializable
data class SequenceSettings(
    val aspect: AspectRatio = AspectRatio.WIDE,
    val shortSide: Int = 1080,
    val fps: Int = 30,
    val background: Int = 0xFF000000.toInt(),
    val snapping: Boolean = true,
    val backgroundMode: BackgroundMode = BackgroundMode.BLACK,
) {
    val width: Int get() = even(if (aspect.w >= aspect.h) shortSide * aspect.w / aspect.h else shortSide)
    val height: Int get() = even(if (aspect.w >= aspect.h) shortSide else shortSide * aspect.h / aspect.w)
    val resolutionLabel: String get() = "$width × $height"

    private fun even(v: Int) = v - v % 2
}

@Serializable
data class Project(
    val id: String = newId(),
    val name: String = tr("Nowy projekt", "New project"),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val settings: SequenceSettings = SequenceSettings(),
    val assets: List<MediaAsset> = emptyList(),
    val tracks: List<Track> = defaultTracks(),
    val clips: List<Clip> = emptyList(),
    val titles: List<TitleClip> = emptyList(),
    val markers: List<Marker> = emptyList(),
    val formatVersion: Int = FORMAT_VERSION,
) {
    val durationMs: Long
        get() = maxOf(clips.maxOfOrNull { it.endMs } ?: 0L, titles.maxOfOrNull { it.endMs } ?: 0L)

    fun asset(id: String): MediaAsset? = assets.firstOrNull { it.id == id }
    fun track(id: String): Track? = tracks.firstOrNull { it.id == id }
    fun clip(id: String): Clip? = clips.firstOrNull { it.id == id }
    fun title(id: String): TitleClip? = titles.firstOrNull { it.id == id }

    val videoTracks: List<Track> get() = tracks.filter { it.kind == TrackKind.VIDEO }
    val audioTracks: List<Track> get() = tracks.filter { it.kind == TrackKind.AUDIO }

    /** Główna ścieżka obrazu (pierwsza ścieżka wideo); kolejne to nakładki (obraz w obrazie). */
    val mainTrack: Track get() = videoTracks.first()

    fun clipsOn(trackId: String): List<Clip> = clips.filter { it.trackId == trackId }.sortedBy { it.startMs }

    companion object {
        const val FORMAT_VERSION = 2
        const val MAIN_TRACK = "v1"

        fun defaultTracks() = listOf(
            Track(MAIN_TRACK, TrackKind.VIDEO, tr("Wideo 1", "Video 1")),
            Track("v2", TrackKind.VIDEO, tr("Wideo 2", "Video 2")),
            Track("a1", TrackKind.AUDIO, tr("Dźwięk 1", "Audio 1")),
            Track("a2", TrackKind.AUDIO, tr("Muzyka", "Music")),
        )
    }
}
