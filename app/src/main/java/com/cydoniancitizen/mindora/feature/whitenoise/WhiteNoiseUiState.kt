package com.cydoniancitizen.mindora.feature.whitenoise

import com.cydoniancitizen.mindora.core.media.PlaybackFailureResult
import com.cydoniancitizen.mindora.core.session.model.MindfulnessSessionStatus
import java.time.Duration

/** The few durations a White Noise session can run for, mirroring the free meditation choices. */
internal object WhiteNoiseDurations {
    val options: List<Duration> = listOf(5L, 10L, 20L, 30L).map(Duration::ofMinutes)
    val default: Duration = Duration.ofMinutes(10)
}

sealed interface WhiteNoiseUiState {
    data class Setup(
        val selectedDuration: Duration = WhiteNoiseDurations.default,
        val availableDurations: List<Duration> = WhiteNoiseDurations.options,
    ) : WhiteNoiseUiState

    /**
     * A session is under way: the sound is looping, or [paused], or still [preparing]. [remaining]
     * comes from the timer in the playback service, the one that ends the session, so a recreated
     * screen or a reopened app shows the same countdown it left.
     */
    data class Running(
        val remaining: Duration,
        val preparing: Boolean = false,
        val paused: Boolean = false,
    ) : WhiteNoiseUiState

    data object Saving : WhiteNoiseUiState

    data class Finished(
        val status: MindfulnessSessionStatus,
        val activeDuration: Duration,
    ) : WhiteNoiseUiState

    data object SaveFailed : WhiteNoiseUiState

    /** The sound could not start, or broke off; [result] tells whether any listening was saved. */
    data class PlaybackFailed(
        val result: PlaybackFailureResult,
        val activeDuration: Duration,
    ) : WhiteNoiseUiState
}
