package org.runicbase.openbreath.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.first
import org.runicbase.openbreath.R
import org.runicbase.openbreath.exercise.BreathPhase
import org.runicbase.openbreath.exercise.BreathingExercise
import org.runicbase.openbreath.exercise.CustomRhythm
import org.runicbase.openbreath.exercise.ExerciseDuration
import org.runicbase.openbreath.exercise.ExerciseSession
import org.runicbase.openbreath.preferences.AppAppearance
import org.runicbase.openbreath.preferences.AppLanguage
import org.runicbase.openbreath.preferences.CountdownPreference
import org.runicbase.openbreath.ui.exercise.DurationPickerSheet
import org.runicbase.openbreath.ui.exercise.DurationSelector
import org.runicbase.openbreath.ui.exercise.ExerciseActions
import org.runicbase.openbreath.ui.exercise.ExerciseInstruction
import org.runicbase.openbreath.ui.exercise.ExercisePickerSheet
import org.runicbase.openbreath.ui.exercise.ExerciseSelector
import org.runicbase.openbreath.ui.exercise.ExerciseSummary
import org.runicbase.openbreath.ui.exercise.ExerciseTime
import org.runicbase.openbreath.ui.exercise.PreparationCountdown
import org.runicbase.openbreath.ui.settings.SettingsSheet
import org.runicbase.openbreath.ui.theme.OpenBreathTheme

