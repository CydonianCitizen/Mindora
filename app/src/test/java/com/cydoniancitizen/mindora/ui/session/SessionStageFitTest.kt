package com.cydoniancitizen.mindora.ui.session

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class SessionStageFitTest {
    @Test
    fun `a stage with room for everything keeps the full sizes`() {
        assertEquals(StageFit(headerHeight = 128.dp, circleSize = 320.dp), fitRing(WANTED))
        assertEquals(StageFit(headerHeight = 128.dp, circleSize = 320.dp), fitRing(1_200.dp))
    }

    @Test
    fun `a short stage takes what is missing from the heading band first`() {
        assertEquals(
            StageFit(headerHeight = 108.dp, circleSize = 320.dp),
            fitRing(WANTED - 20.dp),
        )
    }

    @Test
    fun `the circle gives way once the heading band is at its smallest`() {
        assertEquals(
            StageFit(headerHeight = 96.dp, circleSize = 260.dp),
            fitRing(WANTED - 92.dp),
        )
    }

    @Test
    fun `neither shrinks past its minimum however short the stage`() {
        val smallest = StageFit(headerHeight = 96.dp, circleSize = 160.dp)

        assertEquals(smallest, fitRing(WANTED - 192.dp))
        assertEquals(smallest, fitRing(100.dp))
    }

    private fun fitRing(stageHeight: Dp) = fitStage(
        stageHeight = stageHeight,
        circleSize = SessionStageMetrics.MeditationRing,
        roomBelow = SessionStageMetrics.MeditationRoomBelow,
    )

    private companion object {
        /** 8 above, 128 heading, 20 + 320 + 20 around and in the ring, 268 below, 16 at the end. */
        val WANTED = 780.dp
    }
}
