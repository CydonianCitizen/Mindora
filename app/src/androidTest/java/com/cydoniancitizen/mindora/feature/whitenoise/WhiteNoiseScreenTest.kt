package com.cydoniancitizen.mindora.feature.whitenoise

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.cydoniancitizen.mindora.core.media.GuidedMeditationPlayback
import com.cydoniancitizen.mindora.core.media.GuidedPlaybackState
import com.cydoniancitizen.mindora.core.media.PlaybackFailureResult
import com.cydoniancitizen.mindora.core.session.model.MindfulnessSessionStatus
import com.cydoniancitizen.mindora.ui.theme.MindoraTheme
import java.time.Duration
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class WhiteNoiseScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val playback = FakePlayback()
    private var exits = 0

    @Test
    fun backFromTheResultClearsTheFinishedSession() {
        playback.state.value = GuidedPlaybackState.Finished(
            stepId = SOUND_ID,
            status = MindfulnessSessionStatus.COMPLETED,
            // A few milliseconds over is normal, and must not read as a second more.
            activeDuration = Duration.ofMinutes(5).plusMillis(12),
        )
        showScreen()
        composeRule.onNodeWithText("White Noise finished").assertIsDisplayed()
        composeRule.onNodeWithText("05:00", substring = true).assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Navigate back").performClick()

        composeRule.runOnIdle {
            assertEquals(listOf("clear"), playback.calls)
            assertEquals(1, exits)
        }
    }

    @Test
    fun countdownIsUnchangedWhenTheScreenIsRecreated() {
        playback.state.value = playing(Duration.ofSeconds(192))
        val restoration = StateRestorationTester(composeRule)
        val viewModel = WhiteNoiseViewModel(playback)
        restoration.setContent {
            MindoraTheme { WhiteNoiseScreen(onNavigateBack = {}, viewModel = viewModel) }
        }
        composeRule.onNodeWithText("03:12").assertIsDisplayed()

        restoration.emulateSavedInstanceStateRestore()

        composeRule.onNodeWithText("03:12").assertIsDisplayed()
    }

    @Test
    fun pauseAndResumeFollowTheStateOfThePlayer() {
        playback.state.value = playing(Duration.ofSeconds(192))
        showScreen()
        composeRule.onNodeWithText("Pause").performClick()

        // Paused from here, the notification or the headphones: the screen shows it either way.
        playback.state.value =
            GuidedPlaybackState.Paused(SOUND_ID, Duration.ZERO, null, Duration.ofSeconds(192))
        composeRule.onNodeWithText("Paused").assertIsDisplayed()
        composeRule.onNodeWithText("03:12").assertIsDisplayed()
        composeRule.onNodeWithText("Resume").performClick()

        composeRule.runOnIdle { assertEquals(listOf("pause", "play"), playback.calls) }
    }

    @Test
    fun pauseIsUnavailableWhilePreparing() {
        playback.state.value = GuidedPlaybackState.Preparing(SOUND_ID, Duration.ZERO, null)
        showScreen()

        composeRule.onNodeWithText("Pause").assertIsNotEnabled()
        composeRule.onNodeWithText("Stop").assertIsDisplayed()
    }

    @Test
    fun aSoundThatCannotStartIsReportedAndCanBeRetried() {
        playback.state.value = failed(PlaybackFailureResult.NOTHING_SAVED, Duration.ZERO)
        showScreen()
        composeRule.onNodeWithText("Audio couldn’t be played.").assertIsDisplayed()

        composeRule.onNodeWithText("Retry playback").performClick()

        composeRule.runOnIdle { assertEquals(listOf("startWhiteNoise"), playback.calls) }
    }

    @Test
    fun aSoundThatBreaksOffSaysWhatWasSavedAndLeavesCleanly() {
        playback.state.value =
            failed(PlaybackFailureResult.INTERRUPTED_SAVED, Duration.ofSeconds(192))
        showScreen()
        composeRule.onNodeWithText("Playback ended unexpectedly.", substring = true)
            .assertTextContains("03:12", substring = true)
        composeRule.onNodeWithText("Retry playback").assertDoesNotExist()

        composeRule.onNodeWithText("Done").performClick()
        composeRule.runOnIdle {
            assertEquals(listOf("clear"), playback.calls)
            assertEquals(1, exits)
        }
        composeRule.onNodeWithContentDescription("Navigate back").performClick()
        composeRule.runOnIdle {
            assertEquals(listOf("clear", "clear"), playback.calls)
            assertEquals(2, exits)
        }
    }

    private fun failed(result: PlaybackFailureResult, listened: Duration) =
        GuidedPlaybackState.PlaybackFailed(SOUND_ID, result, listened)

    private fun showScreen() {
        val viewModel = WhiteNoiseViewModel(playback)
        composeRule.setContent {
            MindoraTheme { WhiteNoiseScreen(onNavigateBack = { exits++ }, viewModel = viewModel) }
        }
    }

    private fun playing(remaining: Duration) =
        GuidedPlaybackState.Playing(SOUND_ID, Duration.ZERO, null, remaining)

    private class FakePlayback : GuidedMeditationPlayback {
        override val state = MutableStateFlow<GuidedPlaybackState>(GuidedPlaybackState.Idle)
        val calls = mutableListOf<String>()

        override fun start(stepId: String) = Unit
        override fun startWhiteNoise(soundId: String, duration: Duration) {
            calls += "startWhiteNoise"
        }
        override fun play() { calls += "play" }
        override fun pause() { calls += "pause" }
        override fun end() { calls += "end" }
        override fun retrySave() { calls += "retrySave" }
        override fun discard() { calls += "discard" }
        override fun clear() { calls += "clear" }
        override fun release() = Unit
    }

    private companion object {
        const val SOUND_ID = "white-noise"
    }
}