@Composable
internal fun HomeScreen(
    session: ExerciseSession,
    modifier: Modifier = Modifier,
    shortcutStartPending: Boolean = false,
    onShortcutHandled: () -> Unit = {},
    language: AppLanguage = AppLanguage.System,
    onLanguageChange: (AppLanguage) -> Unit = {},
    appearance: AppAppearance = AppAppearance.System,
    onAppearanceChange: (AppAppearance) -> Unit = {},
    selectedExercise: BreathingExercise = BreathingExercise.Relaxation,
    onExerciseChange: (BreathingExercise) -> Unit = {},
    customRhythm: CustomRhythm = CustomRhythm.Default,
    onCustomRhythmChange: (CustomRhythm) -> Unit = {},
    durationSeconds: Int = ExerciseDuration.DEFAULT_SECONDS,
    onDurationChange: (Int) -> Unit = {}
) {
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showExercises by rememberSaveable { mutableStateOf(false) }
    var showDuration by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val startExercise = { session.start(withCountdown = CountdownPreference.current(context)) }
    if (shortcutStartPending) {
        // Consume once after composition, when the restored session and its haptics are ready.
        LaunchedEffect(session) {
            onShortcutHandled()
            if (!session.active) {
                showSettings = false
                showExercises = false
                showDuration = false
                startExercise()
            }
        }
    }
    BackHandler(enabled = session.active, onBack = session::end)
    BackHandler(enabled = session.finished, onBack = session::dismiss)
    val mode = when {
        session.active -> ExerciseMode.Exercise
        session.finished -> ExerciseMode.Completed
        else -> ExerciseMode.Home
    }
    val transition = updateTransition(mode, label = "Exercise mode")
    val progress = transition.animateFloat(
        transitionSpec = { tween(durationMillis = 280) },
        label = "Exercise transition"
    ) { if (it == ExerciseMode.Exercise) 1f else 0f }
    if (session.waitingForTransition) {
        LaunchedEffect(session) {
            snapshotFlow { progress.value }.first { it == 1f }
            session.onExerciseShown()
        }
    }
    // Synchronize both fades to avoid flashing the home screen.
    val completion = transition.animateFloat(
        transitionSpec = { tween(durationMillis = 280) },
        label = "Completion transition"
    ) { if (it == ExerciseMode.Completed) 1f else 0f }
    val showSession = transition.currentState == ExerciseMode.Exercise ||
        transition.targetState == ExerciseMode.Exercise
    val showCompletion = transition.currentState == ExerciseMode.Completed ||
        transition.targetState == ExerciseMode.Completed
    if (showSettings) {
        SettingsSheet(
            language = language,
            onLanguageChange = onLanguageChange,
            appearance = appearance,
            onAppearanceChange = onAppearanceChange,
            onDismiss = { showSettings = false }
        )
    }
    if (showExercises) {
        ExercisePickerSheet(
            selectedExercise = selectedExercise,
            customRhythm = customRhythm,
            onSelect = onExerciseChange,
            onApplyCustomRhythm = { rhythm ->
                onCustomRhythmChange(rhythm)
                onExerciseChange(BreathingExercise.Custom)
            },
            onDismiss = { showExercises = false }
        )
    }
    if (showDuration) {
        DurationPickerSheet(
            durationSeconds = durationSeconds,
            onConfirm = onDurationChange,
            onDismiss = { showDuration = false }
        )
    }
    val homeVisible = !showSession && !showCompletion && !shortcutStartPending &&
        !showSettings && !showExercises && !showDuration
    val sky = if (homeVisible) remember { StarSky() } else null
    sky?.Background()
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val startButtonCenter = maxHeight * 0.72f
        Column(modifier = Modifier.fillMaxSize()) {
            BreathingControls(
                startButtonCenter = startButtonCenter,
                circleModifier = sky?.holdModifier ?: Modifier,
                session = session,
                showSession = showSession,
                showCompletion = showCompletion,
                progress = progress,
                completion = completion,
                selectedExercise = selectedExercise,
                phases = selectedExercise.phases(customRhythm),
                onOpenExercises = { showExercises = true },
                durationSeconds = durationSeconds,
                onOpenDuration = { showDuration = true },
                onStart = startExercise,
                modifier = Modifier.weight(1f)
            )

            Layout(
                modifier = Modifier.align(Alignment.CenterHorizontally),
                content = {
                    OutlinedButton(
                        onClick = { if (!session.active) showSettings = true },
                        modifier = Modifier.padding(bottom = 40.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_settings),
                            contentDescription = null,
                            modifier = Modifier.size(ButtonDefaults.IconSize)
                        )
                        Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                        Text(stringResource(R.string.settings))
                    }
                    if (showSession) ExerciseActions(session)
                    if (showCompletion) {
                        Button(
                            onClick = session::dismiss,
                            modifier = Modifier.sizeIn(minWidth = 136.dp, minHeight = 48.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.done),
                                fontSize = 15.sp
                            )
                        }
                    }
                }
            ) { measurables, constraints ->
                // Reuse the settings area so switching modes keeps the same circle center.
                val settings = measurables[0].measure(constraints)
                val actions = if (showSession) measurables[1].measure(constraints) else null
                val done = if (showCompletion) measurables.last().measure(constraints) else null
                val width = maxOf(settings.width, actions?.width ?: 0, done?.width ?: 0)
                layout(width, settings.height) {
                    val sessionFraction = progress.value
                    val completionFraction = completion.value
                    val fraction = sessionFraction + completionFraction
                    if (fraction < 0.5f) {
                        settings.placeWithLayer((width - settings.width) / 2, 0) {
                            alpha = 1f - 2f * fraction
                        }
                    } else {
                        if (actions != null && sessionFraction >= 0.5f) {
                            actions.placeWithLayer((width - actions.width) / 2, 0) {
                                alpha = 2f * sessionFraction - 1f
                            }
                        }
                        if (done != null && completionFraction >= 0.5f) {
                            done.placeWithLayer((width - done.width) / 2, 0) {
                                alpha = 2f * completionFraction - 1f
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BreathingControls(
    startButtonCenter: Dp,
    circleModifier: Modifier,
    session: ExerciseSession,
    showSession: Boolean,
    showCompletion: Boolean,
    progress: State<Float>,
    completion: State<Float>,
    selectedExercise: BreathingExercise,
    phases: List<BreathPhase>,
    onOpenExercises: () -> Unit,
    durationSeconds: Int,
    onOpenDuration: () -> Unit,
    onStart: () -> Unit,
    modifier: Modifier = Modifier
) {
    val verticalPadding = 16.dp
    val homeScroll = rememberScrollState()
    val exerciseLayout = showSession || showCompletion
    val showTimer = session.countdownSeconds == 0
    val timerAlpha = animateFloatAsState(
        targetValue = if (showTimer || !exerciseLayout) 1f else 0f,
        animationSpec = tween(160),
        label = "Exercise timer"
    )
    val scroll = if (exerciseLayout) rememberScrollState() else homeScroll
    Layout(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 24.dp, vertical = verticalPadding),
        content = {
            Box(Modifier.size(200.dp).then(circleModifier), contentAlignment = Alignment.Center) {
                val circleContentColor = MaterialTheme.colorScheme.onSurface
                BreathingCircle(session, progress, completion, circleContentColor, Modifier.matchParentSize())
                if (showSession) PreparationCountdown(session, circleContentColor)
            }
            ExerciseSelector(exercise = selectedExercise, phases = phases) {
                if (!session.active) onOpenExercises()
            }
            DurationSelector(durationSeconds) { if (!session.active) onOpenDuration() }
            Button(
                onClick = onStart,
                modifier = Modifier.sizeIn(minWidth = 136.dp, minHeight = 48.dp)
            ) {
                Text(
                    text = stringResource(R.string.start_breathing),
                    fontSize = 15.sp
                )
            }
            // Measure hidden controls to keep the circle in place on completion.
            if (exerciseLayout) {
                ExerciseTime(session)
                ExerciseInstruction(session)
            }
            if (showCompletion) ExerciseSummary(session, selectedExercise)
        }
    ) { measurables, constraints ->
        val childConstraints = constraints.copy(minWidth = 0, minHeight = 0)
        val circle = measurables[0].measure(childConstraints)
        val selector = measurables[1].measure(childConstraints)
        val duration = measurables[2].measure(childConstraints)
        val startButton = measurables[3].measure(childConstraints)
        val timer = if (exerciseLayout) measurables[4].measure(childConstraints) else null
        val instruction = if (exerciseLayout) measurables[5].measure(childConstraints) else null
        val summary = if (showCompletion) measurables[6].measure(childConstraints) else null
        val gap = 16.dp.roundToPx()
        val originalGroupHeight = circle.height + gap + startButton.height
        val originalHeight = maxOf(constraints.minHeight, originalGroupHeight)
        val originalCircleY = Alignment.CenterVertically.align(originalGroupHeight, originalHeight)
        val targetButtonY = startButtonCenter.roundToPx() -
            verticalPadding.roundToPx() - startButton.height / 2
        val originalButtonY = targetButtonY.coerceIn(
            originalCircleY + circle.height + gap,
            originalHeight - startButton.height
        )

        val minButtonY = circle.height + selector.height + 2 * gap
        val buttonY = maxOf(originalButtonY, minButtonY)
        val circleLift = (constraints.minHeight * 0.06f).toInt()
            .coerceIn(24.dp.roundToPx(), 40.dp.roundToPx())
        val circleY = (originalCircleY - circleLift).coerceIn(0, buttonY - minButtonY)
        val centeredSelectorY = (circleY + circle.height + buttonY - selector.height) / 2
        val selectorY = centeredSelectorY - 8.dp.roundToPx()
        val selectorBottom = selectorY + selector.height
        val durationGap = (buttonY - 40.dp.roundToPx() - selectorBottom - 10.dp.roundToPx()).coerceAtLeast(0)
        val durationY = selectorBottom + (durationGap - 4.dp.roundToPx()).coerceAtLeast(0)
        val startY = durationY + duration.height + durationGap
        val homeHeight = maxOf(originalHeight, startY + startButton.height)
        // Reserve the full 125% diameter, independent of the current breath phase.
        val expansion = (circle.height + 7) / 8
        val timerHeight = timer?.height ?: 0
        // Use available top padding before increasing the scroll range.
        val topInset = verticalPadding.roundToPx()
        val extraTop = (timerHeight + expansion - circleY - topInset).coerceAtLeast(0)
        val sessionCircleY = circleY + extraTop
        val timerY = (sessionCircleY - expansion - timerHeight - topInset) / 2
        val instructionY = sessionCircleY + circle.height + expansion + 24.dp.roundToPx()
        val sessionHeight = maxOf(constraints.minHeight, instructionY + (instruction?.height ?: 0))
        val summaryY = sessionCircleY + circle.height + 32.dp.roundToPx()
        val completionHeight =
            if (summary != null) maxOf(constraints.minHeight, summaryY + summary.height) else 0
        val height = when {
            showSession -> maxOf(sessionHeight, completionHeight)
            showCompletion -> completionHeight
            else -> homeHeight
        }

        val width = constraints.maxWidth
        val circleX = Alignment.CenterHorizontally.align(circle.width, width, layoutDirection)
        val selectorX = Alignment.CenterHorizontally.align(selector.width, width, layoutDirection)
        val durationX = Alignment.CenterHorizontally.align(duration.width, width, layoutDirection)
        val buttonX = Alignment.CenterHorizontally.align(startButton.width, width, layoutDirection)
        layout(width, height) {
            val sessionFraction = progress.value
            val completionFraction = completion.value
            val fraction = sessionFraction + completionFraction
            val topOffset = (extraTop * (2f * fraction).coerceAtMost(1f)).toInt()
            circle.place(circleX, circleY + topOffset)
            if (fraction < 0.5f) {
                val opacity = 1f - 2f * fraction
                selector.placeWithLayer(selectorX, selectorY) { alpha = opacity }
                duration.placeWithLayer(durationX, durationY) { alpha = opacity }
                startButton.placeWithLayer(buttonX, startY) { alpha = opacity }
            } else {
                if (timer != null && instruction != null && sessionFraction >= 0.5f) {
                    val opacity = 2f * sessionFraction - 1f
                    // Keep the measured height, but omit the timer from display and accessibility.
                    if (showTimer) {
                        timer.placeWithLayer((width - timer.width) / 2, timerY) {
                            alpha = opacity * timerAlpha.value
                        }
                    }
                    instruction.placeWithLayer((width - instruction.width) / 2, instructionY) {
                        alpha = opacity
                    }
                }
                if (summary != null && completionFraction >= 0.5f) {
                    summary.placeWithLayer((width - summary.width) / 2, summaryY) {
                        alpha = 2f * completionFraction - 1f
                    }
                }
            }
        }
    }
}

private enum class ExerciseMode { Home, Exercise, Completed }

@Composable
private fun BreathingCircle(
    session: ExerciseSession,
    progress: State<Float>,
    completion: State<Float>,
    checkColor: Color,
    modifier: Modifier = Modifier
) {
    val accent = MaterialTheme.colorScheme.primary

    Canvas(modifier = modifier) {
        val scale = 1f + (session.scale - 1f) * progress.value
        val radius = size.minDimension / 2f * scale
        drawCircle(color = accent.copy(alpha = 0.18f), radius = radius)
        drawCircle(color = accent.copy(alpha = 0.28f), radius = radius * 0.75f)
        drawCircle(color = accent.copy(alpha = 0.40f), radius = radius * 0.50f)

        val checkAlpha = (2f * completion.value - 1f).coerceIn(0f, 1f)
        if (checkAlpha > 0f) {
            val unit = size.minDimension
            val check = Path().apply {
                moveTo(center.x - 0.095f * unit, center.y)
                lineTo(center.x - 0.03f * unit, center.y + 0.065f * unit)
                lineTo(center.x + 0.095f * unit, center.y - 0.065f * unit)
            }
            drawPath(
                path = check,
                color = checkColor,
                alpha = checkAlpha,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun HomeScreenPreview() {
    OpenBreathTheme {
        HomeScreen(
            session = remember {
                ExerciseSession(BreathingExercise.Relaxation.phases(CustomRhythm.Default), 120)
            }
        )
    }
}
