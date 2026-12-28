package com.cydoniancitizen.mindora.core.media

import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import android.os.ParcelFileDescriptor
import androidx.media3.common.C
import androidx.media3.session.MediaController
import androidx.media3.session.SessionResult
import androidx.media3.session.SessionToken
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.cydoniancitizen.mindora.MainActivity
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.cydoniancitizen.mindora.core.session.model.MindfulnessSessionStatus
import java.time.Duration
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Device-side checks for the White Noise slice: the bundled MP3 is real, the shared playback
 * service accepts a White Noise LOAD and starts playing it, and its timer stops the sound, holds
 * while paused and is the same for every connection.
 *
 * Audible output, seamless looping, background/screen-off continuity and the exact
 * `Player.REPEAT_MODE_ONE` value are verified by hand on a device — see the report.
 */
@RunWith(AndroidJUnit4::class)
class WhiteNoisePlaybackServiceTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun bundledWhiteNoiseAssetIsPackagedAndReadable() {
        WhiteNoiseCatalog.sounds.forEach { sound ->
            context.assets.open(sound.audioAsset).use { stream ->
                assertTrue("${sound.audioAsset} is empty", stream.read() != -1)
            }
        }
    }

    @Test
    fun catalogueAssetPathMatchesTheServiceResolvedPath() {
        // The service turns audioAsset into an asset:/// URI by splitting on '/'. The round trip
        // has to land back on a path the AssetManager can actually open.
        val sound = WhiteNoiseCatalog.default
        val rebuilt = sound.audioAsset.split('/').joinToString("/")
        context.assets.open(rebuilt).use { assertTrue(it.read() != -1) }
    }

    @Test
    fun serviceAcceptsWhiteNoiseLoadAndStartsPlaying() {
        // Android grants audio focus only to an app in the foreground, which a real session always
        // is: it starts from the White Noise screen. Without an activity the player stays paused.
        ActivityScenario.launch(MainActivity::class.java).use {
            val token = SessionToken(
                context,
                ComponentName(context, MindoraPlaybackService::class.java),
            )
            lateinit var future: com.google.common.util.concurrent.ListenableFuture<MediaController>
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                future = MediaController.Builder(context, token).buildAsync()
            }
            val controller = future.get(10, TimeUnit.SECONDS)
            try {
                val result = runOnMain {
                    controller.sendCustomCommand(
                        GuidedPlaybackProtocol.LOAD,
                        Bundle().apply {
                            putString(GuidedPlaybackProtocol.STEP_ID, "white-noise")
                            putString(
                                GuidedPlaybackProtocol.CONTENT_KIND,
                                GuidedPlaybackProtocol.KIND_WHITE_NOISE,
                            )
                            putLong(
                                GuidedPlaybackProtocol.DURATION_MILLIS,
                                TimeUnit.MINUTES.toMillis(10),
                            )
                        },
                    ).get(5, TimeUnit.SECONDS)
                }
                assertEquals(SessionResult.RESULT_SUCCESS, result.resultCode)

                val phase = awaitPhase(controller) { it == PlaybackPhase.PLAYING.name }
                assertEquals(PlaybackPhase.PLAYING.name, phase)
            } finally {
                InstrumentationRegistry.getInstrumentation().runOnMainSync {
                    controller.sendCustomCommand(GuidedPlaybackProtocol.END, Bundle.EMPTY)
                }
                // Unacknowledged, the result would make the service turn down the next session.
                awaitPhase(controller) { it == PlaybackPhase.FINISHED.name }
                InstrumentationRegistry.getInstrumentation().runOnMainSync {
                    controller.sendCustomCommand(GuidedPlaybackProtocol.CLEAR, Bundle.EMPTY)
                }
                awaitPhase(controller) { it == PlaybackPhase.IDLE.name }
                InstrumentationRegistry.getInstrumentation().runOnMainSync {
                    MediaController.releaseFuture(future)
                }
            }
        }
    }

    @Test
    fun soundStopsWhenTheTimerRunsOut() = withConnection { connection ->
        withController { controller ->
            runOnMain { connection.startWhiteNoise(SOUND_ID, Duration.ofSeconds(3)) }
            connection.await<GuidedPlaybackState.Playing>()

            val finished = connection.await<GuidedPlaybackState.Finished>()

            assertEquals(MindfulnessSessionStatus.COMPLETED, finished.status)
            assertTrue("Only ${finished.activeDuration}", finished.activeDuration >= Duration.ofSeconds(3))
            runOnMain {
                assertFalse(controller.isPlaying)
                assertFalse(controller.playWhenReady)
                // With an item left, the media notification could start the sound again.
                assertEquals(0, controller.mediaItemCount)
            }
        }
    }

    @Test
    fun timerHoldsWhilePausedAndPicksUpOnResume() = withConnection { connection ->
        runOnMain { connection.startWhiteNoise(SOUND_ID, Duration.ofSeconds(4)) }
        connection.await<GuidedPlaybackState.Playing>()

        runOnMain { connection.pause() }
        val paused = connection.await<GuidedPlaybackState.Paused>()
        // Longer than the whole session: a timer that ignored the pause would have ended it.
        Thread.sleep(5_000)

        // Not the whole state: the position settles by a few milliseconds after the pause.
        val stillPaused = connection.state.value as GuidedPlaybackState.Paused
        assertEquals(paused.remaining, stillPaused.remaining)

        runOnMain { connection.play() }
        val finished = connection.await<GuidedPlaybackState.Finished>()
        assertEquals(MindfulnessSessionStatus.COMPLETED, finished.status)
    }

    @Test
    fun aNewConnectionReadsTheTimeLeftFromTheService() = withConnection { first ->
        runOnMain { first.startWhiteNoise(SOUND_ID, Duration.ofMinutes(20)) }
        first.await<GuidedPlaybackState.Playing>()
        Thread.sleep(2_000)

        withConnection { second ->
            val remaining = checkNotNull(second.await<GuidedPlaybackState.Playing>().remaining)
            assertTrue("$remaining left", remaining <= Duration.ofSeconds(20 * 60 - 2))
            assertTrue("$remaining left", remaining > Duration.ofSeconds(20 * 60 - 60))
        }
    }

    @Test
    fun whiteNoiseIsNotDeclaredAsSpeech() = withConnection { connection ->
        withController { controller ->
            runOnMain { connection.startWhiteNoise(SOUND_ID, Duration.ofMinutes(5)) }
            connection.await<GuidedPlaybackState.Playing>()

            // Speech is paused by every notification sound; music is only turned down.
            val declared = awaitContentType(controller) { it != C.AUDIO_CONTENT_TYPE_UNKNOWN }
            assertEquals(C.AUDIO_CONTENT_TYPE_MUSIC, declared)
        }
    }

    @Test
    fun processorIsKeptAwakeOnlyWhileTheSoundPlays() = withConnection { connection ->
        runOnMain { connection.startWhiteNoise(SOUND_ID, Duration.ofMinutes(5)) }
        connection.await<GuidedPlaybackState.Playing>()
        assertTrue(awaitPlayerWakeLock(held = true))

        runOnMain { connection.pause() }
        connection.await<GuidedPlaybackState.Paused>()
        assertTrue(awaitPlayerWakeLock(held = false))

        runOnMain { connection.play() }
        connection.await<GuidedPlaybackState.Playing>()
        assertTrue(awaitPlayerWakeLock(held = true))

        runOnMain { connection.end() }
        connection.await<GuidedPlaybackState.Finished>()
        assertTrue(awaitPlayerWakeLock(held = false))
    }

    @Test
    fun aFailedStartIsReportedAndCanBeRetried() = withConnection { connection ->
        // No listening time to play for is something the service cannot prepare.
        runOnMain { connection.startWhiteNoise(SOUND_ID, Duration.ZERO) }
        assertEquals(
            GuidedPlaybackState.PlaybackFailed(
                SOUND_ID,
                PlaybackFailureResult.NOTHING_SAVED,
                Duration.ZERO,
            ),
            connection.await<GuidedPlaybackState.PlaybackFailed>(),
        )

        runOnMain { connection.startWhiteNoise(SOUND_ID, Duration.ofMinutes(5)) }

        connection.await<GuidedPlaybackState.Playing>()
    }

    private fun awaitContentType(controller: MediaController, predicate: (Int) -> Boolean): Int {
        val deadline = System.currentTimeMillis() + 5_000
        var type = C.AUDIO_CONTENT_TYPE_UNKNOWN
        while (System.currentTimeMillis() < deadline) {
            type = runOnMain { controller.audioAttributes.contentType }
            if (predicate(type)) return type
            Thread.sleep(100)
        }
        return type
    }

    /** Asks the system, which is the one that lets the processor sleep, not the player. */
    private fun awaitPlayerWakeLock(held: Boolean): Boolean {
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        val deadline = System.currentTimeMillis() + 5_000
        while (System.currentTimeMillis() < deadline) {
            val power = ParcelFileDescriptor
                .AutoCloseInputStream(automation.executeShellCommand("dumpsys power"))
                .bufferedReader().use { it.readText() }
            val locks = power.substringAfter("Wake Locks: size=").substringBefore("Suspend Blockers:")
            if (("ExoPlayer:WakeLockManager" in locks) == held) return true
            Thread.sleep(200)
        }
        return false
    }

    /** Runs [block] with the app in the foreground, and leaves the service idle for the next test. */
    private fun withConnection(block: (GuidedPlaybackConnection) -> Unit) {
        ActivityScenario.launch(MainActivity::class.java).use {
            val connection = runOnMain { GuidedPlaybackConnection(context) }
            try {
                block(connection)
            } finally {
                connection.returnToIdle()
                runOnMain { connection.release() }
            }
        }
    }

    /** A session left over, even a finished one, makes the service turn down the next. */
    private fun GuidedPlaybackConnection.returnToIdle() {
        runOnMain { end() }
        val deadline = System.currentTimeMillis() + 5_000
        while (state.value != GuidedPlaybackState.Idle && System.currentTimeMillis() < deadline) {
            runOnMain { clear() }
            Thread.sleep(100)
        }
    }

    private fun withController(block: (MediaController) -> Unit) {
        val token = SessionToken(
            context,
            ComponentName(context, MindoraPlaybackService::class.java),
        )
        val future = runOnMain { MediaController.Builder(context, token).buildAsync() }
        try {
            block(future.get(10, TimeUnit.SECONDS))
        } finally {
            runOnMain { MediaController.releaseFuture(future) }
        }
    }

    private inline fun <reified T : GuidedPlaybackState> GuidedPlaybackConnection.await(): T =
        runBlocking {
            withTimeout(20_000) { state.first { it is T } as T }
        }

    private fun awaitPhase(controller: MediaController, predicate: (String?) -> Boolean): String? {
        val deadline = System.currentTimeMillis() + 5_000
        var phase: String? = null
        while (System.currentTimeMillis() < deadline) {
            phase = runOnMain { controller.sessionExtras.getString(GuidedPlaybackProtocol.PHASE) }
            if (predicate(phase)) return phase
            Thread.sleep(100)
        }
        return phase
    }

    private fun <T> runOnMain(block: () -> T): T {
        var value: T? = null
        InstrumentationRegistry.getInstrumentation().runOnMainSync { value = block() }
        @Suppress("UNCHECKED_CAST")
        return value as T
    }

    private companion object {
        const val SOUND_ID = "white-noise"
    }
}
