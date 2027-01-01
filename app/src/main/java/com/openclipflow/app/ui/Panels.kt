package com.openclipflow.app.ui

import com.openclipflow.app.tr
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatAlignLeft
import androidx.compose.material.icons.rounded.FormatAlignRight
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material.icons.rounded.PictureInPicture
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.openclipflow.app.BuildConfig
import com.openclipflow.app.PlatformActions
import com.openclipflow.app.engine.Library
import com.openclipflow.app.export.ExportState
import com.openclipflow.app.media.rememberFrame
import com.openclipflow.app.model.ChromaKey
import com.openclipflow.app.model.HdrMode
import com.openclipflow.app.model.Clip
import com.openclipflow.app.model.ExportFormat
import com.openclipflow.app.model.ExportQuality
import com.openclipflow.app.model.ExportSettings
import com.openclipflow.app.model.FilterPreset
import com.openclipflow.app.model.KenBurns
import com.openclipflow.app.model.MediaAsset
import com.openclipflow.app.model.MediaKind
import com.openclipflow.app.model.TimeFormat
import com.openclipflow.app.model.TimelineOps
import com.openclipflow.app.model.TitleAlign
import com.openclipflow.app.model.TitleAnimation
import com.openclipflow.app.model.TitleClip
import com.openclipflow.app.model.TitleStyle
import com.openclipflow.app.model.TrackKind
import com.openclipflow.app.model.Transform
import com.openclipflow.app.model.Transition
import com.openclipflow.app.model.VideoCodec
import com.openclipflow.app.ui.components.ActionRow
import com.openclipflow.app.ui.components.Chips
import com.openclipflow.app.ui.components.ColorDot
import com.openclipflow.app.ui.components.CompactChoice
import com.openclipflow.app.ui.components.DarkField
import com.openclipflow.app.ui.components.Group
import com.openclipflow.app.ui.components.InfoRow
import com.openclipflow.app.ui.components.Panel
import com.openclipflow.app.ui.components.PillButton
import com.openclipflow.app.ui.components.RoundIcon
import com.openclipflow.app.ui.components.SliderRow
import com.openclipflow.app.ui.components.SwitchRow
import com.openclipflow.app.ui.components.TabChip
import com.openclipflow.app.ui.theme.Palette
import com.openclipflow.app.ui.theme.reactive
import com.openclipflow.app.update.UpdateManager
import com.openclipflow.app.update.UpdateState
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun EditorPanels(vm: EditorViewModel, platform: PlatformActions) {
    val close = { vm.panel = PanelKind.NONE }
    when (vm.panel) {
        PanelKind.NONE -> Unit
        PanelKind.MEDIA -> MediaPanel(vm, platform, close)
        PanelKind.CLIP -> vm.selectedClip?.let { ClipPanel(vm, it, close) } ?: close()
        PanelKind.TITLE -> vm.selectedTitle?.let { TitlePanel(vm, it, close) } ?: close()
        PanelKind.PROJECT -> ProjectPanel(vm, platform, close)
        PanelKind.EXPORT -> ExportPanel(vm, close)
        PanelKind.SETTINGS -> SettingsPanel(vm)
        PanelKind.TRACKS -> TracksPanel(vm, close)
    }
}

private fun pct(v: Float) = "${(v * 100).roundToInt()}%"
private fun signed(v: Float) = (if (v > 0) "+" else "") + (v * 100).roundToInt()

// ============================================================================ biblioteka

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MediaPanel(vm: EditorViewModel, platform: PlatformActions, onClose: () -> Unit) {
    var filter by remember { mutableStateOf<MediaKind?>(null) }
    var info by remember { mutableStateOf<MediaAsset?>(null) }
    Panel(tr("Biblioteka", "Library"), onClose, actions = { RoundIcon(Icons.Rounded.Add, tr("Importuj", "Import"), size = 38.dp) { platform.pickMedia(ImportTarget.LIBRARY) } }) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TabChip(Icons.Rounded.GridOn, tr("Wszystko", "All"), filter == null) { filter = null }
            TabChip(Icons.Rounded.Videocam, tr("Wideo", "Video"), filter == MediaKind.VIDEO) { filter = MediaKind.VIDEO }
            TabChip(Icons.Rounded.Photo, tr("Zdjęcia", "Photos"), filter == MediaKind.IMAGE) { filter = MediaKind.IMAGE }
            TabChip(Icons.Rounded.MusicNote, "Audio", filter == MediaKind.AUDIO) { filter = MediaKind.AUDIO }
        }
        val assets = vm.project.assets.filter { filter == null || it.kind == filter }.sortedByDescending { it.addedAt }
        if (assets.isEmpty()) {
            Text(tr("Brak plików. Zaimportuj filmy, zdjęcia albo muzykę – dotknięcie pliku dodaje go na oś czasu w miejscu głowicy.", "No files yet. Import videos, photos or music – tapping a file adds it to the timeline at the playhead."), color = Palette.TextDim, fontSize = 13.sp, modifier = Modifier.padding(8.dp))
            PillButton(tr("Importuj pliki", "Import files"), icon = Icons.Rounded.Add) { platform.pickMedia(ImportTarget.LIBRARY) }
        } else {
            Text(tr("Dotknij, aby dodać w miejscu głowicy · przytrzymaj – szczegóły", "Tap to add at the playhead · hold for details"), color = Palette.TextDim, fontSize = 11.sp)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), maxItemsInEachRow = 3) {
                assets.forEach { a -> AssetTile(vm, a, Modifier.weight(1f), onInfo = { info = a }) }
                repeat((3 - assets.size % 3) % 3) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
    info?.let { a ->
        com.openclipflow.app.ui.components.DarkDialog(a.name, onDismiss = { info = null }, buttons = {
            PillButton(tr("Usuń z projektu", "Remove from project"), danger = true) { vm.removeAsset(a); info = null }
            PillButton(tr("Zamknij", "Close"), primary = false) { info = null }
        }) {
            InfoRow(Icons.Rounded.Description, tr("Rodzaj", "Type"), when (a.kind) { MediaKind.VIDEO -> tr("Wideo", "Video"); MediaKind.AUDIO -> tr("Dźwięk", "Audio"); MediaKind.IMAGE -> tr("Zdjęcie", "Photo") })
            if (a.kind != MediaKind.IMAGE) InfoRow(Icons.Rounded.Timer, tr("Długość", "Length"), TimeFormat.duration(a.durationMs))
            if (a.width > 0) InfoRow(Icons.Rounded.AspectRatio, tr("Rozdzielczość", "Resolution"), "${a.displayWidth} × ${a.displayHeight}")
            if (a.sizeBytes > 0) InfoRow(Icons.Rounded.Info, tr("Rozmiar", "Size"), TimeFormat.bytes(a.sizeBytes))
            InfoRow(Icons.Rounded.Movie, tr("Użycia na osi czasu", "Uses on the timeline"), vm.project.clips.count { it.assetId == a.id }.toString())
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AssetTile(vm: EditorViewModel, a: MediaAsset, modifier: Modifier, onInfo: () -> Unit) {
    val frame by rememberFrame(a, minOf(1000L, a.durationMs / 3), 160)
    val used = vm.project.clips.any { it.assetId == a.id }
    Column(modifier.clip(RoundedCornerShape(12.dp)).combinedClickable(onClick = { vm.addAssetToTimeline(a) }, onLongClick = onInfo)) {
        Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(12.dp)).background(Palette.PanelHigh), contentAlignment = Alignment.Center) {
            val f = frame
            if (f != null) Image(f, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            else Icon(if (a.kind == MediaKind.AUDIO) Icons.Rounded.MusicNote else Icons.Rounded.Movie, null, tint = Palette.TextFaint, modifier = Modifier.size(30.dp))
            if (a.kind != MediaKind.IMAGE) {
                Text(
                    TimeFormat.short(a.durationMs).substringBeforeLast('.'),
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp).clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.7f)).padding(horizontal = 5.dp, vertical = 1.dp),
                )
            }
            if (used) Box(Modifier.align(Alignment.TopEnd).padding(5.dp).size(7.dp).clip(RoundedCornerShape(50)).background(Color.White))
        }
        Text(a.name, color = Color.White, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp, start = 2.dp))
    }
}

