@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package com.openclipflow.app.engine

import com.openclipflow.app.tr
import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import com.google.common.collect.ImmutableList
import com.openclipflow.app.model.MediaAsset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import kotlin.coroutines.coroutineContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.max

/**
 * Fragment wideo od końca do początku. Najpierw powstaje kopia, w której każda klatka jest
 * samodzielna (kluczowa), a potem te same klatki są przepisywane w odwrotnej kolejności –
 * bez trzymania obrazów w pamięci. Dźwięk jest pomijany.
 */
object Reverser {
    suspend fun reverse(context: Context, asset: MediaAsset, fromMs: Long, toMs: Long, out: File) {
        val intra = File(context.cacheDir, "reverse-${System.nanoTime()}.mp4")
        try {
            withContext(Dispatchers.Main) { toIntra(context, asset, fromMs, toMs, intra) }
            withContext(Dispatchers.IO) { remuxReversed(intra, out) }
        } catch (e: Throwable) {
            out.delete()
            throw e
        } finally {
            intra.delete()
        }
    }

    private suspend fun toIntra(context: Context, asset: MediaAsset, fromMs: Long, toMs: Long, out: File) = suspendCancellableCoroutine { cont ->
        val w0 = max(2, asset.displayWidth)
        val h0 = max(2, asset.displayHeight)
        val k = minOf(1f, 1920f / max(w0, h0))
        val w = VideoEffects.evenPx(w0 * k)
        val h = VideoEffects.evenPx(h0 * k)
        val bitrate = (w.toLong() * h * 30 * 0.45f).toLong().coerceIn(6_000_000L, 60_000_000L).toInt()
        val item = MediaItem.Builder().setUri(asset.uri).setClippingConfiguration(
            MediaItem.ClippingConfiguration.Builder().setStartPositionMs(fromMs).setEndPositionMs(minOf(toMs, asset.durationMs)).build(),
        ).build()
        // Macierz tożsamościowa wymusza ponowne kodowanie także wtedy, gdy rozmiar się nie zmienia.
        val effects = ImmutableList.of<Effect>(Presentation.createForWidthAndHeight(w, h, Presentation.LAYOUT_SCALE_TO_FIT), StaticRgb(VideoEffects.scaleMatrix(1f, 1f, 1f)))
        val edited = EditedMediaItem.Builder(item).setRemoveAudio(true).setEffects(Effects(ImmutableList.of(), effects)).build()
        val composition = Composition.Builder(EditedMediaItemSequence.Builder(edited).build())
            .setHdrMode(Composition.HDR_MODE_TONE_MAP_HDR_TO_SDR_USING_OPEN_GL)
            .build()
        val encoders = DefaultEncoderFactory.Builder(context.applicationContext)
            .setRequestedVideoEncoderSettings(VideoEncoderSettings.Builder().setBitrate(bitrate).setiFrameIntervalSeconds(0f).build())
            .setEnableFallback(true)
            .build()
        val transformer = Transformer.Builder(context.applicationContext)
            .setVideoMimeType(MimeTypes.VIDEO_H264)
            .setEncoderFactory(encoders)
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    if (cont.isActive) cont.resume(Unit)
                }

                override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                    if (cont.isActive) cont.resumeWithException(exportException)
                }
            })
            .build()
        cont.invokeOnCancellation { android.os.Handler(android.os.Looper.getMainLooper()).post { transformer.cancel() } }
        transformer.start(composition, out.absolutePath)
    }

    private suspend fun remuxReversed(src: File, out: File) {
        val ex = MediaExtractor()
        var muxer: MediaMuxer? = null
        try {
            ex.setDataSource(src.path)
            val track = (0 until ex.trackCount).first { ex.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("video/") == true }
            val format = ex.getTrackFormat(track)
            ex.selectTrack(track)
            val times = ArrayList<Long>()
            var largest = 0L
            do {
                if (ex.sampleTime < 0) break
                check(ex.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC != 0) { tr("Koder urządzenia nie pozwala odwrócić tego filmu", "This device's encoder can't reverse this video") }
                times += ex.sampleTime
                largest = max(largest, ex.sampleSize)
            } while (ex.advance())
            check(times.isNotEmpty()) { tr("Brak klatek do odwrócenia", "No frames to reverse") }
            val m = MediaMuxer(Uri.fromFile(out).path!!, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4).also { muxer = it }
            if (format.containsKey(MediaFormat.KEY_ROTATION)) m.setOrientationHint(format.getInteger(MediaFormat.KEY_ROTATION))
            val target = m.addTrack(format)
            m.start()
            val buf = ByteBuffer.allocateDirect(largest.toInt() + 1024)
            val info = MediaCodec.BufferInfo()
            val last = times.last()
            for (i in times.indices.reversed()) {
                coroutineContext.ensureActive()
                ex.seekTo(times[i], MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                check(ex.sampleTime == times[i]) { tr("Nie można odczytać klatek w odwrotnej kolejności", "Can't read the frames in reverse order") }
                buf.clear()
                val n = ex.readSampleData(buf, 0)
                info.set(0, n, last - times[i], MediaCodec.BUFFER_FLAG_KEY_FRAME)
                m.writeSampleData(target, buf, info)
            }
            m.stop()
        } finally {
            runCatching { muxer?.release() }
            ex.release()
        }
    }
}
