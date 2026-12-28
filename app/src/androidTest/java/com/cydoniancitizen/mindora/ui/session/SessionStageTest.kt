package com.cydoniancitizen.mindora.ui.session

import android.view.View
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.cydoniancitizen.mindora.feature.breathing.BreathingExerciseScreen
import com.cydoniancitizen.mindora.feature.breathing.BreathingExerciseUiState
import com.cydoniancitizen.mindora.feature.breathing.BreathingPhase
import com.cydoniancitizen.mindora.feature.freemeditation.FreeMeditationScreen
import com.cydoniancitizen.mindora.feature.freemeditation.FreeMeditationUiState
import com.cydoniancitizen.mindora.ui.theme.MindoraTheme
import java.time.Duration
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** What the two screens built on [SessionStage] owe the user on any screen size. */
class SessionStageTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var size by mutableStateOf(DpSize(360.dp, 720.dp))
    private lateinit var view: View

    @Test
    fun meditationActionsAreOnScreenWithoutScrolling() {
        var state by mutableStateOf<FreeMeditationUiState>(FreeMeditationUiState.Setup())
        show { FreeMeditation(state) }

        SIZES.forEach { stage ->
            size = stage
            state = FreeMeditationUiState.Setup()
            assertInsideStage("Start session")
            state = meditationRunning
            assertInsideStage("Pause")
            assertInsideStage("End")
        }
    }

    @Test
    fun breathingActionsAreOnScreenWithoutScrolling() {
        var state by mutableStateOf<BreathingExerciseUiState>(BreathingExerciseUiState.Setup())
        show { Breathing(state) }

        SIZES.forEach { stage ->
            size = stage
            state = BreathingExerciseUiState.Setup()
            assertInsideStage("Start")
            state = breathingRunning
            assertInsideStage("Pause")
            assertInsideStage("End")
        }
    }

    @Test
    fun countdownStaysInPlaceWhenAShortStageStartsAndPauses() {
        var state by mutableStateOf<FreeMeditationUiState>(FreeMeditationUiState.Setup())
        show { FreeMeditation(state) }

        PORTRAIT_SIZES.forEach { stage ->
            size = stage
            state = FreeMeditationUiState.Setup()
            val setup = composeRule.onNodeWithText("10:00").getUnclippedBoundsInRoot()
            state = meditationRunning
            assertEquals(setup, composeRule.onNodeWithText("10:00").getUnclippedBoundsInRoot())
            state = meditationPaused
            assertEquals(setup, composeRule.onNodeWithText("10:00").getUnclippedBoundsInRoot())
        }
    }

    @Test
    fun screenIsKeptOnOnlyWhileAMeditationRuns() {
        var state by mutableStateOf<FreeMeditationUiState>(FreeMeditationUiState.Setup())
        show { FreeMeditation(state) }
        assertKeptOn(false)

        state = meditationRunning
        assertKeptOn(true)
        state = meditationPaused
        assertKeptOn(false)
    }

    @Test
    fun screenIsKeptOnOnlyWhileABreathingExerciseRuns() {
        var state by mutableStateOf<BreathingExerciseUiState>(BreathingExerciseUiState.Setup())
        show { Breathing(state) }
        assertKeptOn(false)

        state = breathingRunning
        assertKeptOn(true)
        state = BreathingExerciseUiState.Setup()
        assertKeptOn(false)
    }

    private fun show(content: @Composable () -> Unit) {
        composeRule.setContent {
            view = LocalView.current
            MindoraTheme { content() }
        }
    }

    private fun assertInsideStage(label: String) {
        val stage = composeRule.onNodeWithTag(STAGE).getUnclippedBoundsInRoot()
        val node: SemanticsNodeInteraction = composeRule.onNodeWithText(label)
        val whole = node.getUnclippedBoundsInRoot()
        val where = "$label at $whole, stage $stage"

        assertTrue(where, whole.top >= stage.top && whole.bottom <= stage.bottom)
        // A button left without room is squashed rather than pushed out, down to nothing at all.
        assertTrue(where, whole.bottom - whole.top >= 40.dp)
        // Both are measured against the root, which in a landscape stage wider than the test
        // window cuts the sides off as well: only the height says whether a scroll hides it.
        val visible = node.getBoundsInRoot()
        assertEquals(where, whole.bottom - whole.top, visible.bottom - visible.top)
    }

    private fun assertKeptOn(expected: Boolean) = composeRule.runOnIdle {
        if (expected) assertTrue(view.keepScreenOn) else assertFalse(view.keepScreenOn)
    }

    @Composable
    private fun FreeMeditation(state: FreeMeditationUiState) = FreeMeditationScreen(
        uiState = state,
        onBack = {},
        onSelectDuration = {},
        onStart = {},
        onPause = {},
        onResume = {},
        onRequestEnd = {},
        onDismissEnd = {},
        onConfirmEnd = {},
        onRetrySave = {},
        onDiscard = {},
        onDone = {},
        modifier = Modifier.requiredSize(size).testTag(STAGE),
    )

    @Composable
    private fun Breathing(state: BreathingExerciseUiState) = BreathingExerciseScreen(
        uiState = state,
        onBack = {},
        onStart = {},
        onPause = {},
        onResume = {},
        onRequestEnd = {},
        onDismissEnd = {},
        onConfirmEnd = {},
        onRetrySave = {},
        onDiscard = {},
        onDone = {},
        modifier = Modifier.requiredSize(size).testTag(STAGE),
    )

    private companion object {
        const val STAGE = "stage"

        /** A common small phone, a very small one, and the first on its side. */
        val PORTRAIT_SIZES = listOf(DpSize(360.dp, 720.dp), DpSize(320.dp, 568.dp))
        val SIZES = PORTRAIT_SIZES + DpSize(720.dp, 360.dp)

        val meditationRunning = FreeMeditationUiState.Running(
            startedAt = Instant.EPOCH,
            accumulatedActiveDuration = Duration.ZERO,
            resumedAtElapsedRealtimeMillis = 0L,
            activeDuration = Duration.ZERO,
            plannedDuration = Duration.ofMinutes(10),
            remainingDuration = Duration.ofMinutes(10),
        )
        val meditationPaused = FreeMeditationUiState.Paused(
            startedAt = Instant.EPOCH,
            activeDuration = Duration.ZERO,
            plannedDuration = Duration.ofMinutes(10),
            remainingDuration = Duration.ofMinutes(10),
        )
        val breathingRunning = BreathingExerciseUiState.Running(
            startedAt = Instant.EPOCH,
            accumulatedActiveDuration = Duration.ZERO,
            resumedAtElapsedRealtimeMillis = 0L,
            currentPhase = BreathingPhase.INHALE,
            currentCycle = 1,
            totalCycles = 5,
            phaseRemainingDuration = Duration.ofSeconds(4),
            totalRemainingDuration = Duration.ofSeconds(50),
            activeDuration = Duration.ZERO,
            phaseProgress = 0f,
        )
    }
}