// ============================================================================ inspektor klipu

@Composable
private fun ClipPanel(vm: EditorViewModel, c: Clip, onClose: () -> Unit) {
    val asset = vm.project.asset(c.assetId)
    val track = vm.project.track(c.trackId)
    val video = track?.kind == TrackKind.VIDEO
    val tabs = ClipTab.entries.filter { t ->
        when (t) {
            ClipTab.AUDIO -> asset?.hasAudio == true
            ClipTab.FILTER, ClipTab.ADJUST, ClipTab.TRANSFORM, ClipTab.TRANSITION -> video
            ClipTab.SPEED -> true
        }
    }
    val tab = if (vm.clipTab in tabs) vm.clipTab else tabs.first()
    Panel(asset?.name ?: tr("Klip", "Clip"), onClose) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            tabs.forEach { t ->
                val icon = when (t) {
                    ClipTab.SPEED -> Icons.Rounded.Speed
                    ClipTab.AUDIO -> Icons.Rounded.VolumeUp
                    ClipTab.FILTER -> Icons.Rounded.AutoFixHigh
                    ClipTab.ADJUST -> Icons.Rounded.Tune
                    ClipTab.TRANSFORM -> Icons.Rounded.CropFree
                    ClipTab.TRANSITION -> Icons.Rounded.Animation
                }
                TabChip(icon, if (t == ClipTab.SPEED && asset?.kind == MediaKind.IMAGE) tr("Czas", "Time") else t.label, t == tab) { vm.clipTab = t }
            }
        }
        when (tab) {
            ClipTab.SPEED -> SpeedTab(vm, c, asset)
            ClipTab.AUDIO -> AudioTab(vm, c)
            ClipTab.FILTER -> FilterTab(vm, c, asset)
            ClipTab.ADJUST -> AdjustTab(vm, c)
            ClipTab.TRANSFORM -> TransformTab(vm, c, track?.id != vm.project.mainTrack.id)
            ClipTab.TRANSITION -> TransitionTab(vm, c)
        }
        Group(tr("Klip", "Clip")) {
            InfoRow(Icons.Rounded.Timer, tr("Na osi czasu", "On the timeline"), "${TimeFormat.short(c.startMs)} – ${TimeFormat.short(c.endMs)} (${TimeFormat.duration(c.durationMs)})")
            if (asset != null && asset.kind != MediaKind.IMAGE) InfoRow(Icons.Rounded.Movie, tr("Fragment źródła", "Source range"), "${TimeFormat.short(c.sourceInMs)} – ${TimeFormat.short(c.sourceOutMs)} z ${TimeFormat.short(asset.durationMs)}")
        }
    }
}

