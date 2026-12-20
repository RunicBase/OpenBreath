package org.runicbase.openbreath.ui.exercise

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.runicbase.openbreath.R
import org.runicbase.openbreath.exercise.BreathAction
import org.runicbase.openbreath.exercise.BreathPhase
import org.runicbase.openbreath.exercise.CustomRhythm

@Composable
internal fun CustomRhythmMenu(
    rhythm: CustomRhythm,
    onChange: (CustomRhythm) -> Unit,
    onApply: () -> Unit,
    onBack: () -> Unit
) {
    CustomRhythmHeader(stringResource(R.string.breathing_exercise_custom), onBack)
    PhaseStepper(R.string.phase_inhale, rhythm.inhale, CustomRhythm.BREATH_RANGE) {
        onChange(rhythm.copy(inhale = it))
    }
    PhaseStepper(R.string.phase_hold_after_inhale, rhythm.holdAfterInhale, CustomRhythm.HOLD_RANGE) {
        onChange(rhythm.copy(holdAfterInhale = it))
    }
    PhaseStepper(R.string.phase_exhale, rhythm.exhale, CustomRhythm.BREATH_RANGE) {
        onChange(rhythm.copy(exhale = it))
    }
    PhaseStepper(R.string.phase_hold_after_exhale, rhythm.holdAfterExhale, CustomRhythm.HOLD_RANGE) {
        onChange(rhythm.copy(holdAfterExhale = it))
    }
    CycleOverview(rhythm)
    Column(
        modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Button(
            onClick = onApply,
            modifier = Modifier.sizeIn(minWidth = 136.dp, minHeight = 48.dp)
        ) {
            Text(
                text = stringResource(R.string.apply_duration),
                fontSize = 15.sp
            )
        }
        TextButton(
            onClick = { onChange(CustomRhythm.Default) },
            enabled = rhythm != CustomRhythm.Default,
            modifier = Modifier.padding(top = 8.dp)
        ) {
            Text(stringResource(R.string.reset))
        }
    }
}

@Composable
private fun CustomRhythmHeader(title: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier.padding(start = 12.dp, end = 24.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_back),
                contentDescription = stringResource(R.string.back_to_exercises)
            )
        }
        Text(
            text = title,
            modifier = Modifier.padding(start = 4.dp).semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun PhaseStepper(
    @StringRes label: Int,
    seconds: Int,
    range: IntRange,
    onValueChange: (Int) -> Unit
) {
    val name = stringResource(label)
    Row(
        modifier = Modifier.fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(horizontal = 24.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = name,
            modifier = Modifier.weight(1f).padding(end = 16.dp),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        StepButton(
            icon = R.drawable.ic_minus,
            description = stringResource(R.string.decrease_phase, name),
            enabled = seconds > range.first
        ) { onValueChange(seconds - 1) }
        SecondsValue(seconds, Modifier.padding(horizontal = 4.dp))
        StepButton(
            icon = R.drawable.ic_plus,
            description = stringResource(R.string.increase_phase, name),
            enabled = seconds < range.last
        ) { onValueChange(seconds + 1) }
    }
}

@Composable
private fun StepButton(
    @DrawableRes icon: Int,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    OutlinedIconButton(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        border = ButtonDefaults.outlinedButtonBorder(enabled)
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = description,
            modifier = Modifier.size(20.dp)
        )
    }
}

// Reserve the widest value to prevent layout shifts.
@Composable
private fun SecondsValue(seconds: Int, modifier: Modifier = Modifier) {
    val spoken = pluralStringResource(R.plurals.duration_seconds, seconds, seconds)
    val style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum")
    val color = MaterialTheme.colorScheme.onSurface
    Layout(
        modifier = modifier.clearAndSetSemantics {
            contentDescription = spoken
            liveRegion = LiveRegionMode.Polite
        },
        content = {
            Text(stringResource(R.string.seconds_value, CustomRhythm.MAX_SECONDS), style = style)
            Text(stringResource(R.string.seconds_value, seconds), style = style, color = color)
        }
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val widest = measurables[0].measure(loose)
        val current = measurables[1].measure(loose)
        val width = maxOf(widest.width, current.width)
        val height = maxOf(widest.height, current.height)
        layout(width, height) {
            current.place((width - current.width) / 2, (height - current.height) / 2)
        }
    }
}

@Composable
private fun CycleOverview(rhythm: CustomRhythm) {
    val spoken = pluralStringResource(R.plurals.duration_seconds, rhythm.cycleSeconds, rhythm.cycleSeconds)
    Column(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.breath_cycle_duration),
                modifier = Modifier.weight(1f).padding(end = 16.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = stringResource(R.string.seconds_value, rhythm.cycleSeconds),
                modifier = Modifier.semantics { contentDescription = spoken },
                style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        PhaseBar(rhythm.phases, Modifier.padding(top = 12.dp))
    }
}

// The steppers already expose each value to accessibility services.
@Composable
private fun PhaseBar(phases: List<BreathPhase>, modifier: Modifier = Modifier) {
    val accent = MaterialTheme.colorScheme.primary
    Row(
        modifier = modifier.fillMaxWidth().height(8.dp).clearAndSetSemantics {},
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        phases.forEach { phase ->
            Box(
                Modifier.weight(phase.seconds.toFloat())
                    .fillMaxHeight()
                    .background(phaseColor(accent, phase.action), RoundedCornerShape(4.dp))
            )
        }
    }
}

private fun phaseColor(accent: Color, action: BreathAction): Color = when (action) {
    BreathAction.Inhale -> accent.copy(alpha = 0.40f)
    BreathAction.Exhale -> accent.copy(alpha = 0.28f)
    BreathAction.Hold -> accent.copy(alpha = 0.18f)
}
