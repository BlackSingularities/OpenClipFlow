package com.openclipflow.app.export

import com.openclipflow.app.tr
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.openclipflow.app.engine.ExportOutput
import com.openclipflow.app.engine.Exporter
import com.openclipflow.app.model.ExportSettings
import com.openclipflow.app.model.Project
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

sealed interface ExportState {
    data object Idle : ExportState
    data class Running(val progress: Float) : ExportState
    data class Done(val output: ExportOutput) : ExportState
    data class Failed(val message: String) : ExportState
}

/** Trwający eksport – niezależny od ekranu, więc zamknięcie okna aplikacji go nie przerywa. */
object ExportCenter {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var job: Job? = null

    var state by mutableStateOf<ExportState>(ExportState.Idle)
        private set
    var projectName = ""
        private set

    /** Powiadomienie (ustawia [ExportService]). */
    internal var onChange: ((ExportState) -> Unit)? = null
    /** Czy okno aplikacji jest widoczne – wtedy wynik widać na ekranie i powiadomienie jest zbędne. */
    var appVisible = false

    private fun set(s: ExportState) {
        state = s
        onChange?.invoke(s)
    }

    fun start(context: Context, project: Project, settings: ExportSettings) {
        if (state is ExportState.Running) return
        val app = context.applicationContext
        projectName = project.name
        set(ExportState.Running(0f))
        // Bez usługi (odmowa systemu) eksport i tak trwa, dopóki aplikacja jest na ekranie.
        runCatching { app.startForegroundService(Intent(app, ExportService::class.java)) }.onFailure { Log.w("ExportCenter", "Usługa eksportu", it) }
        job = scope.launch {
            val result = try {
                ExportState.Done(Exporter.export(app, project, settings) { set(ExportState.Running(it)) })
            } catch (e: CancellationException) {
                return@launch
            } catch (e: Exception) {
                ExportState.Failed(e.message ?: tr("Nieznany błąd", "Unknown error"))
            }
            set(result)
        }
    }

    fun cancel() {
        if (state !is ExportState.Running) return
        job?.cancel()
        job = null
        set(ExportState.Idle)
    }

    fun reset() {
        if (state !is ExportState.Running) set(ExportState.Idle)
    }
}
