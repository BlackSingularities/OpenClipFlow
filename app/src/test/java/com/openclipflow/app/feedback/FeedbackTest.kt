package com.openclipflow.app.feedback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedbackTest {
    @Test fun personalPathsAreRemoved() {
        val out = Feedback.withoutPersonalPaths(
            "java.io.FileNotFoundException: /storage/emulated/0/Movies/Moje wakacje.mp4: open failed: ENOENT\n" +
                "Caused by: content://com.android.providers/document/Slub%20Ani.mp4 (Urodziny.MOV)\n\tat g7.b.b(r8-map-id-75:167)",
        )
        listOf("wakacje", "Slub", "Urodziny", "storage").forEach { assertFalse(it, it in out) }
        assertTrue("open failed: ENOENT" in out)
        assertTrue("at g7.b.b(r8-map-id-75:167)" in out)
    }

    @Test fun ordinaryStackIsUnchanged() {
        val s = "java.lang.ClassCastException: g7.s0 cannot be cast to g7.v0\n\tat android.os.Looper.loop(Looper.java:422)"
        assertEquals(s, Feedback.withoutPersonalPaths(s))
    }
}
