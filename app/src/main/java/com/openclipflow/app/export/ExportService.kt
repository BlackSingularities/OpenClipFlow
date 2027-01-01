package com.openclipflow.app.export

import com.openclipflow.app.tr
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import com.openclipflow.app.MainActivity
import com.openclipflow.app.R
import kotlin.math.roundToInt

/** Utrzymuje eksport przy życiu w tle i pokazuje jego postęp w powiadomieniu. */
class ExportService : Service() {
    private var wakeLock: PowerManager.WakeLock? = null
    private var lastUpdate = 0L
    private val manager get() = getSystemService(NotificationManager::class.java)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_CANCEL) {
            ExportCenter.cancel()
            finish()
            return START_NOT_STICKY
        }
        manager.createNotificationChannel(NotificationChannel(CHANNEL, tr("Eksport filmów", "Video export"), NotificationManager.IMPORTANCE_LOW))
        val type = if (Build.VERSION.SDK_INT >= 35) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROCESSING else ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        val started = runCatching { startForeground(ID_PROGRESS, progress(0f), type) }.onFailure { Log.w("ExportService", "startForeground", it) }.isSuccess
        if (!started || ExportCenter.state !is ExportState.Running) {
            report(ExportCenter.state)
            finish()
            return START_NOT_STICKY
        }
        manager.cancel(ID_RESULT)
        wakeLock = wakeLock ?: getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "OpenClipFlow:eksport").apply {
            setReferenceCounted(false)
            acquire(MAX_MS)
        }
        ExportCenter.onChange = ::onState
        return START_NOT_STICKY
    }

    private fun onState(s: ExportState) {
        if (s is ExportState.Running) {
            val now = SystemClock.elapsedRealtime()
            if (now - lastUpdate < 1000) return
            lastUpdate = now
            manager.notify(ID_PROGRESS, progress(s.progress))
        } else {
            report(s)
            finish()
        }
    }

    private fun finish() {
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    /** Limit czasu usługi (Android 15+: 6 godzin na dobę) – system wymaga zakończenia jej od razu. */
    override fun onTimeout(startId: Int, fgsType: Int) = finish()

    override fun onDestroy() {
        ExportCenter.onChange = null
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
        super.onDestroy()
    }

    private fun report(s: ExportState) {
        if (ExportCenter.appVisible) return
        val title = when (s) {
            is ExportState.Done -> tr("Film gotowy", "Video ready")
            is ExportState.Failed -> tr("Eksport nieudany", "Export failed")
            else -> return
        }
        manager.notify(ID_RESULT, base(title, if (s is ExportState.Failed) s.message else ExportCenter.projectName).setAutoCancel(true).build())
    }

    private fun progress(p: Float): Notification {
        val percent = (p * 100).roundToInt()
        val cancel = PendingIntent.getService(this, 1, Intent(this, ExportService::class.java).setAction(ACTION_CANCEL), PendingIntent.FLAG_IMMUTABLE)
        return base(tr("Eksport: $percent%", "Exporting: $percent%"), ExportCenter.projectName)
            .setProgress(100, percent, percent == 0)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(Notification.Action.Builder(null, tr("Przerwij", "Cancel"), cancel).build())
            .build()
    }

    private fun base(title: String, text: String) = Notification.Builder(this, CHANNEL)
        .setSmallIcon(android.R.drawable.stat_sys_upload)
        .setContentTitle(title)
        .setContentText(text)
        .setContentIntent(PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE))

    private companion object {
        const val CHANNEL = "export"
        const val ID_PROGRESS = 41
        const val ID_RESULT = 42
        const val ACTION_CANCEL = "com.openclipflow.app.CANCEL_EXPORT"
        const val MAX_MS = 6 * 3600_000L
    }
}
