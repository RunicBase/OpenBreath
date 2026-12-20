package org.runicbase.openbreath.ui.exercise

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.runicbase.openbreath.R
import org.runicbase.openbreath.exercise.BreathPhase
import org.runicbase.openbreath.exercise.BreathingExercise
import org.runicbase.openbreath.exercise.CustomRhythm

@Composable
internal fun ExerciseSelector(
    exercise: BreathingExercise,
    phases: List<BreathPhase>,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clickable(
                role = Role.Button,
                onClickLabel = stringResource(R.string.choose_breathing_exercise),
                onClick = onClick
            )
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            modifier = Modifier.offset(y = (-2).dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(exercise.title),
                modifier = Modifier.weight(1f, fill = false),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Icon(
                painter = painterResource(R.drawable.ic_chevron_down),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
        ExerciseRhythm(phases, textAlign = TextAlign.Center)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ExercisePickerSheet(
    selectedExercise: BreathingExercise,
    customRhythm: CustomRhythm,
    onSelect: (BreathingExercise) -> Unit,
    onApplyCustomRhythm: (CustomRhythm) -> Unit,
    onDismiss: () -> Unit
) {
    var page by rememberSaveable { mutableStateOf(ExercisePickerPage.Exercises) }
    var draft by rememberSaveable(stateSaver = CustomRhythm.Saver) { mutableStateOf(customRhythm) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    // Changing page height during opening can stretch the sheet past its anchor.
    var shownPage by remember { mutableStateOf(page) }
    LaunchedEffect(page) {
        snapshotFlow { sheetState.currentValue == SheetValue.Expanded }.first { it }
        shownPage = page
    }
    // Only check visibility after hide() completes. An opening sheet also reports false.
    val scope = rememberCoroutineScope()
    val close: () -> Unit = {
        scope.launch {
            sheetState.hide()
            if (!sheetState.isVisible) onDismiss()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        BackHandler(enabled = page != ExercisePickerPage.Exercises) {
            page = ExercisePickerPage.Exercises
        }
        AnimatedContent(
            targetState = shownPage,
            transitionSpec = {
                (fadeIn(tween(PAGE_FADE_IN_MS, delayMillis = PAGE_FADE_OUT_MS)) togetherWith
                    fadeOut(tween(PAGE_FADE_OUT_MS)))
                    .using(
                        SizeTransform(clip = true) { _, _ ->
                            tween(PAGE_TRANSITION_MS, easing = FastOutSlowInEasing)
                        }
                    )
            },
            label = "Exercise picker page"
        ) { target ->
            Column(
                Modifier.fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 24.dp)
            ) {
                when (target) {
                    ExercisePickerPage.Exercises -> ExerciseList(
                        selectedExercise = selectedExercise,
                        onSelect = { exercise ->
                            onSelect(exercise)
                            close()
                        },
                        onOpenCustomRhythm = {
                            draft = customRhythm
                            page = ExercisePickerPage.RhythmConfig
                        }
                    )
                    ExercisePickerPage.RhythmConfig -> CustomRhythmMenu(
                        rhythm = draft,
                        onChange = { draft = it },
                        onApply = {
                            onApplyCustomRhythm(draft)
                            close()
                        },
                        onBack = { page = ExercisePickerPage.Exercises }
                    )
                }
            }
        }
    }
}

private const val PAGE_TRANSITION_MS = 280
private const val PAGE_FADE_OUT_MS = 80
private const val PAGE_FADE_IN_MS = PAGE_TRANSITION_MS - PAGE_FADE_OUT_MS

private enum class ExercisePickerPage { Exercises, RhythmConfig }

@Composable
private fun ExerciseList(
    selectedExercise: BreathingExercise,
    onSelect: (BreathingExercise) -> Unit,
    onOpenCustomRhythm: () -> Unit
) {
    Text(
        text = stringResource(R.string.breathing_exercises),
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 8.dp)
            .semantics { heading() },
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.SemiBold
    )
    Column(Modifier.selectableGroup()) {
        BreathingExercise.entries.forEach { exercise ->
            val selected = selectedExercise == exercise
            val custom = exercise == BreathingExercise.Custom
            Row(
                modifier = Modifier.fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .selectable(
                        selected = selected,
                        role = Role.RadioButton,
                        onClick = { onSelect(exercise) }
                    )
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                RadioButton(selected = selected, onClick = null)
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(exercise.title),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (custom) {
                        Text(
                            text = stringResource(R.string.customize_rhythm),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        ExerciseRhythm(exercise.phases(CustomRhythm.Default))
                    }
                }
                if (custom) {
                    Icon(
                        painter = painterResource(R.drawable.ic_chevron_right),
                        contentDescription = stringResource(R.string.customize_rhythm),
                        modifier = Modifier.clickable(role = Role.Button, onClick = onOpenCustomRhythm),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ExerciseRhythm(phases: List<BreathPhase>, textAlign: TextAlign = TextAlign.Start) {
    val labels = phases.map { phase -> stringResource(phase.action.label, phase.seconds) }
    Text(
        text = labels.joinToString(" · "),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = textAlign
    )
}
