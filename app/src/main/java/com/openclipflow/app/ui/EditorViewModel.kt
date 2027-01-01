package com.openclipflow.app.ui

import com.openclipflow.app.tr
import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.openclipflow.app.data.AppSettings
import com.openclipflow.app.data.ProjectStore
import com.openclipflow.app.data.ProjectSummary
import com.openclipflow.app.data.readLimited
import com.openclipflow.app.data.ProjectPackage
import com.openclipflow.app.engine.Exporter
import com.openclipflow.app.engine.Library
import com.openclipflow.app.engine.PreviewEngine
import com.openclipflow.app.engine.Reverser
import com.openclipflow.app.export.ExportCenter
import com.openclipflow.app.export.ExportState
import com.openclipflow.app.media.Frames
import com.openclipflow.app.media.MediaProbe
import com.openclipflow.app.model.AspectRatio
import com.openclipflow.app.model.Clip
import com.openclipflow.app.model.ExportSettings
import com.openclipflow.app.model.History
import com.openclipflow.app.model.MediaAsset
import com.openclipflow.app.model.MediaKind
import com.openclipflow.app.model.Project
import com.openclipflow.app.model.ProjectJson
import com.openclipflow.app.model.SequenceSettings
import com.openclipflow.app.model.Srt
import com.openclipflow.app.model.TimeFormat
import com.openclipflow.app.model.TimelineOps
import com.openclipflow.app.model.TitleClip
import com.openclipflow.app.model.TrackKind
import com.openclipflow.app.update.ReleaseInfo
import com.openclipflow.app.update.UpdateManager
import com.openclipflow.app.update.UpdateState
import com.openclipflow.app.update.Updates
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class Screen { HOME, EDITOR }

/** Identyfikator rzędu napisów w menu ścieżek i wyborze cięcia. */
const val TITLES_LANE = "titles"

/** Panele boczne edytora. */
enum class PanelKind { NONE, MEDIA, CLIP, TITLE, PROJECT, EXPORT, SETTINGS, TRACKS }

/** Zakładki inspektora klipu. */
enum class ClipTab(val label: String) { SPEED(tr("Prędkość", "Speed")), AUDIO(tr("Dźwięk", "Audio")), FILTER(tr("Filtry", "Filters")), ADJUST(tr("Korekcja", "Adjust")), TRANSFORM(tr("Kadr", "Framing")), TRANSITION(tr("Przejścia", "Transitions")) }

sealed interface UiEvent {
    data class Share(val file: File, val mime: String) : UiEvent
    data class OpenUrl(val url: String) : UiEvent
    data class SaveAs(val name: String, val mime: String) : UiEvent
    data class ExportProjectFile(val name: String) : UiEvent
    data class PickDocument(val target: DocTarget) : UiEvent
    data class SaveDocument(val target: DocTarget, val name: String) : UiEvent
    data object AskNotifications : UiEvent
}

/** Pojedynczy plik wybierany albo zapisywany przez okno systemowe. */
enum class DocTarget { SUBTITLES, FONT, LUT, PACKAGE }

/** Do czego wybierane są pliki w systemowym oknie wyboru. */
/** [TRACK] – na wskazaną ścieżkę ([EditorViewModel.importTrackId]). */
enum class ImportTarget { LIBRARY, TIMELINE, OVERLAY, TRACK, NEW_PROJECT, REPLACE, RELINK }