@Composable
private fun SpeedTab(vm: EditorViewModel, c: Clip, asset: MediaAsset?) {
    if (asset?.kind == MediaKind.IMAGE) {
        Group(tr("Czas wyświetlania", "Display time")) {
            SliderRow(Icons.Rounded.Timer, tr("Długość", "Length"), c.durationMs / 1000f, 0.5f..20f, { String.format(Locale.ROOT, "%.1f s", it) }, default = 4f, onChange = { vm.updateClip(c.copy(durationMs = (it * 1000).toLong()), live = true) }, onCommit = { vm.commitLive() })
            Chips(null, null, listOf(1f, 2f, 3f, 5f, 8f, 10f), -1f, { "${it.roundToInt()} s" }) { vm.setDuration(c.id, (it * 1000).toLong()) }
        }
        return
    }
    Group(tr("Prędkość odtwarzania", "Playback speed")) {
        // Skala logarytmiczna: 0,25× … 4× z 1× pośrodku.
        val log = kotlin.math.log2(c.speed)
        SliderRow(
            Icons.Rounded.Speed,
            tr("Tempo", "Speed"),
            log,
            -2f..2f,
            { "${trimFloat(Math.round(Math.pow(2.0, it.toDouble()) * 100) / 100f)}×" },
            default = 0f,
            onChange = { vm.setSpeed(c.id, Math.pow(2.0, it.toDouble()).toFloat().let { s -> (s * 20).roundToInt() / 20f }, live = true) },
            onCommit = { vm.commitLive() },
        )
        Chips(null, null, listOf(0.25f, 0.5f, 0.75f, 1f, 1.5f, 2f, 3f, 4f), c.speed, { "${trimFloat(it)}×" }) { vm.setSpeed(c.id, it, live = false) }
        Text(
            tr("Zmiana tempa zmienia długość klipu – kolejne klipy głównej ścieżki przesuwają się automatycznie. Dźwięk zachowuje wysokość.", "Changing the speed changes the clip's length – later clips on the main track move automatically. Audio keeps its pitch."),
            color = Palette.TextDim,
            fontSize = 11.sp,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
    Group(tr("Płynna zmiana tempa", "Speed ramp")) {
        Row(Modifier.padding(10.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SPEED_RAMPS.forEach { (label, points) -> PillButton(label, primary = false) { vm.speedRamp(c, points) } }
        }
        Text(tr("Dzieli klip na krótkie odcinki o stopniowo zmienianym tempie. Cofnij przywraca całość.", "Splits the clip into short parts with gradually changing speed. Undo restores the original."), color = Palette.TextDim, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
    }
    if (asset?.kind == MediaKind.VIDEO && !c.audioOnly) {
        Group(null) { ActionRow(Icons.Rounded.FastRewind, tr("Odtwórz wstecz", "Play in reverse"), tr("Tworzy odwróconą kopię ujęcia (do 1080p), bez dźwięku", "Creates a reversed copy of the clip (up to 1080p), without sound")) { vm.reverse(c) } }
    }
}

private val SPEED_RAMPS = listOf(
    tr("Przyspiesz", "Speed up") to listOf(0.5f, 1f, 3f),
    tr("Zwolnij", "Slow down") to listOf(3f, 1f, 0.5f),
    tr("Zwolnij w środku", "Slow in the middle") to listOf(2.5f, 1f, 0.35f, 1f, 2.5f),
    tr("Przyspiesz w środku", "Fast in the middle") to listOf(1f, 3.5f, 1f),
)

@Composable
private fun AudioTab(vm: EditorViewModel, c: Clip) {
    Group(tr("Głośność", "Volume")) {
        SwitchRow(Icons.Rounded.VolumeOff, tr("Wycisz klip", "Mute clip"), null, c.muted) { vm.updateClip(c.copy(muted = it)) }
        SliderRow(Icons.Rounded.VolumeUp, tr("Poziom", "Level"), c.volume, 0f..2f, ::pct, default = 1f, enabled = !c.muted, onChange = { vm.updateClip(c.copy(volume = (it * 100).roundToInt() / 100f), live = true) }, onCommit = { vm.commitLive() })
    }
    Group(tr("Wyciszanie", "Fades")) {
        val maxFade = (c.durationMs / 2 / 1000f).coerceAtLeast(0.1f).coerceAtMost(10f)
        SliderRow(Icons.Rounded.GraphicEq, tr("Narastanie", "Fade in"), c.audioFadeInMs / 1000f, 0f..maxFade, { String.format(Locale.ROOT, "%.1f s", it) }, default = 0f, onChange = { vm.updateClip(c.copy(audioFadeInMs = (it * 1000).toLong()), live = true) }, onCommit = { vm.commitLive() })
        SliderRow(Icons.Rounded.GraphicEq, tr("Wygaszanie", "Fade out"), c.audioFadeOutMs / 1000f, 0f..maxFade, { String.format(Locale.ROOT, "%.1f s", it) }, default = 0f, onChange = { vm.updateClip(c.copy(audioFadeOutMs = (it * 1000).toLong()), live = true) }, onCommit = { vm.commitLive() })
    }
    val track = vm.project.track(c.trackId)
    Group(tr("Poprawa dźwięku", "Audio cleanup")) {
        SliderRow(Icons.Rounded.GraphicEq, tr("Redukcja szumu", "Noise reduction"), c.denoise, 0f..1f, ::pct, default = 0f, enabled = !c.muted, onChange = { vm.updateClip(c.copy(denoise = it), live = true) }, onCommit = { vm.commitLive() })
        if (track?.kind == TrackKind.AUDIO) {
            SwitchRow(Icons.Rounded.MusicNote, tr("Przyciszaj pod głosem", "Duck under voice"), tr("Cała ścieżka „${track.name}” cichnie, gdy gra inna ścieżka audio", "The whole “${track.name}” track gets quieter while another audio track plays"), track.duck) { on -> vm.updateTrack(track.id) { it.copy(duck = on) } }
        }
    }
    val asset = vm.project.asset(c.assetId)
    if (track?.kind == TrackKind.VIDEO && asset?.kind == MediaKind.VIDEO && !c.muted) {
        Group(null) { ActionRow(Icons.Rounded.MusicNote, tr("Odłącz dźwięk", "Detach audio"), tr("Przenosi dźwięk na osobną ścieżkę audio", "Moves the sound to a separate audio track")) { vm.detachAudio() } }
    }
}

@Composable
private fun FilterTab(vm: EditorViewModel, c: Clip, asset: MediaAsset?) {
    val t = ((vm.playheadMs.coerceIn(c.startMs, c.endMs - 1) - c.startMs) * c.speed).toLong() + c.sourceInMs
    val frame by rememberFrame(asset, (t / 1000) * 1000, 120)
    Group(tr("Filtry", "Filters")) {
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterPreset.entries.forEach { f ->
                val sel = c.filter == f
                Column(
                    Modifier.width(74.dp).reactive(f.label) { vm.updateClip(c.copy(filter = f)) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier
                            .size(70.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (sel) Color.White else Palette.PanelHigh)
                            .padding(if (sel) 3.dp else 0.dp)
                            .clip(RoundedCornerShape(10.dp)),
                    ) {
                        frame?.let {
                            Image(
                                it,
                                null,
                                contentScale = ContentScale.Crop,
                                colorFilter = filterPreviewColor(f),
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                    Text(f.label, color = if (sel) Color.White else Palette.TextDim, fontSize = 11.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
        if (c.filter != FilterPreset.NONE) {
            SliderRow(Icons.Rounded.Opacity, tr("Intensywność", "Intensity"), c.filterStrength, 0f..1f, ::pct, default = 1f, onChange = { vm.updateClip(c.copy(filterStrength = it), live = true) }, onCommit = { vm.commitLive() })
        }
    }
    Group("LUT") {
        ActionRow(Icons.Rounded.Palette, if (c.lut.isEmpty()) tr("Wczytaj plik LUT (.cube)…", "Load a LUT file (.cube)…") else c.lut, if (c.lut.isEmpty()) tr("Gotowy wygląd koloru z pliku", "A ready-made color look from a file") else tr("Dotknij, aby zmienić", "Tap to change")) { vm.pickDocument(DocTarget.LUT) }
        if (c.lut.isNotEmpty()) {
            SliderRow(Icons.Rounded.Opacity, tr("Siła LUT", "LUT strength"), c.lutStrength, 0f..1f, ::pct, default = 1f, onChange = { vm.updateClip(c.copy(lutStrength = it), live = true) }, onCommit = { vm.commitLive() })
            ActionRow(Icons.Rounded.Refresh, tr("Usuń LUT", "Remove LUT")) { vm.updateClip(c.copy(lut = "")) }
        }
    }
    Group(tr("Zielone tło", "Green screen")) {
        val k = c.chroma
        SwitchRow(Icons.Rounded.Colorize, tr("Usuń jednolite tło", "Remove solid background"), tr("W to miejsce wchodzi obraz spod spodu (niższa ścieżka albo tło kadru)", "The picture below shows through (a lower track or the frame background)"), k != null) { vm.updateClip(c.copy(chroma = if (it) ChromaKey() else null)) }
        if (k != null) {
            Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(0xFF00FF00, 0xFF00B140, 0xFF0000FF, 0xFF0047BB, 0xFFFF0000).map { it.toInt() }.forEach { col -> ColorDot(col, k.color == col) { vm.updateClip(c.copy(chroma = k.copy(color = col))) } }
            }
            SliderRow(Icons.Rounded.Tune, tr("Zakres koloru", "Color range"), k.similarity, 0f..1f, ::pct, default = 0.35f, onChange = { vm.updateClip(c.copy(chroma = k.copy(similarity = it)), live = true) }, onCommit = { vm.commitLive() })
            SliderRow(Icons.Rounded.BlurOn, tr("Miękkość krawędzi", "Edge softness"), k.softness, 0f..1f, ::pct, default = 0.15f, onChange = { vm.updateClip(c.copy(chroma = k.copy(softness = it)), live = true) }, onCommit = { vm.commitLive() })
        }
    }
    Group(null) { ActionRow(Icons.Rounded.Palette, tr("Zastosuj wygląd do wszystkich klipów", "Apply look to all clips"), tr("Filtr, LUT i korekcja kolorów na całej osi czasu", "Filter, LUT and color correction across the timeline")) { vm.applyToAll(c) } }
}

/** Przybliżenie filtra na miniaturze (macierz kolorów Compose). */
private fun filterPreviewColor(f: FilterPreset): androidx.compose.ui.graphics.ColorFilter? {
    val m = com.openclipflow.app.engine.VideoEffects.filterMatrix(f, 1f) ?: return null
    // Macierz GL (kolumnami, z przesunięciem w kolumnie 4) → macierz ColorMatrix 4×5 (wierszami).
    val cm = floatArrayOf(
        m[0], m[4], m[8], 0f, m[12] * 255f,
        m[1], m[5], m[9], 0f, m[13] * 255f,
        m[2], m[6], m[10], 0f, m[14] * 255f,
        0f, 0f, 0f, 1f, 0f,
    )
    return androidx.compose.ui.graphics.ColorFilter.colorMatrix(androidx.compose.ui.graphics.ColorMatrix(cm))
}

@Composable
private fun AdjustTab(vm: EditorViewModel, c: Clip) {
    val a = c.color
    fun set(n: com.openclipflow.app.model.ColorAdjust) = vm.updateClip(c.copy(color = n), live = true)
    Group(tr("Korekcja kolorów", "Color correction"), ) {
        SliderRow(Icons.Rounded.BrightnessMedium, tr("Jasność", "Brightness"), a.brightness, -1f..1f, ::signed, default = 0f, onChange = { set(a.copy(brightness = it)) }, onCommit = { vm.commitLive() })
        SliderRow(Icons.Rounded.Contrast, tr("Kontrast", "Contrast"), a.contrast, -1f..1f, ::signed, default = 0f, onChange = { set(a.copy(contrast = it)) }, onCommit = { vm.commitLive() })
        SliderRow(Icons.Rounded.WaterDrop, tr("Nasycenie", "Saturation"), a.saturation, -1f..1f, ::signed, default = 0f, onChange = { set(a.copy(saturation = it)) }, onCommit = { vm.commitLive() })
        SliderRow(Icons.Rounded.Thermostat, tr("Temperatura", "Temperature"), a.temperature, -1f..1f, ::signed, default = 0f, onChange = { set(a.copy(temperature = it)) }, onCommit = { vm.commitLive() })
        SliderRow(Icons.Rounded.Colorize, tr("Odcień", "Hue"), a.hue, -180f..180f, { "${it.roundToInt()}°" }, default = 0f, onChange = { set(a.copy(hue = it)) }, onCommit = { vm.commitLive() })
        SliderRow(Icons.Rounded.BlurOn, tr("Rozmycie", "Blur"), a.blur, 0f..1f, ::pct, default = 0f, onChange = { set(a.copy(blur = it)) }, onCommit = { vm.commitLive() })
    }
    if (!a.isIdentity) Group(null) { ActionRow(Icons.Rounded.Refresh, tr("Przywróć oryginał", "Restore original")) { vm.updateClip(c.copy(color = com.openclipflow.app.model.ColorAdjust())) } }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TransformTab(vm: EditorViewModel, c: Clip, overlay: Boolean) {
    val at = vm.localMs(c)
    val t = c.transformAt(at)
    val opacity = c.poseAt(at).opacity
    fun set(n: Transform, live: Boolean = true) = vm.updateClip(c.withPose(at, n), live = live)
    Text(tr("Przeciągaj, szczyp i obracaj obraz bezpośrednio w podglądzie.", "Drag, pinch and rotate the picture directly in the preview."), color = Palette.TextDim, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 6.dp))
    Group(tr("Układ w kadrze", "Position in frame")) {
        val s = vm.project.settings
        val aspect = s.width.toFloat() / s.height
        val current = com.openclipflow.app.model.LayoutPreset.of(t.region)
        Text(
            tr("Gdzie leży to ujęcie. Dwie ścieżki wideo obok siebie: jedno ujęcie „Lewa połowa”, drugie „Prawa połowa” (albo narzędzie Układ).", "Where this clip sits. For two video tracks side by side, set one clip to “Left half” and the other to “Right half” (or use the Layout tool)."),
            color = Palette.TextDim,
            fontSize = 11.sp,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
        )
        FlowRow(Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            com.openclipflow.app.model.LayoutPreset.entries.forEach { lp ->
                val sel = lp == current
                Column(
                    Modifier
                        .width(72.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (sel) Color.White else Color.White.copy(alpha = 0.06f))
                        .reactive(lp.label) { vm.setClipLayout(c.id, lp) }
                        .padding(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    LayoutThumb(listOf(lp.frame), aspect, selected = sel, modifier = Modifier.height(34.dp))
                    Text(lp.label, color = if (sel) Palette.Ink else Color.White, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp))
                }
            }
        }
    }
    Group(tr("Kadr", "Framing")) {
        CompactChoice(Icons.Rounded.AspectRatio, tr("Dopasowanie", "Fit"), listOf(false, true), t.fill, { if (it) tr("Wypełnij kadr (przytnij)", "Fill the frame (crop)") else tr("Zmieść całość (pasy)", "Show everything (bars)") }, { if (it) tr("Wypełnij", "Fill") else tr("Zmieść", "Fit") }) { set(t.copy(fill = it), live = false) }
        SliderRow(Icons.Rounded.ZoomIn, tr("Skala", "Scale"), t.scale, 0.1f..4f, ::pct, default = 1f, onChange = { set(t.copy(scale = it)) }, onCommit = { vm.commitLive() })
        SliderRow(Icons.Rounded.RotateRight, tr("Obrót", "Rotation"), t.rotation, -180f..180f, { "${it.roundToInt()}°" }, default = 0f, onChange = { set(t.copy(rotation = it)) }, onCommit = { vm.commitLive() })
        SliderRow(Icons.Rounded.OpenWith, tr("Poziomo", "Horizontal"), t.offsetX, -1f..1f, ::signed, default = 0f, onChange = { set(t.copy(offsetX = it)) }, onCommit = { vm.commitLive() })
        SliderRow(Icons.Rounded.SwapVert, tr("Pionowo", "Vertical"), t.offsetY, -1f..1f, ::signed, default = 0f, onChange = { set(t.copy(offsetY = it)) }, onCommit = { vm.commitLive() })
        Row(Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PillButton(tr("Obróć 90°", "Rotate 90°"), primary = false, icon = Icons.Rounded.RotateRight) { set(t.copy(rotation = ((t.rotation + 90f + 180f) % 360f) - 180f), live = false) }
            PillButton(tr("Odbij", "Flip"), primary = t.flipH, icon = Icons.Rounded.Flip) { set(t.copy(flipH = !t.flipH), live = false) }
            PillButton(tr("Odbij ↕", "Flip ↕"), primary = t.flipV) { set(t.copy(flipV = !t.flipV), live = false) }
        }
    }
    if (overlay) {
        Group(tr("Warstwa", "Layer")) {
            SliderRow(Icons.Rounded.Opacity, tr("Krycie", "Opacity"), opacity, 0f..1f, ::pct, default = 1f, onChange = { vm.updateClip(c.withPose(at, t, it), live = true) }, onCommit = { vm.commitLive() })
        }
    }
    Group(tr("Klatki kluczowe", "Keyframes")) {
        val here = c.keyframeNear(at)
        Text(
            if (c.keyframes.isEmpty()) tr("Dodaj klatkę, przesuń głowicę i zmień kadr – ruch między klatkami powstanie sam.", "Add a keyframe, move the playhead and change the framing – the motion in between is created for you.")
            else tr("Zmiana skali, położenia, obrotu lub krycia zapisuje się jako klatka w miejscu głowicy. Klatek: ${c.keyframes.size}", "Changes to scale, position, rotation or opacity are saved as a keyframe at the playhead. Keyframes: ${c.keyframes.size}"),
            color = Palette.TextDim,
            fontSize = 11.sp,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
        )
        Row(Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundIcon(Icons.Rounded.ChevronLeft, tr("Poprzednia klatka kluczowa", "Previous keyframe"), size = 38.dp, enabled = c.keyframes.any { it.atMs < at - 5 }) { vm.jumpToKeyframe(c, false) }
            PillButton(if (here == null) tr("Dodaj klatkę", "Add keyframe") else tr("Usuń klatkę", "Remove keyframe"), primary = here == null, icon = Icons.Rounded.Diamond) { vm.toggleKeyframe(c) }
            RoundIcon(Icons.Rounded.ChevronRight, tr("Następna klatka kluczowa", "Next keyframe"), size = 38.dp, enabled = c.keyframes.any { it.atMs > at + 5 }) { vm.jumpToKeyframe(c, true) }
        }
        if (c.keyframes.isNotEmpty()) ActionRow(Icons.Rounded.Refresh, tr("Usuń wszystkie klatki kluczowe", "Remove all keyframes")) { vm.updateClip(c.copy(keyframes = emptyList(), transform = t, opacity = opacity)) }
    }
    Group(tr("Ruch (Ken Burns)", "Motion (Ken Burns)")) {
        Chips(Icons.Rounded.CenterFocusStrong, tr("Animacja kadru", "Frame animation"), KenBurns.entries, t.kenBurns, { it.label }) { set(t.copy(kenBurns = it), live = false) }
    }
    if (!t.isIdentity || c.keyframes.isNotEmpty()) Group(null) { ActionRow(Icons.Rounded.Refresh, tr("Przywróć kadr", "Reset framing")) { vm.updateClip(c.copy(transform = Transform(), keyframes = emptyList())) } }
}

@Composable
private fun DissolveChips(vm: EditorViewModel, target: Clip) {
    val p = vm.project
    val possible = com.openclipflow.app.model.Dissolves.maxPossible(p, target)
    val actual = com.openclipflow.app.model.Dissolves.join(p, target)?.total ?: 0L
    Chips(null, null, com.openclipflow.app.model.Dissolves.PRESETS, target.dissolveInMs, { if (it == 0L) tr("Cięcie", "Cut") else TimeFormat.duration(it) }) { vm.setDissolve(target.id, it) }
    Text(
        when {
            possible < com.openclipflow.app.model.Dissolves.MIN_MS -> tr("Brak zapasu materiału po obu stronach cięcia – skróć klip, by zrobić miejsce na przenikanie.", "No spare footage on either side of the cut – trim a clip to make room for a dissolve.")
            target.dissolveInMs > 0 && actual < target.dissolveInMs -> tr("Faktycznie ${TimeFormat.duration(actual)} – tyle pozwala zapas materiału.", "Actually ${TimeFormat.duration(actual)} – that's all the spare footage allows.")
            else -> tr("Możliwe do ${TimeFormat.duration(possible)}. Punkt cięcia i długość filmu się nie zmieniają.", "Up to ${TimeFormat.duration(possible)}. The cut point and video length don't change.")
        },
        color = Palette.TextDim,
        fontSize = 11.sp,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
    )
}

@Composable
private fun TransitionTab(vm: EditorViewModel, c: Clip) {
    val p = vm.project
    if (c.trackId == p.mainTrack.id) {
        val prev = com.openclipflow.app.model.Dissolves.previousAdjacent(p, c)
        val next = com.openclipflow.app.model.Dissolves.nextAdjacent(p, c)
        if (prev != null) Group(tr("Przenikanie z poprzedniego ujęcia", "Dissolve from the previous clip")) { DissolveChips(vm, c) }
        if (next != null) Group(tr("Przenikanie do następnego ujęcia", "Dissolve to the next clip")) { DissolveChips(vm, next) }
        if (prev != null || next != null) {
            Group(null) {
                ActionRow(Icons.Rounded.Animation, tr("Przenikanie na wszystkich cięciach", "Dissolve on every cut"), tr("Ten sam czas (${TimeFormat.duration((if (prev != null) c.dissolveInMs else next?.dissolveInMs ?: 0).coerceAtLeast(500))}) między wszystkimi ujęciami", "The same length (${TimeFormat.duration((if (prev != null) c.dissolveInMs else next?.dissolveInMs ?: 0).coerceAtLeast(500))}) between all clips")) {
                    vm.setDissolveAll((if (prev != null) c.dissolveInMs else next?.dissolveInMs ?: 0).coerceAtLeast(500))
                }
                ActionRow(Icons.Rounded.Refresh, tr("Usuń wszystkie przenikania", "Remove all dissolves")) { vm.setDissolveAll(0) }
            }
        }
    }
    Group(if (c.trackId == p.mainTrack.id) tr("Wejście klipu (bez przenikania)", "Clip in (without dissolve)") else tr("Wejście", "In")) {
        Chips(null, null, Transition.entries, c.transitionIn, { it.label }) { vm.updateClip(c.copy(transitionIn = it)) }
    }
    Group(if (c.trackId == vm.project.mainTrack.id) tr("Wyjście klipu (bez przenikania)", "Clip out (without dissolve)") else tr("Wyjście", "Out")) {
        Chips(null, null, Transition.entries, c.transitionOut, { it.label }) { vm.updateClip(c.copy(transitionOut = it)) }
    }
    Group(tr("Czas trwania", "Duration")) {
        val maxT = (c.durationMs / 2 / 1000f).coerceIn(0.2f, 3f)
        SliderRow(Icons.Rounded.Timer, tr("Długość przejścia", "Transition length"), c.transitionMs / 1000f, 0.1f..maxT, { String.format(Locale.ROOT, "%.1f s", it) }, default = 0.6f.coerceAtMost(maxT), onChange = { vm.updateClip(c.copy(transitionMs = (it * 1000).toLong()), live = true) }, onCommit = { vm.commitLive() })
    }
    Group(null) {
        ActionRow(Icons.Rounded.Animation, tr("Zastosuj do wszystkich klipów głównej ścieżki", "Apply to all clips on the main track"), tr("Te same przejścia między wszystkimi ujęciami", "The same transitions between all clips")) {
            vm.edit { p -> p.copy(clips = p.clips.map { if (it.trackId == p.mainTrack.id) it.copy(transitionIn = c.transitionIn, transitionOut = c.transitionOut, transitionMs = c.transitionMs) else it }) }
            vm.toast(tr("Przejścia ustawione na całej ścieżce", "Transitions set for the whole track"))
        }
    }
}

// ============================================================================ napisy

private val TITLE_PRESETS = listOf(
    TitleClip(text = tr("Tytuł", "Title"), startMs = 0, size = 0.11f, style = TitleStyle.SHADOW, animation = TitleAnimation.POP),
    TitleClip(text = tr("Podpis", "Caption"), startMs = 0, y = 0.86f, size = 0.05f, style = TitleStyle.SUBTITLE, bold = false, animation = TitleAnimation.FADE),
    TitleClip(text = tr("Imię Nazwisko\nRola", "Full Name\nRole"), startMs = 0, x = 0.3f, y = 0.8f, size = 0.05f, style = TitleStyle.LOWER_THIRD, align = TitleAlign.START, animation = TitleAnimation.SLIDE_UP),
    TitleClip(text = tr("KONIEC", "THE END"), startMs = 0, size = 0.12f, style = TitleStyle.OUTLINE, animation = TitleAnimation.FADE),
    TitleClip(text = tr("Pisz…", "Type…"), startMs = 0, size = 0.07f, style = TitleStyle.BOX, animation = TitleAnimation.TYPEWRITER),
)

@Composable
private fun TitlePanel(vm: EditorViewModel, t: TitleClip, onClose: () -> Unit) {
    var text by remember(t.id) { mutableStateOf(t.text) }
    LaunchedEffect(t.text) { if (t.text != text) text = t.text }
    fun set(n: TitleClip, live: Boolean = false) = vm.updateTitle(n, live)
    Panel(tr("Napis", "Title"), onClose) {
        DarkField(text, { text = it; set(t.copy(text = it), live = true) }, tr("Treść", "Text"), singleLine = false, minLines = 2)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TITLE_PRESETS.forEach { pr ->
                PillButton(pr.style.label + " · " + pr.animation.label, primary = false) {
                    vm.commitLive()
                    set(pr.copy(id = t.id, text = t.text, startMs = t.startMs, durationMs = t.durationMs, color = t.color))
                }
            }
        }
        Group(tr("Czcionka", "Font")) {
            val fonts = remember(vm.fontsVersion, t.font) { listOf("") + (Library.fonts() + t.font).filter { it.isNotEmpty() }.distinct() }
            Chips(null, null, fonts, t.font, { if (it.isEmpty()) tr("Systemowa", "System") else it.substringBeforeLast('.') }) { set(t.copy(font = it)) }
            ActionRow(Icons.Rounded.Add, tr("Dodaj czcionkę…", "Add font…"), tr("Plik .ttf lub .otf z urządzenia", "A .ttf or .otf file from your device")) { vm.pickDocument(DocTarget.FONT) }
        }
        Group(tr("Wygląd", "Look")) {
            Chips(Icons.Rounded.FormatSize, tr("Styl", "Style"), TitleStyle.entries, t.style, { it.label }) { set(t.copy(style = it)) }
            SliderRow(Icons.Rounded.FormatSize, tr("Rozmiar", "Size"), t.size, 0.02f..0.3f, { "${(it * 1000).roundToInt() / 10f}%" }, default = 0.07f, onChange = { set(t.copy(size = it), live = true) }, onCommit = { vm.commitLive() })
            Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                RoundIcon(Icons.Rounded.FormatBold, tr("Pogrubienie", "Bold"), active = t.bold, size = 38.dp) { set(t.copy(bold = !t.bold)) }
                RoundIcon(Icons.Rounded.FormatItalic, tr("Kursywa", "Italic"), active = t.italic, size = 38.dp) { set(t.copy(italic = !t.italic)) }
                Spacer(Modifier.width(8.dp))
                RoundIcon(Icons.Rounded.FormatAlignLeft, tr("Do lewej", "Align left"), active = t.align == TitleAlign.START, size = 38.dp) { set(t.copy(align = TitleAlign.START)) }
                RoundIcon(Icons.Rounded.FormatAlignCenter, tr("Do środka", "Align center"), active = t.align == TitleAlign.CENTER, size = 38.dp) { set(t.copy(align = TitleAlign.CENTER)) }
                RoundIcon(Icons.Rounded.FormatAlignRight, tr("Do prawej", "Align right"), active = t.align == TitleAlign.END, size = 38.dp) { set(t.copy(align = TitleAlign.END)) }
            }
            Text(tr("Kolor tekstu", "Text color"), color = Palette.TextDim, fontSize = 11.sp, modifier = Modifier.padding(start = 12.dp))
            Row(Modifier.padding(horizontal = 10.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Palette.TitleColors.forEach { col -> ColorDot(col, t.color == col) { set(t.copy(color = col)) } }
            }
            Text(tr("Kolor tła / konturu", "Box / outline color"), color = Palette.TextDim, fontSize = 11.sp, modifier = Modifier.padding(start = 12.dp))
            Row(Modifier.padding(horizontal = 10.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Palette.AccentColors.forEach { col -> ColorDot(col, t.accent == col) { set(t.copy(accent = col)) } }
            }
        }
        Group(tr("Animacja", "Animation")) {
            Chips(Icons.Rounded.Animation, tr("Pojawianie się", "Entrance"), TitleAnimation.entries, t.animation, { it.label }) { set(t.copy(animation = it)) }
            SliderRow(Icons.Rounded.Timer, tr("Czas animacji", "Animation time"), t.animationMs / 1000f, 0.1f..2f, { String.format(Locale.ROOT, "%.1f s", it) }, default = 0.4f, onChange = { set(t.copy(animationMs = (it * 1000).toLong()), live = true) }, onCommit = { vm.commitLive() })
        }
        Group(tr("Czas", "Time")) {
            SliderRow(Icons.Rounded.Timer, tr("Długość", "Length"), t.durationMs / 1000f, 0.5f..30f, { String.format(Locale.ROOT, "%.1f s", it) }, default = 3f, onChange = { set(t.copy(durationMs = (it * 1000).toLong()), live = true) }, onCommit = { vm.commitLive() })
            Row(Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillButton(tr("Od głowicy", "From playhead"), primary = false) { set(t.copy(startMs = vm.playheadMs)) }
                PillButton(tr("Do końca filmu", "To end of video"), primary = false) { set(t.copy(durationMs = (vm.project.durationMs - t.startMs).coerceAtLeast(500))) }
                PillButton(tr("Wyśrodkuj", "Center"), primary = false) { set(t.copy(x = 0.5f, y = 0.5f)) }
            }
        }
        Group(null) { ActionRow(Icons.Rounded.Delete, tr("Usuń napis", "Delete title"), danger = true) { vm.deleteSelection(ripple = false) } }
    }
}

// ============================================================================ projekt

@Composable
private fun ProjectPanel(vm: EditorViewModel, platform: PlatformActions, onClose: () -> Unit) {
    val p = vm.project
    val s = p.settings
    var name by remember(p.id) { mutableStateOf(p.name) }
    Panel(tr("Projekt", "Project"), onClose) {
        DarkField(name, { name = it; if (it.isNotBlank()) vm.editLive { pr -> pr.copy(name = it.trim()) } }, tr("Nazwa projektu", "Project name"))
        Group(tr("Tło kadru", "Frame background")) {
            Chips(Icons.Rounded.Palette, tr("Tam, gdzie obraz nie wypełnia kadru", "Where the picture doesn't fill the frame"), com.openclipflow.app.model.BackgroundMode.entries, s.backgroundMode, { it.label }) { vm.setBackground(it) }
            if (s.backgroundMode == com.openclipflow.app.model.BackgroundMode.COLOR) {
                Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (Palette.TitleColors + listOf(0xFF263238.toInt(), 0xFF3E2723.toInt(), 0xFF1B5E20.toInt(), 0xFF0D47A1.toInt())).forEach { col ->
                        ColorDot(col, s.background == col) { vm.setBackground(com.openclipflow.app.model.BackgroundMode.COLOR, col) }
                    }
                }
            }
            if (s.backgroundMode == com.openclipflow.app.model.BackgroundMode.BLUR) {
                Text(tr("Rozmyta, przyciemniona kopia ujęcia wypełnia pasy – np. pionowe nagranie w filmie 16:9.", "A blurred, darkened copy of the clip fills the bars – e.g. a vertical recording in a 16:9 video."), color = Palette.TextDim, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
            }
        }
        Group(tr("Format kadru", "Frame format")) {
            Box(Modifier.padding(8.dp)) { AspectPicker(s.aspect) { vm.updateSequence(s.copy(aspect = it)) } }
            Chips(Icons.Rounded.HighQuality, tr("Rozdzielczość", "Resolution"), listOf(720, 1080, 1440, 2160), s.shortSide, { if (it == 2160) "4K" else "${it}p" }) { vm.updateSequence(s.copy(shortSide = it)) }
            Chips(Icons.Rounded.Speed, tr("Klatki na sekundę", "Frames per second"), listOf(24, 25, 30, 50, 60), s.fps, { "$it" }) { vm.updateSequence(s.copy(fps = it)) }
            InfoRow(Icons.Rounded.AspectRatio, tr("Wynik", "Output"), tr("${s.resolutionLabel} · ${s.fps} kl/s", "${s.resolutionLabel} · ${s.fps} fps"))
        }
        Group(tr("Edycja", "Editing")) {
            SwitchRow(Icons.Rounded.Link, tr("Przyciąganie", "Snapping"), tr("Klipy przyklejają się do krawędzi, głowicy i znaczników", "Clips snap to edges, the playhead and markers"), s.snapping) { vm.updateSequence(s.copy(snapping = it)) }
            SwitchRow(Icons.Rounded.Delete, tr("Usuwanie z przesunięciem", "Ripple delete"), tr("Usunięcie klipu dosuwa kolejne (bez dziur)", "Deleting a clip pulls the next ones in (no gaps)"), vm.rippleDelete) { vm.setRipplePref(it) }
            SwitchRow(Icons.Rounded.GraphicEq, tr("Fale dźwięku na wideo", "Waveforms on video"), null, vm.showWaveforms) { vm.setWaveformsPref(it) }
            SwitchRow(Icons.Rounded.GridOn, tr("Linie pomocnicze", "Guides"), tr("Strefy bezpieczne i trójpodział w podglądzie", "Safe areas and rule of thirds in the preview"), vm.showSafeArea) { vm.setSafeAreaPref(it) }
        }
        if (vm.missingCount > 0) {
            Group(tr("Brakujące pliki: ${vm.missingCount}", "Missing files: ${vm.missingCount}")) {
                ActionRow(Icons.Rounded.Link, tr("Połącz ponownie…", "Reconnect…"), tr("Wskaż przeniesione pliki – dopasują się po nazwie, długości i wymiarach", "Pick the moved files – they are matched by name, length and dimensions")) { platform.pickMedia(ImportTarget.RELINK) }
            }
        }
        Group(tr("Napisy", "Subtitles")) {
            ActionRow(Icons.Rounded.FileDownload, tr("Wczytaj napisy SRT…", "Load SRT subtitles…")) { vm.pickDocument(DocTarget.SUBTITLES) }
            ActionRow(Icons.Rounded.SaveAlt, tr("Zapisz napisy SRT…", "Save SRT subtitles…"), enabled = p.titles.isNotEmpty()) { vm.saveSubtitles() }
        }
        Group(tr("Plik projektu", "Project file")) {
            ActionRow(Icons.Rounded.SaveAlt, tr("Zapisz projekt z plikami…", "Save project with media…"), tr("Jeden plik .ocfz z filmami, zdjęciami i dźwiękiem", "A single .ocfz file with videos, photos and audio")) { vm.savePackage() }
            ActionRow(Icons.Rounded.SaveAlt, tr("Zapisz plik projektu…", "Save project file…"), tr("Kopia zapasowa .ocf.json (bez plików multimedialnych)", "An .ocf.json backup (without media files)")) { vm.exportProjectFile() }
            ActionRow(Icons.Rounded.FileDownload, tr("Otwórz plik projektu…", "Open project file…")) { platform.openProjectFile() }
        }
        Group(tr("Podsumowanie", "Summary")) {
            InfoRow(Icons.Rounded.Timer, tr("Długość", "Length"), TimeFormat.duration(p.durationMs))
            InfoRow(Icons.Rounded.Movie, tr("Elementy", "Items"), tr("${p.clips.size} klipów · ${p.titles.size} napisów · ${p.assets.size} plików", "${p.clips.size} clips · ${p.titles.size} titles · ${p.assets.size} files"))
        }
    }
}

// ============================================================================ eksport

@Composable
private fun ExportPanel(vm: EditorViewModel, onClose: () -> Unit) {
    val s = vm.exportSettings
    val seq = s.resolve(vm.project.settings)
    val state = vm.exportState
    Panel(tr("Eksport", "Export"), { vm.resetExport(); onClose() }) {
        when (state) {
            is ExportState.Running -> {
                Group(null) {
                    Column(Modifier.padding(14.dp)) {
                        Text(tr("Renderowanie… ${(state.progress * 100).roundToInt()}%", "Rendering… ${(state.progress * 100).roundToInt()}%"), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(progress = { state.progress }, color = Color.White, trackColor = Color.White.copy(alpha = 0.12f), modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(10.dp))
                        Text(tr("Możesz zamknąć ten panel i korzystać z innych aplikacji – postęp widać w powiadomieniu.", "You can close this panel and use other apps – progress is shown in a notification."), color = Palette.TextDim, fontSize = 12.sp)
                    }
                }
                PillButton(tr("Przerwij", "Cancel"), danger = true) { vm.cancelExport() }
            }
            is ExportState.Done -> {
                Group(null) {
                    Column(Modifier.padding(14.dp)) {
                        Text(tr("Gotowe!", "Done!"), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black)
                        Text(
                            "${state.output.file.name} · ${TimeFormat.bytes(state.output.sizeBytes)} · ${TimeFormat.duration(state.output.durationMs)}" +
                                if (state.output.galleryUri == null) tr("\nNie udało się zapisać w galerii – użyj „Zapisz jako…”", "\nCouldn't save to the gallery – use “Save as…”") else if (state.output.file.extension == "m4a") tr("\nZapisano w Muzyka/OpenClipFlow", "\nSaved to Music/OpenClipFlow") else tr("\nZapisano w galerii (Filmy/OpenClipFlow)", "\nSaved to the gallery (Movies/OpenClipFlow)"),
                            color = Palette.TextDim,
                            fontSize = 12.sp,
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillButton(tr("Udostępnij", "Share"), icon = Icons.Rounded.Share) { vm.shareExport() }
                    PillButton(tr("Zapisz jako…", "Save as…"), primary = false, icon = Icons.Rounded.SaveAlt) { vm.saveExportAs() }
                }
                PillButton(tr("Eksportuj ponownie", "Export again"), primary = false) { vm.resetExport() }
            }
            else -> {
                if (state is ExportState.Failed) {
                    Text(state.message, color = Palette.Record, fontSize = 13.sp, modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(Palette.Record.copy(alpha = 0.12f)).padding(12.dp))
                }
                Group("Format") {
                    CompactChoice(Icons.Rounded.Movie, tr("Plik", "File"), ExportFormat.entries, s.format, { it.label }, { if (it == ExportFormat.VIDEO) "MP4" else "M4A" }) { vm.updateExportSettings(s.copy(format = it)) }
                }
                if (s.format == ExportFormat.VIDEO) {
                    Group(tr("Obraz", "Picture")) {
                        Chips(Icons.Rounded.HighQuality, tr("Rozdzielczość", "Resolution"), ExportSettings.RESOLUTIONS, s.shortSide, { if (it == 0) tr("Projekt (${vm.project.settings.shortSide}p)", "Project (${vm.project.settings.shortSide}p)") else if (it == 2160) "4K" else "${it}p" }) { vm.updateExportSettings(s.copy(shortSide = it)) }
                        Chips(Icons.Rounded.Speed, tr("Klatki/s", "Frames/s"), ExportSettings.FRAME_RATES, s.fps, { if (it == 0) tr("Projekt (${vm.project.settings.fps})", "Project (${vm.project.settings.fps})") else "$it" }) { vm.updateExportSettings(s.copy(fps = it)) }
                        Chips(Icons.Rounded.Tune, tr("Jakość", "Quality"), ExportQuality.entries, s.quality, { it.label }) { vm.updateExportSettings(s.copy(quality = it)) }
                        CompactChoice(Icons.Rounded.Videocam, tr("Kodek", "Codec"), VideoCodec.entries, s.codec, { if (it == VideoCodec.HEVC) tr("H.265 – mniejszy plik, nowsze urządzenia", "H.265 – smaller file, newer devices") else tr("H.264 – działa wszędzie", "H.264 – works everywhere") }, { it.label }) { vm.updateExportSettings(s.copy(codec = it)) }
                        Chips(Icons.Rounded.BrightnessMedium, tr("Nagrania HDR", "HDR footage"), HdrMode.entries, s.hdr, { it.label }) { vm.updateExportSettings(s.copy(hdr = it)) }
                    }
                }
                Group(tr("Podsumowanie", "Summary")) {
                    if (s.format == ExportFormat.VIDEO) InfoRow(Icons.Rounded.AspectRatio, tr("Wynik", "Output"), tr("${seq.resolutionLabel} · ${seq.fps} kl/s · ${(s.videoBitrate(vm.project.settings) / 100_000) / 10f} Mb/s", "${seq.resolutionLabel} · ${seq.fps} fps · ${(s.videoBitrate(vm.project.settings) / 100_000) / 10f} Mbps"))
                    InfoRow(Icons.Rounded.Timer, tr("Długość", "Length"), TimeFormat.duration(vm.project.durationMs))
                    InfoRow(Icons.Rounded.Info, tr("Szacowany rozmiar", "Estimated size"), "≈ " + TimeFormat.bytes(s.estimatedBytes(vm.project.settings, vm.project.durationMs)))
                }
                PillButton(tr("Eksportuj", "Export"), icon = Icons.Rounded.FileDownload, enabled = vm.project.durationMs > 0, modifier = Modifier.fillMaxWidth()) { vm.startExport() }
            }
        }
    }
}

// ============================================================================ ścieżki

@Composable
private fun TracksPanel(vm: EditorViewModel, onClose: () -> Unit) {
    val p = vm.project
    Panel(tr("Ścieżki", "Tracks"), onClose) {
        Text(tr("Ścieżki wideo leżą jedna nad drugą – wyższa przykrywa niższą. Żeby widzieć dwa ujęcia naraz, użyj narzędzia Układ (obok siebie, jedno nad drugim, okienko). Ścieżki audio przyjmują tylko dźwięk.", "Video tracks are stacked – a higher one covers the lower ones. To see two clips at once, use the Layout tool (side by side, stacked, window). Audio tracks accept sound only."), color = Palette.TextDim, fontSize = 11.sp)
        Group(tr("Obraz (od góry)", "Picture (from the top)")) {
            (p.videoTracks.drop(1).reversed() + p.mainTrack).forEach { t -> TrackRow(vm, t, main = t.id == p.mainTrack.id) }
        }
        Group(tr("Dźwięk", "Audio")) {
            p.audioTracks.forEach { t -> TrackRow(vm, t, main = false) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PillButton(tr("Ścieżka wideo", "Video track"), primary = false, icon = Icons.Rounded.AddCircle) { vm.addTrack(TrackKind.VIDEO) }
            PillButton(tr("Ścieżka audio", "Audio track"), primary = false, icon = Icons.Rounded.AddCircle) { vm.addTrack(TrackKind.AUDIO) }
        }
    }
}

@Composable
private fun TrackRow(vm: EditorViewModel, t: com.openclipflow.app.model.Track, main: Boolean) {
    val count = vm.project.clips.count { it.trackId == t.id }
    Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        com.openclipflow.app.ui.components.RowIcon(trackIcon(t, main))
        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
            Text(t.name + if (main) tr(" (główna)", " (main)") else "", fontSize = 13.sp, maxLines = 1)
            Text(tr("$count klipów", "$count clips"), fontSize = 10.sp, color = Palette.TextDim)
        }
        RoundIcon(Icons.Rounded.CallSplit, tr("Podziel tę ścieżkę", "Split this track"), size = 34.dp, enabled = t.id in vm.tracksUnderPlayhead()) { vm.splitTrack(t.id) }
        if (t.kind == TrackKind.VIDEO) RoundIcon(if (t.hidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, if (t.hidden) tr("Pokaż", "Show") else tr("Ukryj", "Hide"), active = t.hidden, size = 34.dp) { vm.updateTrack(t.id) { it.copy(hidden = !it.hidden) } }
        RoundIcon(if (t.muted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp, if (t.muted) tr("Włącz dźwięk", "Unmute") else tr("Wycisz", "Mute"), active = t.muted, size = 34.dp) { vm.updateTrack(t.id) { it.copy(muted = !it.muted) } }
        RoundIcon(if (t.locked) Icons.Rounded.Lock else Icons.Rounded.LockOpen, if (t.locked) tr("Odblokuj", "Unlock") else tr("Zablokuj", "Lock"), active = t.locked, size = 34.dp) { vm.updateTrack(t.id) { it.copy(locked = !it.locked) } }
        if (!main) RoundIcon(Icons.Rounded.Delete, tr("Usuń ścieżkę", "Delete track"), size = 34.dp, tint = Palette.Record) { vm.removeTrack(t.id) }
    }
}

// ============================================================================ ustawienia aplikacji

@Composable
fun SettingsPanel(vm: EditorViewModel) {
    Panel(tr("Ustawienia", "Settings"), { vm.panel = PanelKind.NONE }) {
        UpdateBanner(vm)
        Group(tr("Interfejs", "Interface")) {
            SwitchRow(Icons.Rounded.Vibration, tr("Wibracje", "Vibration"), tr("Delikatna haptyka przy dotyku przycisków", "Subtle haptics when you tap buttons"), vm.haptics) { vm.setHapticsPref(it) }
            SwitchRow(Icons.Rounded.TouchApp, tr("Linie pomocnicze w podglądzie", "Guides in the preview"), null, vm.showSafeArea) { vm.setSafeAreaPref(it) }
            SwitchRow(Icons.Rounded.GraphicEq, tr("Fale dźwięku na klipach wideo", "Waveforms on video clips"), null, vm.showWaveforms) { vm.setWaveformsPref(it) }
        }
        Group(tr("Aktualizacje", "Updates")) {
            var auto by remember { mutableStateOf(vm.settings.autoUpdateCheck) }
            SwitchRow(Icons.Rounded.SystemUpdate, tr("Sprawdzaj automatycznie", "Check automatically"), tr("Raz na kilka godzin, przy starcie aplikacji", "Every few hours, when the app starts"), auto) { auto = it; vm.settings.autoUpdateCheck = it }
            ActionRow(
                Icons.Rounded.Refresh,
                tr("Sprawdź teraz", "Check now"),
                when (val u = vm.update) {
                    UpdateState.Checking -> tr("Sprawdzanie…", "Checking…")
                    UpdateState.UpToDate -> tr("Masz najnowszą wersję", "You have the latest version")
                    is UpdateState.Failed -> u.message
                    is UpdateState.Available -> tr("Dostępna wersja ${u.info.version}", "Version ${u.info.version} available")
                    else -> tr("Zainstalowana wersja ${UpdateManager.currentVersion}", "Installed version ${UpdateManager.currentVersion}")
                },
            ) { vm.checkUpdates() }
        }
        Group(tr("O aplikacji", "About")) {
            InfoRow(Icons.Rounded.Info, tr("Wersja", "Version"), UpdateManager.currentVersion + if (BuildConfig.RELEASE_SIGNED) "" else tr(" (podpis testowy)", " (test signature)"))
            InfoRow(Icons.Rounded.Movie, tr("Silnik", "Engine"), tr("Media3 Transformer · efekty GPU · H.264 / H.265 / AAC", "Media3 Transformer · GPU effects · H.264 / H.265 / AAC"))
            ActionRow(Icons.Rounded.Person, tr("Pomysł i wykonanie", "Created by"), "Adam Rędzikowski · redzikowski.com") { vm.openUrl("https://redzikowski.com") }
            ActionRow(Icons.Rounded.Email, tr("Kontakt", "Contact"), "kontakt@redzikowski.com") { vm.openUrl("mailto:kontakt@redzikowski.com") }
            com.openclipflow.app.feedback.FeedbackEntry { open ->
                ActionRow(Icons.Rounded.BugReport, com.openclipflow.app.feedback.FeedbackText.entryTitle, com.openclipflow.app.feedback.FeedbackText.entrySubtitle) { open() }
            }
            ActionRow(Icons.Rounded.LocalCafe, tr("Postaw kawę", "Buy me a coffee"), tr("Wesprzyj rozwój na buycoffee.to", "Support development on buycoffee.to")) { vm.openUrl("https://buycoffee.to/adamredzikowski") }
            ActionRow(Icons.Rounded.Payments, "PayPal", tr("Wesprzyj rozwój przez PayPal", "Support development via PayPal")) { vm.openUrl("https://paypal.me/AdamRedzikowski") }
        }
    }
}
