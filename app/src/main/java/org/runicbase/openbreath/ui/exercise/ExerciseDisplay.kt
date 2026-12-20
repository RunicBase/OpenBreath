package org.runicbase.openbreath.ui.exercise

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.runicbase.openbreath.R
import org.runicbase.openbreath.exercise.BreathAction
import org.runicbase.openbreath.exercise.BreathingExercise
import org.runicbase.openbreath.exercise.ExerciseSession

@Composable
internal fun ExerciseTime(session: ExerciseSession) {
    val remaining by remember(session) { derivedStateOf { session.remainingSeconds } }
    val time = String.format(LocalConfiguration.current.locales[0], "%02d:%02d", remaining / 60, remaining % 60)
    val description = stringResource(R.string.remaining_time, time)
    Text(
        text = time,
        modifier = Modifier.clearAndSetSemantics { contentDescription = description },
        style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
        fontSize = 24.sp,
        lineHeight = 32.sp,
        color = MaterialTheme.colorScheme.onSurface
    )
}

@Composable
internal fun PreparationCountdown(session: ExerciseSession, color: Color) {
    val number = if (session.waitingForTransition || !session.active) 0 else session.countdownSeconds
    Crossfade(number, animationSpec = tween(160), label = "Preparation number") { value ->
        if (value > 0) {
            Text(
                text = String.format(LocalConfiguration.current.locales[0], "%d", value),
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Medium,
                fontSize = 40.sp,
                lineHeight = 48.sp,
                color = color
            )
        }
    }
}

@Composable
internal fun ExerciseInstruction(session: ExerciseSession) {
    Crossfade(session.countdownSeconds > 0, animationSpec = tween(160), label = "Preparation instruction") { preparing ->
        if (preparing) {
            InstructionLabel(if (session.paused) R.string.exercise_paused else R.string.get_ready)
        } else {
            PhaseInstruction(session)
        }
    }
}

@Composable
private fun InstructionLabel(label: Int) {
    Text(
        text = stringResource(label),
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Medium,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurface
    )
}

@Composable
private fun PhaseInstruction(session: ExerciseSession) {
    val seconds by remember(session) { derivedStateOf { session.phaseSeconds } }
    val instruction = when {
        session.paused -> R.string.exercise_paused
        session.action == BreathAction.Inhale -> R.string.inhale
        session.action == BreathAction.Exhale -> R.string.exhale
        else -> R.string.hold_breath
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Reserve the tallest translated instruction, including when text wraps.
        val labels = listOf(R.string.inhale, R.string.hold_breath, R.string.exhale, R.string.exercise_paused)
        Layout(
            content = {
                labels.forEach { label -> InstructionLabel(label) }
            }
        ) { measurables, constraints ->
            val texts = measurables.map { it.measure(constraints) }
            val width = texts.maxOf { it.width }
            val height = texts.maxOf { it.height }
            val current = texts[labels.indexOf(instruction)]
            layout(width, height) {
                current.place((width - current.width) / 2, (height - current.height) / 2)
            }
        }
        Text(
            text = pluralStringResource(R.plurals.duration_seconds, seconds, seconds),
            style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
internal fun ExerciseSummary(session: ExerciseSession, exercise: BreathingExercise) {
    val minutes = session.finishedSeconds / 60
    val seconds = session.finishedSeconds % 60
    val duration = when {
        minutes == 0 -> stringResource(R.string.duration_seconds_short, seconds)
        seconds == 0 -> stringResource(R.string.duration_minutes_short, minutes)
        else -> stringResource(R.string.duration_minutes_seconds_short, minutes, seconds)
    }
    val minuteText = pluralStringResource(R.plurals.duration_minutes, minutes, minutes)
    val secondText = pluralStringResource(R.plurals.duration_seconds, seconds, seconds)
    val spokenDuration = when {
        minutes == 0 -> secondText
        seconds == 0 -> minuteText
        else -> "$minuteText $secondText"
    }
    val cycles = String.format(LocalConfiguration.current.locales[0], "%d", session.finishedCycles)

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = stringResource(R.string.exercise_completed),
            modifier = Modifier.semantics {
                heading()
                liveRegion = LiveRegionMode.Polite
            },
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            fontSize = 22.sp,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = stringResource(exercise.title),
            modifier = Modifier.padding(top = 8.dp),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.padding(top = 24.dp)
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            SummaryValue(
                value = duration,
                spokenValue = spokenDuration,
                label = stringResource(R.string.completed_duration),
                modifier = Modifier.weight(1f)
            )
            VerticalDivider(
                modifier = Modifier.padding(vertical = 4.dp),
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )
            SummaryValue(
                value = cycles,
                spokenValue = cycles,
                label = stringResource(R.string.completed_breath_cycles),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SummaryValue(value: String, spokenValue: String, label: String, modifier: Modifier) {
    Column(
        modifier = modifier
            .padding(horizontal = 8.dp)
            .semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            modifier = Modifier.semantics { contentDescription = spokenValue },
            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Medium,
            fontSize = 26.sp,
            lineHeight = 34.sp,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
internal fun ExerciseActions(session: ExerciseSession) {
    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        Button(
            onClick = { if (session.paused) session.resume() else session.pause() },
            modifier = Modifier.size(56.dp),
            shape = CircleShape,
            contentPadding = PaddingValues(0.dp)
        ) {
            Icon(
                painterResource(if (session.paused) R.drawable.ic_play else R.drawable.ic_pause),
                contentDescription = stringResource(
                    if (session.paused) R.string.resume_exercise else R.string.pause_exercise
                ),
                modifier = Modifier.size(24.dp)
            )
        }
        OutlinedButton(
            onClick = session::end,
            modifier = Modifier.size(56.dp),
            shape = CircleShape,
            contentPadding = PaddingValues(0.dp)
        ) {
            Icon(
                painterResource(R.drawable.ic_stop),
                contentDescription = stringResource(R.string.end_breathing),
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