class EditorViewModel(app: Application) : AndroidViewModel(app) {
    private val context get() = getApplication<Application>()
    val store = ProjectStore(app)
    val settings = AppSettings(app)
    val preview = PreviewEngine(app)
    val events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)

    var screen by mutableStateOf(Screen.HOME)
    var projects by mutableStateOf(emptyList<ProjectSummary>())
        private set
    var thumbsVersion by mutableIntStateOf(0)
        private set

    var project by mutableStateOf(Project())
        private set
    private val history = History()
    var canUndo by mutableStateOf(false)
        private set
    var canRedo by mutableStateOf(false)
        private set

    var selection by mutableStateOf(emptySet<String>())
    var playheadMs by mutableLongStateOf(0L)
        private set
    /** Skala osi czasu: piksele (dp) na sekundę. */
    var zoom by mutableFloatStateOf(80f)

    var panel by mutableStateOf(PanelKind.NONE)
    var clipTab by mutableStateOf(ClipTab.SPEED)
    var message by mutableStateOf<String?>(null)
    var messageToken by mutableIntStateOf(0)
        private set
    var busy by mutableStateOf<String?>(null)

    var haptics by mutableStateOf(settings.haptics)
    var showSafeArea by mutableStateOf(settings.showSafeArea)
    var showWaveforms by mutableStateOf(settings.showWaveforms)
    var rippleDelete by mutableStateOf(settings.rippleDelete)
    var exportSettings by mutableStateOf(settings.export)
    val exportState: ExportState get() = ExportCenter.state

    var update by mutableStateOf<UpdateState>(UpdateState.Idle)
        private set
    var updateBannerHidden by mutableStateOf(false)

    var importTarget = ImportTarget.LIBRARY
    var replaceClipId: String? = null
    var importTrackId: String? = null

    /** Okno wyboru układu ekranu dzielonego. */
    var layoutChooser by mutableStateOf(false)

    /** Edycja ciągła (suwak, przeciąganie): historia zapisuje stan sprzed gestu tylko raz. */
    private var liveBase: Project? = null
    private var playbackJob: Job? = null

    init {
        Library.init(app)
        refreshProjects()
        viewModelScope.launch(Dispatchers.IO) { if (exportState is ExportState.Idle) Exporter.cleanOld(app) }
        preview.onEnded = { playheadMs = project.durationMs }
        observeProject()
        if (settings.autoUpdateCheck && System.currentTimeMillis() - settings.lastUpdateCheck > 6 * 3600_000L) checkUpdates(silent = true)
    }

    @OptIn(FlowPreview::class)
    private fun observeProject() {
        // Podgląd: przebudowa kompozycji chwilę po ostatniej zmianie (płynne przeciąganie suwaków).
        viewModelScope.launch {
            snapshotFlow { if (screen == Screen.EDITOR) project else null }
                .filterNotNull()
                .distinctUntilChanged()
                .debounce(180)
                .collect { p -> preview.load(p, p.settings, playheadMs) }
        }
        // Autozapis.
        viewModelScope.launch {
            snapshotFlow { if (screen == Screen.EDITOR) project else null }
                .filterNotNull()
                .distinctUntilChanged()
                .debounce(700)
                .collect { p -> withContext(Dispatchers.IO) { store.save(p) } }
        }
    }

    /** Zapis od razu, bez czekania na autozapis (aplikacja schodzi z ekranu i może zostać zamknięta). */
    fun saveNow() {
        if (screen != Screen.EDITOR) return
        commitLive()
        val p = project
        viewModelScope.launch(Dispatchers.IO) { store.save(p) }
    }

    fun toast(text: String) {
        message = text
        messageToken++
    }

    // ------------------------------------------------------------------ projekty

    fun refreshProjects() {
        viewModelScope.launch {
            projects = withContext(Dispatchers.IO) { store.list() }
            thumbsVersion++
        }
    }

    fun newProject(aspect: AspectRatio = AspectRatio.WIDE, name: String? = null) {
        val n = name ?: tr("Projekt ${projects.size + 1}", "Project ${projects.size + 1}")
        openProject(Project(name = n, settings = SequenceSettings(aspect = aspect)))
        viewModelScope.launch(Dispatchers.IO) { store.save(project) }
    }

    fun openProject(id: String) {
        viewModelScope.launch {
            val p = withContext(Dispatchers.IO) { store.load(id) }
            if (p == null) toast(tr("Nie można otworzyć projektu", "Can't open the project")) else openProject(p)
        }
    }

    /** Pliki projektu, których nie da się otworzyć. */
    var missingCount by mutableIntStateOf(0)
        private set

    private fun openProject(p: Project) {
        missingCount = 0
        history.clear()
        liveBase = null
        project = p
        selection = emptySet()
        playheadMs = 0
        panel = PanelKind.NONE
        updateHistoryFlags()
        screen = Screen.EDITOR
        viewModelScope.launch {
            val missing = withContext(Dispatchers.IO) { p.assets.count { !MediaProbe.isAvailable(context, it.uri) } }
            missingCount = missing
            if (missing > 0) toast(tr("Brak dostępu do $missing plików – połącz je ponownie w panelu Format", "Files not accessible: $missing – reconnect them in the Format panel"))
        }
    }

    fun closeEditor() {
        // Mikrofon nie może działać poza edytorem; nagranie najpierw trafia do projektu, potem zapis.
        stopRecording()
        recordSaveJob?.takeIf { it.isActive }?.let { saving ->
            if (!closingAfterRecording) {
                closingAfterRecording = true
                viewModelScope.launch {
                    saving.join()
                    closingAfterRecording = false
                    closeEditor()
                }
            }
            return
        }
        pause()
        val p = project
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                store.save(p)
                makeThumb(p)
            }
            refreshProjects()
        }
        preview.release()
        panel = PanelKind.NONE
        screen = Screen.HOME
    }

    private suspend fun makeThumb(p: Project) {
        val first = p.clipsOn(p.mainTrack.id).firstOrNull() ?: p.clips.firstOrNull { p.asset(it.assetId)?.kind != MediaKind.AUDIO } ?: return
        val asset = p.asset(first.assetId) ?: return
        val bmp: Bitmap = Frames.frame(context, asset, first.sourceInMs + 500, 240) ?: return
        store.saveThumb(p.id, bmp)
    }

    fun deleteProject(id: String) {
        viewModelScope.launch {
            // Pliki otwartego projektu mogą nie być jeszcze zapisane na dysku, a eksport może z nich czytać.
            val inUse = if (project.id == id) emptyList() else project.assets.map { it.uri }
            val exporting = exportState is ExportState.Running
            withContext(Dispatchers.IO) {
                store.delete(id)
                if (!exporting) store.deleteUnusedRecordings(inUse)
            }
            refreshProjects()
        }
    }

    fun duplicateProject(id: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { store.duplicate(id) }
            refreshProjects()
            toast(tr("Utworzono kopię projektu", "Project duplicated"))
        }
    }

    fun renameProject(id: String, name: String) {
        if (name.isBlank()) return
        if (screen == Screen.EDITOR && project.id == id) {
            edit { it.copy(name = name.trim()) }
        } else {
            viewModelScope.launch {
                withContext(Dispatchers.IO) { store.rename(id, name.trim()) }
                refreshProjects()
            }
        }
    }

    /** Eksport pliku projektu (.ocf.json) – kopia zapasowa albo przeniesienie na inne urządzenie. */
    fun exportProjectFile() {
        events.tryEmit(UiEvent.ExportProjectFile(project.name + ".ocf.json"))
    }

    fun writeProjectFile(target: Uri) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(target, "w")?.use { it.write(ProjectJson.encode(project).toByteArray()) }
                }
            }.onSuccess { toast(tr("Zapisano plik projektu", "Project file saved")) }.onFailure { toast(tr("Nie można zapisać: ${it.message}", "Can't save: ${it.message}")) }
        }
    }

    fun importProjectFile(uri: Uri) {
        busy = tr("Otwieranie projektu…", "Opening project…")
        viewModelScope.launch {
            val p = runCatching {
                withContext(Dispatchers.IO) {
                    val p = context.contentResolver.openInputStream(uri)?.buffered()?.use { input ->
                        input.mark(4)
                        val zip = input.read() == 'P'.code && input.read() == 'K'.code
                        input.reset()
                        if (zip) ProjectPackage.read(store, input) else ProjectJson.decode(input.readLimited(ProjectJson.MAX_FILE_BYTES).decodeToString(), store::isAllowedSource)
                    } ?: error(tr("Pusty plik", "Empty file"))
                    p.copy(id = com.openclipflow.app.model.newId(), updatedAt = System.currentTimeMillis()).also { store.save(it) }
                }
            }.getOrElse {
                busy = null
                toast(if (it is IllegalStateException && it !is kotlinx.coroutines.CancellationException) it.message ?: "" else tr("To nie jest plik projektu OpenClipFlow", "This is not an OpenClipFlow project file"))
                return@launch
            }
            busy = null
            refreshProjects()
            openProject(p)
        }
    }

    // ------------------------------------------------------------------ edycja i historia

    private fun updateHistoryFlags() {
        canUndo = history.canUndo
        canRedo = history.canRedo
    }

    /** Zmiana projektu zapisywana w historii jako jeden krok. */
    fun edit(transform: (Project) -> Project?): Boolean {
        commitLive()
        val before = project
        val after = transform(before) ?: return false
        if (after == before) return false
        history.record(before)
        project = after.copy(updatedAt = System.currentTimeMillis())
        updateHistoryFlags()
        pruneSelection()
        return true
    }

    /** Zmiana w trakcie gestu (bez zapisu w historii do [commitLive]). */
    fun editLive(transform: (Project) -> Project?) {
        if (liveBase == null) liveBase = project
        val after = transform(project) ?: return
        project = after
    }

    fun commitLive() {
        val base = liveBase ?: return
        liveBase = null
        if (base != project) {
            history.record(base)
            project = project.copy(updatedAt = System.currentTimeMillis())
            updateHistoryFlags()
        }
    }

    fun undo() {
        commitLive()
        val prev = history.undo(project) ?: return toast(tr("Nie ma czego cofnąć", "Nothing to undo"))
        project = prev
        updateHistoryFlags()
        pruneSelection()
    }

    fun redo() {
        commitLive()
        val next = history.redo(project) ?: return toast(tr("Nie ma czego ponowić", "Nothing to redo"))
        project = next
        updateHistoryFlags()
        pruneSelection()
    }

    private fun pruneSelection() {
        val ids = project.clips.map { it.id }.toSet() + project.titles.map { it.id }
        if (!ids.containsAll(selection)) selection = selection.intersect(ids)
        if (selection.isEmpty() && (panel == PanelKind.CLIP || panel == PanelKind.TITLE)) panel = PanelKind.NONE
    }

    // ------------------------------------------------------------------ zaznaczenie

    val selectedClip: Clip? get() = selection.singleOrNull()?.let { project.clip(it) }
    val selectedTitle: TitleClip? get() = selection.singleOrNull()?.let { project.title(it) }

    fun select(id: String?, additive: Boolean = false) {
        selection = when {
            id == null -> emptySet()
            additive -> if (id in selection) selection - id else selection + id
            else -> setOf(id)
        }
        if (selection.isEmpty() && (panel == PanelKind.CLIP || panel == PanelKind.TITLE)) panel = PanelKind.NONE
        else if (panel == PanelKind.CLIP && selectedClip == null) panel = if (selectedTitle != null) PanelKind.TITLE else PanelKind.NONE
        else if (panel == PanelKind.TITLE && selectedTitle == null) panel = if (selectedClip != null) PanelKind.CLIP else PanelKind.NONE
    }

    fun selectAll() {
        selection = project.clips.map { it.id }.toSet() + project.titles.map { it.id }
    }

    fun openClipPanel(tab: ClipTab) {
        if (selectedClip == null) return toast(tr("Zaznacz klip na osi czasu", "Select a clip on the timeline"))
        clipTab = tab
        panel = PanelKind.CLIP
    }

    // ------------------------------------------------------------------ odtwarzanie

    fun seek(ms: Long, fromUser: Boolean = true) {
        val t = ms.coerceIn(0, maxOf(0, project.durationMs))
        playheadMs = t
        if (fromUser) preview.seekTo(t)
    }

    fun togglePlay() = if (preview.isPlaying) pause() else play()

    fun play() {
        if (project.durationMs <= 0) return toast(tr("Dodaj klipy na oś czasu", "Add clips to the timeline"))
        if (playheadMs >= project.durationMs - 40) seek(0)
        preview.play()
        playbackJob?.cancel()
        playbackJob = viewModelScope.launch {
            delay(60)
            while (isActive && preview.isPlaying) {
                playheadMs = preview.currentPositionMs().coerceIn(0, project.durationMs)
                delay(16)
            }
        }
    }

    fun pause() {
        preview.pause()
        playbackJob?.cancel()
        playheadMs = preview.currentPositionMs().coerceIn(0, maxOf(0, project.durationMs)).takeIf { preview.ready } ?: playheadMs
    }

    fun stepFrames(n: Int) {
        pause()
        seek(playheadMs + n * TimeFormat.frameMs(project.settings.fps))
    }

    fun jumpToEdge(next: Boolean) {
        pause()
        val edges = (project.clips.flatMap { listOf(it.startMs, it.endMs) } + project.titles.flatMap { listOf(it.startMs, it.endMs) } + project.markers.map { it.timeMs } + 0L + project.durationMs).distinct().sorted()
        val t = if (next) edges.firstOrNull { it > playheadMs + 5 } else edges.lastOrNull { it < playheadMs - 5 }
        seek(t ?: if (next) project.durationMs else 0)
    }

    // ------------------------------------------------------------------ import

    fun requestImport(target: ImportTarget) {
        importTarget = target
    }

    fun onPicked(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val target = importTarget
        busy = tr("Importowanie ${uris.size} plików…", "Importing files: ${uris.size}…")
        viewModelScope.launch {
            var copyError: String? = null
            val assets = withContext(Dispatchers.IO) {
                uris.mapNotNull { uri ->
                    val lasting = runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }.isSuccess
                    val asset = MediaProbe.probe(context, uri)
                    // „Udostępnij” daje dostęp tylko na chwilę – bez kopii projekt straciłby plik po restarcie.
                    if (asset == null || lasting) asset
                    else runCatching { asset.copy(uri = store.copyMedia(uri, asset.name).toString()) }.onFailure { copyError = it.message }.getOrNull()
                }
            }
            busy = null
            val skipped = uris.size - assets.size
            if (assets.isEmpty()) return@launch toast(copyError ?: tr("Nie rozpoznano żadnego pliku multimedialnego", "No media files recognized"))
            if (target == ImportTarget.RELINK) return@launch relink(assets)
            if (target == ImportTarget.NEW_PROJECT) {
                val first = assets.first()
                val aspect = if (first.displayHeight > first.displayWidth) AspectRatio.PORTRAIT else AspectRatio.WIDE
                newProject(aspect)
            }
            if (target == ImportTarget.REPLACE) {
                replaceClipId?.let { replaceMedia(it, assets.first()) }
                replaceClipId = null
                return@launch
            }
            edit { p ->
                var out = p.copy(assets = p.assets + assets.filter { a -> p.assets.none { it.uri == a.uri } })
                if (target != ImportTarget.LIBRARY) {
                    var at = playheadMs
                    val added = mutableSetOf<String>()
                    // Nakładka: pierwsza ścieżka nad główną (tworzona, gdy jej brak), obraz w obrazie.
                    if (target == ImportTarget.OVERLAY && out.videoTracks.size < 2) out = TimelineOps.addTrack(out, TrackKind.VIDEO)
                    val overlayTrack = out.videoTracks.getOrNull(1)?.id
                    assets.forEach { a ->
                        val asset = out.assets.first { it.uri == a.uri }
                        val r = when (target) {
                            ImportTarget.NEW_PROJECT -> TimelineOps.appendAsset(out, asset)
                            ImportTarget.OVERLAY -> TimelineOps.insertAsset(out, asset, at, overlayTrack.takeIf { asset.kind != MediaKind.AUDIO })
                            ImportTarget.TRACK -> TimelineOps.insertAsset(out, asset, at, importTrackId)
                            else -> TimelineOps.insertAsset(out, asset, at)
                        }
                        if (r != null) {
                            var clip = r.second
                            out = r.first
                            if (target == ImportTarget.OVERLAY && clip.trackId != out.mainTrack.id && out.track(clip.trackId)?.kind == TrackKind.VIDEO) {
                                out = TimelineOps.setRegion(out, clip.id, com.openclipflow.app.model.LayoutPreset.PIP_BR) ?: out
                                clip = out.clip(clip.id) ?: clip
                            }
                            at = if (target == ImportTarget.OVERLAY) at else clip.endMs
                            added += clip.id
                        }
                    }
                    selection = added
                }
                out
            }
            if (target != ImportTarget.LIBRARY && assets.isNotEmpty()) seek(playheadMs)
            toast(if (skipped > 0) tr("Zaimportowano ${assets.size}, pominięto $skipped", "Imported ${assets.size}, skipped $skipped") else tr("Zaimportowano ${assets.size}", "Imported ${assets.size}"))
        }
    }

    /** Podłącza brakujące pliki projektu: po nazwie, a gdy się zmieniła – po rodzaju i długości albo wymiarach. */
    private suspend fun relink(found: List<MediaAsset>) {
        val missing = withContext(Dispatchers.IO) { project.assets.filter { !MediaProbe.isAvailable(context, it.uri) } }
        val left = found.toMutableList()
        val matched = mutableMapOf<String, MediaAsset>()
        fun match(test: (MediaAsset, MediaAsset) -> Boolean) = missing.filter { it.id !in matched }.forEach { m ->
            left.firstOrNull { it.kind == m.kind && test(m, it) }?.let { matched[m.id] = it; left -= it }
        }
        match { m, f -> f.name == m.name && f.durationMs >= m.durationMs - 100 }
        match { m, f -> if (m.isStill) f.width == m.width && f.height == m.height && m.width > 0 else kotlin.math.abs(f.durationMs - m.durationMs) < 50 && f.width == m.width }
        if (matched.isNotEmpty()) {
            edit { p -> p.copy(assets = p.assets.map { a -> matched[a.id]?.copy(id = a.id, addedAt = a.addedAt) ?: a }) }
        }
        missingCount = missing.size - matched.size
        toast(if (matched.isEmpty()) tr("Żaden plik nie pasuje do brakujących", "None of the files match the missing ones") else tr("Połączono ${matched.size} z ${missing.size} plików", "Reconnected ${matched.size} of ${missing.size} files"))
    }

    fun addAssetToTimeline(asset: MediaAsset, trackId: String? = null) {
        var created: Clip? = null
        val ok = edit { p ->
            TimelineOps.insertAsset(p, asset, playheadMs, trackId)?.let { (np, c) -> created = c; np }
        }
        if (!ok) return toast(tr("Nie można dodać – ścieżka zablokowana", "Can't add – the track is locked"))
        created?.let { selection = setOf(it.id) }
    }

    fun removeAsset(asset: MediaAsset) {
        val used = project.clips.count { it.assetId == asset.id }
        edit { p -> p.copy(assets = p.assets - asset, clips = p.clips.filter { it.assetId != asset.id }) }
        toast(if (used > 0) tr("Usunięto plik i $used klipów", "File removed, clips deleted: $used") else tr("Usunięto z biblioteki", "Removed from the library"))
    }

    private fun replaceMedia(clipId: String, asset: MediaAsset) {
        edit { p ->
            val c = p.clip(clipId) ?: return@edit null
            val assets = if (p.assets.any { it.uri == asset.uri }) p.assets else p.assets + asset
            val a = assets.first { it.uri == asset.uri }
            val track = p.track(c.trackId) ?: return@edit null
            if (!TimelineOps.accepts(track, a, c)) return@edit null
            val maxDur = if (a.isStill) c.durationMs else minOf(c.durationMs, (a.durationMs / c.speed).toLong())
            TimelineOps.replace(p.copy(assets = assets), c.copy(assetId = a.id, sourceInMs = 0, durationMs = maxDur))
        }.let { ok -> toast(if (ok) tr("Podmieniono materiał", "Media replaced") else tr("Ten plik nie pasuje do ścieżki", "This file doesn't fit the track")) }
    }

    // ------------------------------------------------------------------ operacje montażowe

    /** Wybór ścieżki do cięcia (gdy nic nie zaznaczono, a głowica przecina kilka ścieżek). */
    var splitChooser by mutableStateOf(false)
    /** Menu ścieżki otwarte z nagłówka na osi czasu (id ścieżki albo [TITLES_LANE]). */
    var trackMenu by mutableStateOf<String?>(null)

    /** Ścieżki (i rząd napisów), które głowica w tej chwili przecina. */
    fun tracksUnderPlayhead(): List<String> {
        val t = playheadMs
        val ids = project.tracks.filter { tr -> !tr.locked && project.clips.any { it.trackId == tr.id && it.startMs < t && t < it.endMs } }.map { it.id }
        return ids + listOfNotNull(TITLES_LANE.takeIf { project.titles.any { it.startMs < t && t < it.endMs } })
    }

    /** Narzędzie „Podziel”: z zaznaczeniem – zaznaczone; bez – pyta o ścieżkę, gdy jest wybór. */
    fun splitTool() {
        if (selection.isEmpty() && tracksUnderPlayhead().size > 1) splitChooser = true else splitAtPlayhead()
    }

    /** Tnie tylko jedną ścieżkę (albo rząd napisów) w miejscu głowicy. */
    fun splitTrack(trackId: String) {
        val t = playheadMs
        val ok = edit { p ->
            if (trackId == TITLES_LANE) {
                var out = p
                p.titles.forEach { tt -> TimelineOps.splitTitle(out, tt.id, t)?.let { out = it } }
                out.takeIf { it != p }
            } else {
                if (p.track(trackId)?.locked == true) return@edit null
                TimelineOps.splitAt(p, t, p.clips.filter { it.trackId == trackId }.map { it.id }.toSet().ifEmpty { return@edit null })
            }
        }
        val name = if (trackId == TITLES_LANE) "napisy" else project.track(trackId)?.name ?: ""
        toast(if (ok) tr("Rozcięto ścieżkę „$name” w ${TimeFormat.short(t)}", "Track “$name” split at ${TimeFormat.short(t)}") else tr("Głowica nie przecina klipu na tej ścieżce", "The playhead isn't over a clip on this track"))
    }

    fun selectTrackClips(trackId: String) {
        selection = if (trackId == TITLES_LANE) project.titles.map { it.id }.toSet() else project.clips.filter { it.trackId == trackId }.map { it.id }.toSet()
        if (selection.isEmpty()) toast(tr("Ścieżka jest pusta", "The track is empty"))
    }

    // ------------------------------------------------------------------ przenikania

    /** Ustawia przenikanie z poprzedniego ujęcia na klipie [clipId] (0 = twarde cięcie). */
    fun setDissolve(clipId: String, ms: Long, live: Boolean = false) {
        val change: (Project) -> Project? = { p -> p.clip(clipId)?.let { TimelineOps.replace(p, it.copy(dissolveInMs = ms)) } }
        if (live) editLive(change) else edit(change)
        if (!live && ms > 0) {
            val c = project.clip(clipId) ?: return
            val possible = com.openclipflow.app.model.Dissolves.maxPossible(project, c)
            if (possible < com.openclipflow.app.model.Dissolves.MIN_MS) toast(tr("Brak zapasu materiału – skróć któryś klip, żeby przenikanie miało z czego powstać", "No spare footage – trim one of the clips to make room for a dissolve"))
            else if (possible < ms) toast(tr("Przenikanie skrócone do ${TimeFormat.duration(possible)} (zapas materiału)", "Dissolve shortened to ${TimeFormat.duration(possible)} (available footage)"))
        }
    }

    fun setDissolveAll(ms: Long) {
        val ok = edit { p -> com.openclipflow.app.model.Dissolves.applyToAll(p, ms) }
        toast(if (!ok) tr("Brak stykających się klipów na głównej ścieżce", "No adjacent clips on the main track") else if (ms > 0) tr("Przenikanie na wszystkich cięciach", "Dissolve on every cut") else tr("Usunięto przenikania", "Dissolves removed"))
    }

    /** Otwiera ustawienia przejścia dla cięcia przed klipem [nextClipId]. */
    fun openCut(nextClipId: String) {
        pause()
        select(nextClipId)
        clipTab = ClipTab.TRANSITION
        panel = PanelKind.CLIP
    }

    fun splitAtPlayhead() {
        val t = playheadMs
        val sel = selection
        val ok = edit { p ->
            // Bez zaznaczenia tniemy wszystko pod głowicą, z zaznaczeniem – tylko zaznaczone.
            val clipIds = if (sel.isEmpty()) null else sel.filter { p.clip(it) != null }.toSet()
            val titleIds = if (sel.isEmpty()) p.titles.map { it.id } else sel.filter { p.title(it) != null }
            var out = p
            if (clipIds == null || clipIds.isNotEmpty()) TimelineOps.splitAt(out, t, clipIds)?.let { out = it }
            titleIds.forEach { id -> TimelineOps.splitTitle(out, id, t)?.let { out = it } }
            out.takeIf { it != p }
        }
        toast(if (ok) tr("Rozcięto w ${TimeFormat.short(playheadMs)}", "Split at ${TimeFormat.short(playheadMs)}") else tr("Głowica nie przecina zaznaczonego klipu", "The playhead isn't over the selected clip"))
    }

    fun deleteSelection(ripple: Boolean = rippleDelete) {
        if (selection.isEmpty()) return toast(tr("Nic nie zaznaczono", "Nothing selected"))
        val n = selection.count { id -> project.clip(id)?.let { !TimelineOps.isLocked(project, it) } ?: true }
        if (!edit { p -> TimelineOps.delete(p, selection, ripple) }) return toast(LOCKED)
        selection = emptySet()
        panel = PanelKind.NONE
        toast(if (n == 1) tr("Usunięto", "Deleted") else tr("Usunięto $n elementów", "Deleted $n items"))
    }

    fun duplicateSelection() {
        if (selection.isEmpty()) return toast(tr("Nic nie zaznaczono", "Nothing selected"))
        var created = emptySet<String>()
        edit { p -> TimelineOps.duplicate(p, selection)?.let { (np, ids) -> created = ids; np } }
        if (created.isNotEmpty()) selection = created else toast(LOCKED)
    }

    // ------------------------------------------------------------------ schowek

    private var copiedClips = emptyList<Clip>()
    private var copiedTitles = emptyList<TitleClip>()
    private var copiedAssets = emptyList<MediaAsset>()
    var canPaste by mutableStateOf(false)
        private set

    fun copySelection() {
        copiedClips = project.clips.filter { it.id in selection }
        copiedTitles = project.titles.filter { it.id in selection }
        copiedAssets = copiedClips.mapNotNull { project.asset(it.assetId) }.distinct()
        canPaste = copiedClips.isNotEmpty() || copiedTitles.isNotEmpty()
        toast(if (canPaste) tr("Skopiowano – wklej w miejscu głowicy", "Copied – paste at the playhead") else tr("Nic nie zaznaczono", "Nothing selected"))
    }

    /** Wkleja w miejscu głowicy; działa też w innym projekcie. */
    fun paste() {
        var created = emptySet<String>()
        edit { p -> TimelineOps.paste(p, copiedClips, copiedTitles, copiedAssets, playheadMs)?.let { (np, ids) -> created = ids; np } }
        if (created.isEmpty()) toast(tr("Nie ma gdzie wkleić – ścieżki są zablokowane", "Nowhere to paste – the tracks are locked")) else selection = created
    }

    fun detachAudio() {
        val c = selectedClip ?: return toast(tr("Zaznacz klip wideo", "Select a video clip"))
        val ok = edit { p -> TimelineOps.detachAudio(p, c.id)?.first }
        toast(if (ok) tr("Dźwięk przeniesiony na ścieżkę audio", "Audio moved to an audio track") else tr("Klip nie ma dźwięku do odłączenia", "The clip has no audio to detach"))
    }

    fun closeGaps(trackId: String = project.mainTrack.id) {
        val ok = edit { p -> TimelineOps.closeGaps(p, trackId) }
        toast(if (ok) tr("Usunięto przerwy", "Gaps closed") else tr("Brak przerw na ścieżce", "No gaps on the track"))
    }

    fun toggleMarker() {
        edit { p -> TimelineOps.toggleMarker(p, playheadMs) }
    }

    fun updateClip(c: Clip, live: Boolean = false) {
        if (TimelineOps.isLocked(project, c)) return toast(LOCKED)
        if (live) editLive { p -> TimelineOps.replace(p, c) } else edit { p -> TimelineOps.replace(p, c) }
    }

    private val LOCKED = tr("Ścieżka jest zablokowana", "The track is locked")

    // ------------------------------------------------------------------ klatki kluczowe

    /** Chwila głowicy liczona od początku klipu. */
    fun localMs(c: Clip): Long = (playheadMs - c.startMs).coerceIn(0, c.durationMs)

    fun toggleKeyframe(c: Clip) {
        val t = localMs(c)
        val k = c.keyframeNear(t)
        updateClip(if (k != null) c.withoutKeyframe(k) else c.withKeyframe(t))
    }

    fun jumpToKeyframe(c: Clip, next: Boolean) {
        val t = localMs(c)
        val times = c.keyframes.map { it.atMs }.filter { it in 0..c.durationMs }
        (if (next) times.firstOrNull { it > t + 5 } else times.lastOrNull { it < t - 5 })?.let { pause(); seek(c.startMs + it) }
    }

    // ------------------------------------------------------------------ tempo i odwracanie

    fun speedRamp(c: Clip, points: List<Float>) {
        var created = emptySet<String>()
        val ok = edit { p -> TimelineOps.speedRamp(p, c.id, points)?.let { (np, ids) -> created = ids; np } }
        if (ok) selection = created
        toast(if (ok) tr("Tempo zmienia się płynnie – klip podzielono na ${created.size} części", "Speed now changes smoothly – the clip was split into ${created.size} parts") else tr("Klip jest za krótki, zablokowany albo nie mieści się przed następnym", "The clip is too short, locked, or won't fit before the next one"))
    }

    private var reverseJob: Job? = null

    fun reverse(c: Clip) {
        val asset = project.asset(c.assetId)?.takeIf { it.kind == MediaKind.VIDEO } ?: return
        if (TimelineOps.isLocked(project, c)) return toast(LOCKED)
        if (reverseJob?.isActive == true) return
        pause()
        val projectId = project.id
        busy = tr("Odwracanie ujęcia…", "Reversing the clip…")
        reverseJob = viewModelScope.launch {
            val file = File(store.mediaDir, com.openclipflow.app.model.newId() + ".mp4")
            val result = runCatching {
                Reverser.reverse(context, asset, c.sourceInMs, c.sourceOutMs, file)
                withContext(Dispatchers.IO) { MediaProbe.probe(context, Uri.fromFile(file)) } ?: error(tr("Nie można odczytać wyniku", "Can't read the result"))
            }
            busy = null
            val made = result.getOrElse { return@launch toast(tr("Nie można odwrócić: ${it.message}", "Can't reverse: ${it.message}")) }
            if (project.id != projectId || screen != Screen.EDITOR) {
                file.delete()
                return@launch
            }
            val reversed = made.copy(name = asset.name + tr(" (wstecz)", " (reversed)"), hasAudio = false)
            val ok = edit { p ->
                val cur = p.clip(c.id) ?: return@edit null
                val swapped = TimelineOps.replace(p.copy(assets = p.assets + reversed), cur.copy(assetId = reversed.id, sourceInMs = 0, dissolveInMs = 0))
                TimelineOps.setDuration(swapped, cur.id, cur.durationMs)
            }
            if (!ok) file.delete()
            toast(if (ok) tr("Ujęcie gra wstecz (bez dźwięku)", "The clip now plays in reverse (no sound)") else tr("Klip już nie istnieje", "The clip no longer exists"))
        }
    }

    // ------------------------------------------------------------------ czcionki, LUT, napisy i paczki

    fun pickDocument(target: DocTarget) {
        events.tryEmit(UiEvent.PickDocument(target))
    }

    fun onDocumentPicked(target: DocTarget, uri: Uri) {
        viewModelScope.launch {
            runCatching {
                when (target) {
                    DocTarget.FONT -> {
                        val name = withContext(Dispatchers.IO) { Library.addFont(context, uri) }
                        fontsVersion++
                        selectedTitle?.let { updateTitle(it.copy(font = name)) }
                    }
                    DocTarget.LUT -> {
                        val name = withContext(Dispatchers.IO) { Library.addLut(context, uri) }
                        selectedClip?.let { updateClip(it.copy(lut = name, lutStrength = 1f)) }
                    }
                    DocTarget.SUBTITLES -> importSubtitles(uri)
                    DocTarget.PACKAGE -> importProjectFile(uri)
                }
            }.onFailure { toast(it.message ?: tr("Nie można odczytać pliku", "Can't read the file")) }
        }
    }

    /** Odświeża listę czcionek w panelu napisu. */
    var fontsVersion by mutableIntStateOf(0)
        private set

    private suspend fun importSubtitles(uri: Uri) {
        val cues = withContext(Dispatchers.IO) {
            context.contentResolver.openInputStream(uri)?.use { Srt.parse(Srt.decodeText(it.readLimited(Srt.MAX_FILE_BYTES))) }.orEmpty()
        }
        if (cues.isEmpty()) return toast(tr("W tym pliku nie ma napisów SRT", "This file contains no SRT subtitles"))
        edit { p ->
            p.copy(titles = p.titles + cues.map {
                TitleClip(text = it.text, startMs = it.startMs, durationMs = it.endMs - it.startMs, y = 0.86f, size = 0.05f, style = com.openclipflow.app.model.TitleStyle.SUBTITLE, bold = false, animation = com.openclipflow.app.model.TitleAnimation.NONE)
            })
        }
        toast(tr("Dodano napisy: ${cues.size}", "Subtitles added: ${cues.size}"))
    }

    fun saveSubtitles() {
        if (project.titles.isEmpty()) return toast(tr("Projekt nie ma napisów", "The project has no titles"))
        events.tryEmit(UiEvent.SaveDocument(DocTarget.SUBTITLES, project.name + ".srt"))
    }

    fun savePackage() {
        events.tryEmit(UiEvent.SaveDocument(DocTarget.PACKAGE, project.name + ".ocfz"))
    }

    fun onDocumentCreated(target: DocTarget, uri: Uri) {
        val p = project
        if (target == DocTarget.PACKAGE) busy = tr("Zapisywanie projektu z plikami…", "Saving project with media…")
        viewModelScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val out = context.contentResolver.openOutputStream(uri, "wt") ?: error(tr("Nie można zapisać pliku", "Can't save the file"))
                    if (target == DocTarget.PACKAGE) ProjectPackage.write(context, store, p, out) else out.use { it.write(Srt.encode(p.titles).toByteArray()); 0 }
                }
            }
            if (target == DocTarget.PACKAGE) busy = null
            result.onSuccess { toast(if (it > 0) tr("Zapisano bez $it niedostępnych plików", "Saved without inaccessible files: $it") else tr("Zapisano", "Saved")) }.onFailure { toast(tr("Nie można zapisać: ${it.message}", "Can't save: ${it.message}")) }
        }
    }

    /** Naklejka: emoji jako duży napis bez tła, z tą samą edycją co tekst. */
    fun addSticker(emoji: String) {
        addTitle(TitleClip(text = emoji, startMs = 0, size = 0.2f, style = com.openclipflow.app.model.TitleStyle.PLAIN, animation = com.openclipflow.app.model.TitleAnimation.POP))
    }

    var stickerChooser by mutableStateOf(false)

    fun setSpeed(clipId: String, speed: Float, live: Boolean) {
        if (live) editLive { p -> TimelineOps.setSpeed(p, clipId, speed) } else edit { p -> TimelineOps.setSpeed(p, clipId, speed) }
    }

    fun setDuration(clipId: String, ms: Long) {
        edit { p -> TimelineOps.setDuration(p, clipId, ms) }
    }

    fun applyToAll(c: Clip) {
        edit { p ->
            p.copy(clips = p.clips.map {
                if (it.id != c.id && p.track(it.trackId)?.kind == TrackKind.VIDEO && !TimelineOps.isLocked(p, it)) it.copy(filter = c.filter, filterStrength = c.filterStrength, color = c.color, lut = c.lut, lutStrength = c.lutStrength) else it
            })
        }
        toast(tr("Wygląd zastosowany do wszystkich klipów", "Look applied to all clips"))
    }

    // ------------------------------------------------------------------ ścieżki

    fun updateTrack(id: String, transform: (com.openclipflow.app.model.Track) -> com.openclipflow.app.model.Track) {
        edit { p -> p.copy(tracks = p.tracks.map { if (it.id == id) transform(it) else it }) }
    }

    fun addTrack(kind: TrackKind) {
        edit { p -> TimelineOps.addTrack(p, kind) }
    }

    fun removeTrack(id: String) {
        val ok = edit { p -> TimelineOps.removeTrack(p, id) }
        if (!ok) toast(tr("Tej ścieżki nie można usunąć", "This track can't be deleted"))
    }

    // ------------------------------------------------------------------ napisy

    fun addTitle(template: TitleClip? = null) {
        var created: TitleClip? = null
        edit { p -> TimelineOps.addTitle(p, template?.text ?: tr("Twój tekst", "Your text"), playheadMs, template).let { (np, t) -> created = t; np } }
        created?.let {
            selection = setOf(it.id)
            panel = PanelKind.TITLE
        }
    }

    fun updateTitle(t: TitleClip, live: Boolean = false) {
        if (live) editLive { p -> TimelineOps.updateTitle(p, t) } else edit { p -> TimelineOps.updateTitle(p, t) }
    }

    // ------------------------------------------------------------------ ustawienia projektu

    fun updateSequence(s: SequenceSettings) {
        edit { p -> p.copy(settings = s) }
    }

    fun setHapticsPref(v: Boolean) { haptics = v; settings.haptics = v }
    fun setSafeAreaPref(v: Boolean) { showSafeArea = v; settings.showSafeArea = v }
    fun setWaveformsPref(v: Boolean) { showWaveforms = v; settings.showWaveforms = v }
    fun setRipplePref(v: Boolean) { rippleDelete = v; settings.rippleDelete = v }

    // ------------------------------------------------------------------ eksport

    fun updateExportSettings(s: ExportSettings) {
        exportSettings = s
        settings.export = s
    }

    fun startExport() {
        if (project.durationMs <= 0) return toast(tr("Oś czasu jest pusta", "The timeline is empty"))
        if (exportState is ExportState.Running) return
        pause()
        commitLive()
        events.tryEmit(UiEvent.AskNotifications)
        ExportCenter.start(context, project, exportSettings)
    }

    fun cancelExport() {
        ExportCenter.cancel()
        toast(tr("Eksport przerwany", "Export cancelled"))
    }

    fun resetExport() = ExportCenter.reset()

    fun shareExport() {
        val out = (exportState as? ExportState.Done)?.output ?: return
        events.tryEmit(UiEvent.Share(out.file, if (out.file.extension == "m4a") "audio/mp4" else "video/mp4"))
    }

    fun saveExportAs() {
        val out = (exportState as? ExportState.Done)?.output ?: return
        events.tryEmit(UiEvent.SaveAs(out.file.name, if (out.file.extension == "m4a") "audio/mp4" else "video/mp4"))
    }

    fun writeExportTo(target: Uri) {
        val out = (exportState as? ExportState.Done)?.output ?: return
        viewModelScope.launch {
            runCatching { Exporter.copyTo(context, out.file, target) }
                .onSuccess { toast(tr("Zapisano", "Saved")) }
                .onFailure { toast(tr("Nie można zapisać: ${it.message}", "Can't save: ${it.message}")) }
        }
    }

    /** Zapisuje bieżącą klatkę źródła spod głowicy (główna ścieżka) jako zdjęcie w galerii. */
    fun saveFrame() {
        val c = TimelineOps.clipAt(project, project.mainTrack.id, playheadMs) ?: return toast(tr("Pod głowicą nie ma obrazu", "There's no picture under the playhead"))
        val asset = project.asset(c.assetId) ?: return
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                val t = c.sourceInMs + ((playheadMs - c.startMs) * c.speed).toLong()
                val bmp = Frames.fullFrame(context, asset, t) ?: return@withContext false
                val values = android.content.ContentValues().apply {
                    put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, "${project.name}-${TimeFormat.short(playheadMs).replace(':', '-')}.jpg")
                    put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
                    put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, android.os.Environment.DIRECTORY_PICTURES + "/OpenClipFlow")
                }
                val uri = context.contentResolver.insert(android.provider.MediaStore.Images.Media.getContentUri(android.provider.MediaStore.VOLUME_EXTERNAL_PRIMARY), values) ?: return@withContext false
                context.contentResolver.openOutputStream(uri)?.use { bmp.compress(Bitmap.CompressFormat.JPEG, 95, it) } != null
            }
            toast(if (ok) tr("Klatka zapisana w Obrazy/OpenClipFlow", "Frame saved to Pictures/OpenClipFlow") else tr("Nie można zapisać klatki", "Can't save the frame"))
        }
    }

    // ------------------------------------------------------------------ aktualizacje

    val updatePending: Boolean
        get() = update is UpdateState.Available || update is UpdateState.Downloading || update is UpdateState.Ready || update is UpdateState.Installing

    fun checkUpdates(silent: Boolean = false) {
        if (update is UpdateState.Checking || update is UpdateState.Downloading) return
        update = UpdateState.Checking
        viewModelScope.launch {
            update = try {
                val info = UpdateManager.latest()
                settings.lastUpdateCheck = System.currentTimeMillis()
                if (Updates.isNewer(info.version, UpdateManager.currentVersion)) UpdateState.Available(info) else UpdateState.UpToDate
            } catch (e: Exception) {
                if (silent) UpdateState.Idle else UpdateState.Failed(e.message ?: tr("Brak połączenia", "No connection"))
            }
            if (!silent && update is UpdateState.UpToDate) toast(tr("Masz najnowszą wersję", "You have the latest version"))
        }
    }

    fun updateNow() {
        when (val u = update) {
            is UpdateState.Available -> download(u.info)
            is UpdateState.Ready -> install(u.info, u.file)
            else -> Unit
        }
    }

    private fun download(info: ReleaseInfo) {
        update = UpdateState.Downloading(info, 0f)
        viewModelScope.launch {
            update = try {
                val f = UpdateManager.download(context, info) { update = UpdateState.Downloading(info, it) }
                UpdateState.Ready(info, f)
            } catch (e: Exception) {
                UpdateState.Failed(e.message ?: tr("Pobieranie nieudane", "Download failed"))
            }
            (update as? UpdateState.Ready)?.let { install(it.info, it.file) }
        }
    }

    private fun install(info: ReleaseInfo, file: File) {
        if (!UpdateManager.canInstall(context)) {
            toast(tr("Zezwól na instalowanie aplikacji z OpenClipFlow i dotknij ponownie", "Allow OpenClipFlow to install apps, then tap again"))
            UpdateManager.openInstallPermissionSettings(context)
            return
        }
        update = UpdateState.Installing(info)
        viewModelScope.launch {
            runCatching { UpdateManager.install(context, file) }.onFailure {
                update = UpdateState.Failed(it.message ?: tr("Instalacja nieudana", "Installation failed"))
            }
            delay(8000)
            if (update is UpdateState.Installing) update = UpdateState.Ready(info, file)
        }
    }

    fun openUrl(url: String) {
        events.tryEmit(UiEvent.OpenUrl(url))
    }


    // ------------------------------------------------------------------ układy ekranu i tło

    fun applySplitLayout(layout: com.openclipflow.app.model.SplitLayout) {
        val ok = edit { p -> TimelineOps.applySplitLayout(p, playheadMs, layout) }
        toast(if (ok) tr("Układ: ${layout.label}", "Layout: ${layout.label}") else tr("Pod głowicą potrzebne są dwa ujęcia – na ścieżce Wideo 1 i na ścieżce nad nią", "Two clips are needed under the playhead – on Video 1 and on a track above it"))
    }

    fun setClipLayout(clipId: String, preset: com.openclipflow.app.model.LayoutPreset) {
        edit { p -> p.clip(clipId)?.takeIf { !TimelineOps.isLocked(p, it) }?.let { TimelineOps.setRegion(p, clipId, preset) } }
    }

    fun setBackground(mode: com.openclipflow.app.model.BackgroundMode, color: Int = project.settings.background) {
        updateSequence(project.settings.copy(backgroundMode = mode, background = color))
    }

    // ------------------------------------------------------------------ stop-klatka

    /**
     * Stop-klatka: zatrzymany kadr spod głowicy (zaznaczony klip albo główna ścieżka) jako zdjęcie
     * wstawione w tym miejscu – klip zostaje rozcięty, reszta przesuwa się o długość stop-klatki.
     */
    fun freezeFrame(durationMs: Long = 2000) {
        val t = playheadMs
        val c = selectedClip?.takeIf { it.startMs <= t && t < it.endMs && project.track(it.trackId)?.kind == TrackKind.VIDEO }
            ?: TimelineOps.clipAt(project, project.mainTrack.id, t)
            ?: return toast(tr("Pod głowicą nie ma obrazu", "There's no picture under the playhead"))
        val asset = project.asset(c.assetId) ?: return
        busy = tr("Tworzenie stop-klatki…", "Creating freeze frame…")
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                val src = if (asset.isStill) 0L else c.sourceInMs + ((t - c.startMs) * c.speed).toLong()
                val bmp = Frames.fullFrame(context, asset, src) ?: return@withContext null
                val dir = File(context.filesDir, "frames").apply { mkdirs() }
                File(dir, "freeze-${System.currentTimeMillis()}.jpg").also { f -> f.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 95, it) } }
            }
            busy = null
            if (file == null) return@launch toast(tr("Nie można odczytać klatki", "Can't read the frame"))
            val still = MediaAsset(
                uri = Uri.fromFile(file).toString(),
                name = tr("Stop-klatka ${TimeFormat.short(t)}", "Freeze frame ${TimeFormat.short(t)}"),
                kind = MediaKind.IMAGE,
                durationMs = 0,
                width = asset.displayWidth,
                height = asset.displayHeight,
                hasAudio = false,
                sizeBytes = file.length(),
            )
            var created: Clip? = null
            edit { p ->
                val withAsset = p.copy(assets = p.assets + still)
                TimelineOps.insertAsset(withAsset, still, t, c.trackId)?.let { (np, clip) ->
                    created = clip
                    // Stop-klatka dziedziczy wygląd i kadr klipu, z którego pochodzi.
                    TimelineOps.replace(np, clip.copy(durationMs = durationMs, filter = c.filter, filterStrength = c.filterStrength, color = c.color, transform = c.transform.copy(kenBurns = com.openclipflow.app.model.KenBurns.NONE), opacity = c.opacity))
                        .let { out -> if (clip.trackId == out.mainTrack.id) fixRipple(out, clip, durationMs) else out }
                }
            }
            created?.let { selection = setOf(it.id) }
            toast(tr("Wstawiono stop-klatkę (${TimeFormat.duration(durationMs)})", "Freeze frame inserted (${TimeFormat.duration(durationMs)})"))
        }
    }

    /** insertAsset przesunął klipy o domyślną długość zdjęcia – korekta do faktycznej długości. */
    private fun fixRipple(p: Project, inserted: Clip, actualMs: Long): Project {
        val delta = actualMs - inserted.durationMs
        if (delta == 0L) return p
        return p.copy(clips = p.clips.map { if (it.trackId == inserted.trackId && it.id != inserted.id && it.startMs >= inserted.startMs) it.copy(startMs = it.startMs + delta) else it })
    }

    // ------------------------------------------------------------------ lektor (nagrywanie głosu)

    var recording by mutableStateOf(false)
        private set
    var recordStartMs by mutableLongStateOf(0L)
        private set
    var recordElapsedMs by mutableLongStateOf(0L)
        private set
    private var recorder: android.media.MediaRecorder? = null
    private var recordFile: File? = null
    private var recordJob: Job? = null
    /** Wstawianie zakończonego nagrania do projektu (zamknięcie edytora na nie czeka). */
    private var recordSaveJob: Job? = null
    private var closingAfterRecording = false

    /** Nagrywanie głosu od miejsca głowicy; film odtwarza się w tym czasie bez dźwięku. */
    fun startRecording() {
        if (recording || screen != Screen.EDITOR) return
        val dir = File(context.filesDir, "voice").apply { mkdirs() }
        val f = File(dir, "lektor-${System.currentTimeMillis()}.m4a")
        // Konstruktor z kontekstem istnieje dopiero od Androida 12.
        val r = if (android.os.Build.VERSION.SDK_INT >= 31) android.media.MediaRecorder(context) else @Suppress("DEPRECATION") android.media.MediaRecorder()
        try {
            r.setAudioSource(android.media.MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(android.media.MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(android.media.MediaRecorder.AudioEncoder.AAC)
            r.setAudioSamplingRate(48_000)
            r.setAudioEncodingBitRate(128_000)
            r.setAudioChannels(1)
            r.setOutputFile(f.absolutePath)
            r.prepare()
            r.start()
        } catch (e: Exception) {
            runCatching { r.release() }
            return toast(tr("Nie można uruchomić mikrofonu: ${e.message}", "Can't start the microphone: ${e.message}"))
        }
        recorder = r
        recordFile = f
        recordStartMs = playheadMs
        recordElapsedMs = 0
        recording = true
        preview.setVolume(0f)
        if (project.durationMs > playheadMs + 100) play()
        recordJob = viewModelScope.launch {
            val started = System.currentTimeMillis()
            while (isActive && recording) {
                recordElapsedMs = System.currentTimeMillis() - started
                delay(100)
            }
        }
    }

    fun stopRecording() {
        if (!recording) return
        recording = false
        recordJob?.cancel()
        val r = recorder
        recorder = null
        val ok = runCatching { r?.stop() }.isSuccess
        runCatching { r?.release() }
        pause()
        preview.setVolume(1f)
        val f = recordFile ?: return
        if (!ok || f.length() < 1000) {
            f.delete()
            return toast(tr("Nagranie za krótkie", "The recording is too short"))
        }
        val start = recordStartMs
        recordSaveJob = viewModelScope.launch {
            val asset = withContext(Dispatchers.IO) { MediaProbe.probe(context, Uri.fromFile(f)) }?.copy(name = tr("Lektor ${TimeFormat.short(start)}", "Voice-over ${TimeFormat.short(start)}"), kind = MediaKind.AUDIO)
                ?: return@launch toast(tr("Nie można odczytać nagrania", "Can't read the recording"))
            var created: Clip? = null
            edit { p ->
                val withAsset = p.copy(assets = p.assets + asset)
                // Lektor ląduje na pierwszej wolnej ścieżce audio (albo nowej) dokładnie od miejsca startu.
                TimelineOps.insertAsset(withAsset, asset, start)?.let { (np, c) -> created = c; np }
            }
            created?.let {
                selection = setOf(it.id)
                seek(it.startMs)
            }
            toast(tr("Nagrano lektora: ${TimeFormat.duration(asset.durationMs)}", "Voice-over recorded: ${TimeFormat.duration(asset.durationMs)}"))
        }
    }

    override fun onCleared() {
        if (recording) runCatching { recorder?.stop(); recorder?.release() }
        preview.release()
        super.onCleared()
    }
}
