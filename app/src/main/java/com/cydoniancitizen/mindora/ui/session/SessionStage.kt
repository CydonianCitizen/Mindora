package com.cydoniancitizen.mindora.ui.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cydoniancitizen.mindora.R

/**
 * The one set of measurements the breathing exercise and the free meditation are both built on.
 *
 * None of them depends on what a state has to say. Every band that could grow with its content
 * would move the disc with it, and the disc has to stand in the same place in every state of a
 * screen: choosing a duration, running, paused. Only a stage too short for all of it changes them,
 * through [fitStage], and it does so for every state alike.
 */
internal object SessionStageMetrics {
    val HorizontalPadding = 24.dp

    /** On top of the system navigation bar, which the stage keeps clear of by itself. */
    val BottomPadding = 16.dp

    /** The gap above the first line of text. Small: the practice belongs high on the screen. */
    val TopGap = 8.dp

    /**
     * The fixed slot the heading band lives in, bottom-aligned inside it and scrolling if the text
     * outgrows it. Fixed because a two-line title and a one-line status have to leave the disc at
     * the same height.
     */
    val HeaderHeight = 128.dp
    val MinHeaderHeight = 96.dp

    /** Breathing room on each side of the disc. */
    val AroundCircle = 20.dp

    /** Between the actions and whatever scrolls above them. */
    val AboveActions = 16.dp

    /** The one vertical gap of the landscape stage, where every line of height is a line of text. */
    val CompactGap = 8.dp

    /** Text stops widening here, so a line stays readable on a wide screen. */
    val ContentWidth = 480.dp

    /** The disc the breathing exercise scales between [MinBreathingCircle] and this. */
    val BreathingCircle = 220.dp
    val MinBreathingCircle = 128.dp

    /** The ring the free meditation breathes, with its countdown inside it. */
    val MeditationRing = 320.dp

    /** How far a short stage may shrink either of the two. */
    const val MIN_CIRCLE_FRACTION = 0.5f

    /**
     * What each screen needs under its circle at the default font size, actions included, in the
     * state that needs the most: the running exercise, and the choice of a duration, whose chips
     * wrap onto three rows on a narrow phone.
     */
    val BreathingRoomBelow = 276.dp
    val MeditationRoomBelow = 268.dp
}

/** The two bands of the portrait stage that give way when it is short. */
internal data class StageFit(val headerHeight: Dp, val circleSize: Dp)

/**
 * Finds the room a short stage lacks in the heading band first, which is mostly empty, then in the
 * circle, the one thing on screen that says as much at a smaller size.
 *
 * It looks at the height of the stage and never at its content, so the circle still stands in the
 * same place in every state of a screen. What is missing after both have given way is scrolled.
 */
internal fun fitStage(stageHeight: Dp, circleSize: Dp, roomBelow: Dp): StageFit =
    with(SessionStageMetrics) {
        val wanted = TopGap + HeaderHeight + AroundCircle * 2 + circleSize + roomBelow + BottomPadding
        val missing = (wanted - stageHeight).coerceAtLeast(0.dp)
        val fromHeader = missing.coerceAtMost(HeaderHeight - MinHeaderHeight)
        val fromCircle = (missing - fromHeader)
            .coerceAtMost(circleSize * (1f - MIN_CIRCLE_FRACTION))
        StageFit(headerHeight = HeaderHeight - fromHeader, circleSize = circleSize - fromCircle)
    }

/**
 * The skeleton every session screen is laid out on: a heading band, the circle and everything else,
 * anchored to the top of the screen rather than centred in it, with the [actions] pinned under it.
 *
 * The actions never scroll, so starting, pausing and ending are on screen whatever its size, the
 * font scale and the navigation bar. All the rest scrolls when it does not fit.
 *
 * @param circleSize the side of the square [circle] fills when there is room for it.
 * @param roomBelow what the screen needs under the circle, see [SessionStageMetrics].
 * @param actions told whether to stand side by side, which they do where height is what is short.
 */
