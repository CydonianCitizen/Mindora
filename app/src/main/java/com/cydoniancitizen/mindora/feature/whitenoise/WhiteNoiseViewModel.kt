package com.cydoniancitizen.mindora.feature.whitenoise

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cydoniancitizen.mindora.core.media.GuidedMeditationPlayback
import com.cydoniancitizen.mindora.core.media.GuidedPlaybackState
import com.cydoniancitizen.mindora.core.media.PlaybackFailureResult
import com.cydoniancitizen.mindora.core.media.WhiteNoiseCatalog
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Duration
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/**
 * Drives a standalone White Noise session. It reuses the guided playback connection unchanged —
 * same service, same session, same command channel — and only maps the shared
 * [GuidedPlaybackState] onto the small [WhiteNoiseUiState] this screen needs.
 */
@HiltViewModel
class WhiteNoiseViewModel @Inject constructor(
    private val playback: GuidedMeditationPlayback,
) : ViewModel() {
    private val sound = WhiteNoiseCatalog.default
    private val selectedDuration = MutableStateFlow(WhiteNoiseDurations.default)

    val uiState: StateFlow<WhiteNoiseUiState> = combine(
        selectedDuration,
        playback.state,
        ::mapState,
    ).stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = WhiteNoiseUiState.Setup(),
    )

    fun selectDuration(duration: Duration) {
        if (uiState.value is WhiteNoiseUiState.Setup && duration in WhiteNoiseDurations.options) {
            selectedDuration.value = duration
        }
    }

    fun start() {
        val state = uiState.value
        // With some listening saved, the service keeps the result until it is acknowledged and
        // turns down a new session, so there is nothing to retry: Done is the way on.
        if (state is WhiteNoiseUiState.Setup ||
            state is WhiteNoiseUiState.PlaybackFailed &&
            state.result == PlaybackFailureResult.NOTHING_SAVED
        ) {
            playback.startWhiteNoise(sound.id, selectedDuration.value)
        }
    }

    fun pause() = playback.pause()

    fun resume() = playback.play()

    fun stop() = playback.end()

    fun retrySave() = playback.retrySave()

    fun discard() = playback.discard()

    fun done() = playback.clear()

    override fun onCleared() {
        playback.release()
        super.onCleared()
    }

    private fun mapState(
        duration: Duration,
        playbackState: GuidedPlaybackState,
    ): WhiteNoiseUiState {
        val owner = (playbackState as? GuidedPlaybackState.ForContent)?.stepId
        if (owner != null && owner != sound.id) {
            return WhiteNoiseUiState.Setup(selectedDuration = duration)
        }
        return when (playbackState) {
            GuidedPlaybackState.Connecting,
            GuidedPlaybackState.Idle,
            -> WhiteNoiseUiState.Setup(selectedDuration = duration)

            GuidedPlaybackState.Disconnected -> WhiteNoiseUiState.PlaybackFailed(
                result = PlaybackFailureResult.NOTHING_SAVED,
                activeDuration = Duration.ZERO,
            )

            // The service has no time left to report until the sound is loaded; until then the
            // countdown reads what was asked for.
            is GuidedPlaybackState.Preparing ->
                WhiteNoiseUiState.Running(playbackState.remaining ?: duration, preparing = true)

            is GuidedPlaybackState.Playing ->
                WhiteNoiseUiState.Running(playbackState.remaining ?: duration)

            is GuidedPlaybackState.Paused ->
                WhiteNoiseUiState.Running(playbackState.remaining ?: duration, paused = true)

            is GuidedPlaybackState.Saving ->
                WhiteNoiseUiState.Saving

            is GuidedPlaybackState.Finished ->
                WhiteNoiseUiState.Finished(playbackState.status, playbackState.activeDuration)

            is GuidedPlaybackState.SaveFailed ->
                WhiteNoiseUiState.SaveFailed

            // Every White Noise failure names its sound; one that names nothing is not ours.
            is GuidedPlaybackState.PlaybackFailed -> if (owner == null) {
                WhiteNoiseUiState.Setup(selectedDuration = duration)
            } else {
                WhiteNoiseUiState.PlaybackFailed(
                    playbackState.result,
                    playbackState.activeDuration,
                )
            }
        }
    }
}
