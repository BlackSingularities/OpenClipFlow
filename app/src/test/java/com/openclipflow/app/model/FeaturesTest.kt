package com.openclipflow.app.model

import com.openclipflow.app.data.ProjectPackage
import com.openclipflow.app.engine.CubeLut
import com.openclipflow.app.engine.DuckedGain
import com.openclipflow.app.engine.NoiseGate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

class FeaturesTest {
    private val video = MediaAsset(id = "a", uri = "content://a", name = "a.mp4", kind = MediaKind.VIDEO, durationMs = 20_000)
    private val music = MediaAsset(id = "m", uri = "content://m", name = "m.mp3", kind = MediaKind.AUDIO, durationMs = 60_000)
    private fun clip(id: String, start: Long, dur: Long, track: String = "v1", asset: String = "a") = Clip(id = id, assetId = asset, trackId = track, startMs = start, durationMs = dur)
    private fun project(vararg c: Clip) = Project(assets = listOf(video, music), clips = c.toList())
    private fun Project.lock(id: String) = copy(tracks = tracks.map { if (it.id == id) it.copy(locked = true) else it })

    // --- klatki kluczowe

    @Test fun keyframesInterpolateAndHoldAtEnds() {
        val c = clip("c", 0, 4_000).copy(keyframes = listOf(Keyframe(1_000, scale = 1f), Keyframe(3_000, scale = 2f, opacity = 0f)))
        assertEquals(1f, c.poseAt(0).scale, 1e-4f)
        assertEquals(1.5f, c.poseAt(2_000).scale, 1e-4f)
        assertEquals(0.5f, c.poseAt(2_000).opacity, 1e-4f)
        assertEquals(2f, c.poseAt(4_000).scale, 1e-4f)
    }

    @Test fun splitAndTrimKeepMotion() {
        val c = clip("c", 1_000, 4_000).copy(keyframes = listOf(Keyframe(0, offsetX = 0f), Keyframe(4_000, offsetX = 1f)))
        val before = c.poseAt(2_500).offsetX
        val right = TimelineOps.split(project(c), "c", 3_000)!!.clipsOn("v1")[1]
        assertEquals(before, right.poseAt(500).offsetX, 1e-4f)
        val trimmed = TimelineOps.trimStart(project(c), "c", 2_000)!!.clip("c")!!
        assertEquals(before, trimmed.poseAt(1_500).offsetX, 1e-4f)
        val fast = TimelineOps.setSpeed(project(c), "c", 2f)!!.clip("c")!!
        assertEquals(before, fast.poseAt(1_250).offsetX, 1e-4f)
    }

    @Test fun editingPoseWritesKeyframeOnlyWhenAnimated() {
        val c = clip("c", 0, 4_000)
        assertTrue(c.withPose(1_000, Transform(scale = 2f)).keyframes.isEmpty())
        val k = c.withKeyframe(0).withPose(2_000, Transform(scale = 2f)).withPose(2_030, Transform(scale = 3f))
        assertEquals(listOf(0L, 2_000L), k.keyframes.map { it.atMs })
        assertEquals(3f, k.poseAt(2_000).scale, 0f)
        val single = k.withoutKeyframe(k.keyframes[0])
        assertEquals(3f, single.withoutKeyframe(single.keyframes[0]).transform.scale, 0f)
    }

    // --- tempo

    @Test fun speedRampIsContiguousAndStaysInSource() {
        val p = project(clip("c", 1_000, 6_000), clip("n", 7_000, 1_000))
        val (out, ids) = TimelineOps.speedRamp(p, "c", listOf(0.5f, 1f, 3f))!!
        val parts = out.clipsOn("v1").filter { it.id in ids }
        assertEquals(12, parts.size)
        assertEquals(1_000L, parts.first().startMs)
        parts.zipWithNext().forEach { (a, b) ->
            assertEquals(a.endMs, b.startMs)
            assertTrue(a.sourceOutMs <= b.sourceInMs + 1)
            assertTrue(a.speed < b.speed)
        }
        assertTrue(parts.last().sourceOutMs <= 6_001)
        assertEquals(parts.last().endMs, out.clip("n")!!.startMs)
        assertNull(TimelineOps.speedRamp(project(clip("c", 0, 500)), "c", listOf(1f, 2f)))
    }

    // --- blokada

    @Test fun lockedTrackIsNotEdited() {
        val p = project(clip("c", 0, 2_000), clip("d", 3_000, 2_000)).lock("v1")
        assertEquals(p, TimelineOps.delete(p, setOf("c"), ripple = true))
        assertEquals(p, TimelineOps.closeGaps(p, "v1"))
        assertNull(TimelineOps.setSpeed(p, "c", 2f))
        assertNull(TimelineOps.trimEnd(p, "c", 1_000))
        assertNull(TimelineOps.moveGroup(p, setOf("c"), 500))
        assertNull(TimelineOps.duplicate(p, setOf("c")))
        assertNull(TimelineOps.detachAudio(p, "c"))
        assertNull(TimelineOps.speedRamp(p, "c", listOf(1f, 2f)))
        assertNull(TimelineOps.removeTrack(p.lock("v2"), "v2"))
    }

    // --- schowek

    @Test fun pasteKeepsSpacingAndBringsAssets() {
        val a = clip("x", 5_000, 1_000)
        val b = clip("y", 7_000, 1_000)
        val t = TitleClip(text = "t", startMs = 6_000)
        val (out, ids) = TimelineOps.paste(Project(), listOf(a, b), listOf(t), listOf(video), 2_000)!!
        assertEquals(listOf(2_000L, 4_000L), out.clipsOn("v1").map { it.startMs })
        assertEquals(3_000L, out.titles.single().startMs)
        assertEquals(listOf(video), out.assets)
        assertEquals(3, ids.size)
        assertFalse("x" in ids)
    }

