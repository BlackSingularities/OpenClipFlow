@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package com.openclipflow.app.engine

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.audio.GainProcessor
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Głośność klipu na ścieżce przyciszanej pod głosem: poziom, wyciszenia na brzegach i łagodne
 * ściszenie w oknach [voice] (µs od początku klipu).
 */
class DuckedGain(
    private val volume: Float,
    private val durationUs: Long,
    private val fadeInUs: Long,
    private val fadeOutUs: Long,
    private val voice: List<LongRange>,
) : GainProcessor.GainProvider {

    fun gainAt(us: Long): Float {
        var g = volume
        if (fadeInUs > 1 && us < fadeInUs) g *= sin(us.coerceAtLeast(0) / fadeInUs.toFloat() * HALF_PI)
        val left = durationUs - us
        if (fadeOutUs > 1 && left < fadeOutUs) g *= sin(left.coerceAtLeast(0) / fadeOutUs.toFloat() * HALF_PI)
        val distance = voice.minOfOrNull { w -> if (us < w.first) w.first - us else if (us > w.last) us - w.last else 0L } ?: RAMP_US
        return g * (LEVEL + (1 - LEVEL) * min(1f, distance / RAMP_US.toFloat()))
    }

    override fun getGainFactorAtSamplePosition(samplePosition: Long, sampleRate: Int): Float =
        // Równo 1 przełącza GainProcessor w tryb „bez zmian”, który wymaga znanej granicy jego końca.
        min(gainAt(samplePosition * 1_000_000L / sampleRate), 0.9999f)

    override fun isUnityUntil(samplePosition: Long, sampleRate: Int): Long = C.TIME_UNSET

    companion object {
        /** Ok. −12 dB. */
        const val LEVEL = 0.25f
        const val RAMP_US = 350_000L
        private const val HALF_PI = (PI / 2).toFloat()
    }
}

/**
 * Redukcja szumu tła: filtr górnoprzepustowy (buczenie, wiatr) i bramka, która ścisza fragmenty
 * zbliżone do wyuczonego poziomu szumu. Głos zostaje bez zmian, cichną przerwy między słowami.
 */
class NoiseGate(private val strength: Float, private val sampleRate: Int, private val channels: Int) {
    private val b: FloatArray
    private val a: FloatArray
    private val z = Array(channels) { FloatArray(2) }
    private var level = 0f
    private var floor = 0.01f
    private var gain = 1f
    private val attack = coefficient(0.004f)
    private val release = coefficient(0.12f)
    private val levelDown = coefficient(0.03f)
    private val floorUp = coefficient(4f)
    private val floorDown = coefficient(0.15f)

    init {
        val w = (2 * PI * 90 / sampleRate).toFloat()
        val cos = kotlin.math.cos(w)
        val alpha = sin(w) / sqrt(2f)
        val a0 = 1 + alpha
        b = floatArrayOf((1 + cos) / 2 / a0, -(1 + cos) / a0, (1 + cos) / 2 / a0)
        a = floatArrayOf(-2 * cos / a0, (1 - alpha) / a0)
    }

    private fun coefficient(seconds: Float) = 1 - exp(-1f / (seconds * sampleRate))

    /** Przetwarza jedną ramkę (próbka na kanał, -1..1) w miejscu. */
    fun process(frame: FloatArray) {
        var peak = 0f
        for (c in 0 until channels) {
            val x = frame[c]
            val s = z[c]
            val y = b[0] * x + s[0]
            s[0] = b[1] * x - a[0] * y + s[1]
            s[1] = b[2] * x - a[1] * y
            frame[c] = x + (y - x) * min(1f, strength * 2)
            peak = max(peak, abs(y))
        }
        level += (peak - level) * if (peak > level) attack else levelDown
        floor += (level - floor) * if (level > floor) floorUp else floorDown
        floor = floor.coerceIn(0.0003f, 0.05f)
        // Poniżej 2× szumu – pełne ściszenie, powyżej 4× – bez zmian.
        val open = ((level / floor - 2f) / 2f).coerceIn(0f, 1f)
        val target = 1 - strength * 0.94f * (1 - open)
        gain += (target - gain) * if (target > gain) attack else release
        for (c in 0 until channels) frame[c] *= gain
    }
}

class NoiseReducer(private val strength: Float) : BaseAudioProcessor() {
    private var gate: NoiseGate? = null
    private var frame = FloatArray(0)

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT && inputAudioFormat.encoding != C.ENCODING_PCM_FLOAT) throw AudioProcessor.UnhandledAudioFormatException(inputAudioFormat)
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val size = inputBuffer.remaining() / inputAudioFormat.bytesPerFrame
        if (size == 0) return
        val g = gate ?: return
        val float = inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT
        val out = replaceOutputBuffer(size * inputAudioFormat.bytesPerFrame)
        repeat(size) {
            for (c in frame.indices) frame[c] = if (float) inputBuffer.float else inputBuffer.short / 32768f
            g.process(frame)
            for (v in frame) if (float) out.putFloat(v) else out.putShort((v * 32768f).toInt().coerceIn(-32768, 32767).toShort())
        }
        out.flip()
    }

    override fun onFlush(streamMetadata: AudioProcessor.StreamMetadata) {
        gate = NoiseGate(strength, inputAudioFormat.sampleRate, inputAudioFormat.channelCount)
        frame = FloatArray(inputAudioFormat.channelCount)
    }

    override fun onReset() {
        gate = null
    }
}