@Composable
internal fun SessionStage(
    circleSize: Dp,
    roomBelow: Dp,
    circle: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    above: @Composable ColumnScope.() -> Unit,
    below: @Composable ColumnScope.() -> Unit,
    actions: @Composable (sideBySide: Boolean) -> Unit,
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
            ),
    ) {
        if (maxWidth >= 600.dp && maxHeight < 560.dp) {
            CompactSessionStage(circleSize, circle, above, below, actions)
        } else {
            val fit = fitStage(maxHeight, circleSize, roomBelow)
            PortraitSessionStage(
                headerHeight = fit.headerHeight,
                circleSize = fit.circleSize
                    .coerceAtMost(maxWidth - SessionStageMetrics.HorizontalPadding * 2),
                circle = circle,
                above = above,
                below = below,
                actions = actions,
            )
        }
    }
}

/** Uses landscape width instead of forcing the portrait stack below the fold. */
@Composable
private fun CompactSessionStage(
    circleSize: Dp,
    circle: @Composable () -> Unit,
    above: @Composable ColumnScope.() -> Unit,
    below: @Composable ColumnScope.() -> Unit,
    actions: @Composable (sideBySide: Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = SessionStageMetrics.HorizontalPadding,
                end = SessionStageMetrics.HorizontalPadding,
                bottom = SessionStageMetrics.CompactGap,
            ),
        horizontalArrangement = Arrangement.spacedBy(SessionStageMetrics.HorizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .sizeIn(maxWidth = circleSize, maxHeight = circleSize)
                    .aspectRatio(1f),
            ) {
                circle()
            }
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .widthIn(max = SessionStageMetrics.ContentWidth),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                above()
                Spacer(modifier = Modifier.height(SessionStageMetrics.CompactGap))
                below()
            }
            Spacer(modifier = Modifier.height(SessionStageMetrics.CompactGap))
            actions(true)
        }
    }
}

@Composable
private fun PortraitSessionStage(
    headerHeight: Dp,
    circleSize: Dp,
    circle: @Composable () -> Unit,
    above: @Composable ColumnScope.() -> Unit,
    below: @Composable ColumnScope.() -> Unit,
    actions: @Composable (sideBySide: Boolean) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = SessionStageMetrics.TopGap, bottom = SessionStageMetrics.BottomPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                // Inside the scroll, so its clip does not cut the ring as it swells.
                .padding(horizontal = SessionStageMetrics.HorizontalPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .height(headerHeight)
                    .widthIn(max = SessionStageMetrics.ContentWidth)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
                content = above,
            )
            Spacer(modifier = Modifier.height(SessionStageMetrics.AroundCircle))
            Box(modifier = Modifier.size(circleSize)) {
                circle()
            }
            Spacer(modifier = Modifier.height(SessionStageMetrics.AroundCircle))
            Column(
                modifier = Modifier
                    .widthIn(max = SessionStageMetrics.ContentWidth)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = below,
            )
        }
        Spacer(modifier = Modifier.height(SessionStageMetrics.AboveActions))
        Box(
            modifier = Modifier
                .padding(horizontal = SessionStageMetrics.HorizontalPadding)
                .widthIn(max = SessionStageMetrics.ContentWidth)
                .fillMaxWidth(),
        ) {
            actions(false)
        }
    }
}

internal object SessionActionTestTags {
    const val PRIMARY = "session_primary_button"
    const val END = "session_end_button"
}

/** The two controls of a session under way: pause or resume, and end. */
@Composable
internal fun RunningSessionActions(
    sideBySide: Boolean,
    primaryLabel: String,
    onPrimary: () -> Unit,
    onEnd: () -> Unit,
) {
    val primary = Modifier.testTag(SessionActionTestTags.PRIMARY)
    val end = Modifier.testTag(SessionActionTestTags.END)
    if (sideBySide) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = onPrimary, modifier = primary.weight(1f)) {
                Text(primaryLabel)
            }
            OutlinedButton(onClick = onEnd, modifier = end.weight(1f)) {
                Text(stringResource(R.string.end))
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = onPrimary, modifier = primary.fillMaxWidth()) {
                Text(primaryLabel)
            }
            OutlinedButton(onClick = onEnd, modifier = end.fillMaxWidth()) {
                Text(stringResource(R.string.end))
            }
        }
    }
}
