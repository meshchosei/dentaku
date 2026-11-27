package de.ahgh.dentaku.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class FeedGestureTest {
    @Test fun upwardOverscrollFiresOncePerThreshold() {
        val g = FeedGesture(thresholdPx = 100f)
        assertEquals(0, g.onOverscroll(-60f))
        assertEquals(1, g.onOverscroll(-50f))   // 110 px
        assertEquals(0, g.onOverscroll(-80f))   // 190 px
        assertEquals(1, g.onOverscroll(-20f))   // 210 px
    }

    @Test fun downwardDragNeverFeeds() {
        val g = FeedGesture(thresholdPx = 100f)
        assertEquals(0, g.onOverscroll(500f))
        assertEquals(0, g.onOverscroll(0f))
    }

    @Test fun limitedPerGestureAndResetStartsFresh() {
        val g = FeedGesture(thresholdPx = 100f, maxPerGesture = 3)
        assertEquals(3, g.onOverscroll(-1000f))
        assertEquals(0, g.onOverscroll(-500f))
        g.reset()
        assertEquals(0, g.onOverscroll(-99f))
        assertEquals(1, g.onOverscroll(-1f))
    }

    @Test fun wheelPauseStartsNewGesture() {
        val g = FeedGesture(thresholdPx = 100f, maxPerGesture = 3)
        assertEquals(3, g.onOverscroll(-1000f, nowMs = 0))
        assertEquals(0, g.onOverscroll(-500f, nowMs = 100))                         // gleiche Geste
        assertEquals(1, g.onOverscroll(-100f, nowMs = 100 + FeedGesture.IDLE_RESET_MS + 1))  // nach Pause neu
    }
}