    // --- dźwięk

    @Test fun voiceWindowsSkipDuckedAndMuted() {
        val base = project(clip("v", 1_000, 1_000, "a1", "m"), clip("w", 1_800, 1_000, "a1", "m"), clip("m", 0, 9_000, "a2", "m"))
        val p = base.copy(tracks = base.tracks.map { if (it.id == "a2") it.copy(duck = true) else it })
        assertEquals(listOf(1_000L..2_800L), TimelineOps.voiceWindows(p))
    }

    @Test fun duckedGainDipsUnderVoice() {
        val g = DuckedGain(1f, 10_000_000, 0, 0, listOf(4_000_000L..6_000_000L))
        assertEquals(1f, g.gainAt(1_000_000), 1e-3f)
        assertEquals(DuckedGain.LEVEL, g.gainAt(5_000_000), 1e-3f)
        assertTrue(g.gainAt(3_850_000) in 0.3f..0.9f)
        assertTrue(g.getGainFactorAtSamplePosition(48_000, 48_000) < 1f)
    }

    @Test fun noiseGateLowersNoiseButKeepsVoice() {
        val rate = 48_000
        val gate = NoiseGate(1f, rate, 1)
        val rnd = java.util.Random(1)
        var noiseIn = 0.0
        var noiseOut = 0.0
        var voiceIn = 0.0
        var voiceOut = 0.0
        val f = FloatArray(1)
        for (i in 0 until rate * 4) {
            val t = i / rate.toFloat()
            val voice = t in 2f..3f
            val x = (rnd.nextGaussian() * 0.004).toFloat() + if (voice) (0.4f * sin(2 * PI * 440 * t)).toFloat() else 0f
            f[0] = x
            gate.process(f)
            if (t in 1f..2f) { noiseIn += x * x; noiseOut += f[0] * f[0] }
            if (t in 2.1f..2.9f) { voiceIn += x * x; voiceOut += f[0] * f[0] }
        }
        assertTrue("szum ${noiseOut / noiseIn}", noiseOut < noiseIn * 0.1)
        assertTrue("głos ${voiceOut / voiceIn}", voiceOut > voiceIn * 0.85)
    }

    // --- SRT

    @Test fun srtRoundTripAndSloppyFiles() {
        val text = "\uFEFF1\r\n00:00:01,500 --> 00:00:03,000\r\n<i>Zażółć</i>\r\ngęślą\r\n\r\n2\r\n0:04.5 --> 0:06.25\r\nDwa\r\n3\r\n01:00:00,000 --> 01:00:01,000\r\nTrzy"
        val cues = Srt.parse(text)
        assertEquals(listOf(Srt.Cue(1_500, 3_000, "Zażółć\ngęślą"), Srt.Cue(4_500, 6_250, "Dwa"), Srt.Cue(3_600_000, 3_601_000, "Trzy")), cues)
        val out = Srt.encode(cues.map { TitleClip(text = it.text, startMs = it.startMs, durationMs = it.endMs - it.startMs) })
        assertEquals(cues, Srt.parse(out))
        assertEquals("Zażółć", Srt.decodeText("Zażółć".toByteArray(charset("windows-1250"))))
    }

    // --- LUT

    private fun cube(f: (Int, Int, Int) -> String) = "TITLE \"x\"\nLUT_3D_SIZE 2\n" + (0..1).flatMap { b -> (0..1).flatMap { g -> (0..1).map { r -> f(r, g, b) } } }.joinToString("\n")

    @Test fun cubeLutOrderAndBlend() {
        val id = CubeLut.parse(cube { r, g, b -> "$r $g $b" })
        assertEquals(0xFFFF0000.toInt(), id[1][0][0])
        assertEquals(0xFF0000FF.toInt(), id[0][0][1])
        val inv = CubeLut.parse(cube { r, g, b -> "${1 - r} ${1 - g} ${1 - b}" })
        assertTrue(abs((CubeLut.blend(inv, 0.5f)[1][0][0] shr 16 and 255) - 128) <= 1)
        listOf("LUT_3D_SIZE 999", "LUT_3D_SIZE 2\n0 0 0", "0 0 0", "LUT_3D_SIZE 2\nx y z", "").forEach { assertTrue(it, runCatching { CubeLut.parse(it) }.isFailure) }
    }

    // --- pliki z zewnątrz

    @Test fun unsafeNamesAreRejected() {
        assertEquals("", ProjectJson.safeFileName("../x.ttf"))
        assertEquals("", ProjectJson.safeFileName("a\\b"))
        assertEquals("Moja czcionka.ttf", ProjectJson.safeFileName("Moja czcionka.ttf"))
        listOf("project.json", "media/0.mp4", "fonts/Ą b.ttf").forEach { assertTrue(it, ProjectPackage.isSafeEntry(it)) }
        listOf("../project.json", "media/../x", "media/a/b", "fonts/../x", "/etc/x", "projects/x.json").forEach { assertFalse(it, ProjectPackage.isSafeEntry(it)) }
        val p = project(clip("c", 0, 1_000).copy(lut = "../../x", keyframes = listOf(Keyframe(5, scale = 1e9f), Keyframe(5), Keyframe(1))))
        val c = ProjectJson.decode(ProjectJson.encode(p)).clips.single()
        assertEquals("", c.lut)
        assertEquals(listOf(1L, 5L), c.keyframes.map { it.atMs })
        assertEquals(10f, c.keyframes[1].scale, 0f)
    }
}
