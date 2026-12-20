package org.runicbase.openbreath.ui.exercise

import androidx.annotation.PluralsRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.runicbase.openbreath.R
import org.runicbase.openbreath.exercise.ExerciseDuration
import kotlin.math.roundToInt

@Composable
internal fun DurationSelector(durationSeconds: Int, onClick: () -> Unit) {
    val minutes = durationSeconds / 60
    val seconds = durationSeconds % 60
    val minuteText = pluralStringResource(R.plurals.duration_minutes, minutes, minutes)
    val secondText = pluralStringResource(R.plurals.duration_seconds, seconds, seconds)
    val duration = when {
        minutes == 0 -> secondText
        seconds == 0 -> minuteText
        else -> "$minuteText $secondText"
    }
    Row(
        modifier = Modifier.heightIn(min = 48.dp)
            .clickable(
                role = Role.Button,
                onClickLabel = stringResource(R.string.choose_duration),
                onClick = onClick
            )
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = duration,
            modifier = Modifier.weight(1f, fill = false),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Icon(
            painterResource(R.drawable.ic_chevron_down),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DurationPickerSheet(
    durationSeconds: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val minutes = rememberPagerState(initialPage = durationSeconds / 60) {
        ExerciseDuration.MAX_MINUTES + 1
    }
    val step = ExerciseDuration.STEP_SECONDS
    val firstSecond = if (minutes.currentPage == 0) ExerciseDuration.MIN_SECONDS else 0
    val lastSecond = if (minutes.currentPage == ExerciseDuration.MAX_MINUTES) 0 else 60 - step
    var draftSeconds by rememberSaveable { mutableIntStateOf(durationSeconds % 60) }
    // Keep the selected seconds when the available range changes at 0 or 60 minutes.
    val seconds = key(firstSecond, lastSecond) {
        val initial = draftSeconds.coerceIn(firstSecond, lastSecond)
        rememberPagerState(initialPage = (initial - firstSecond) / step) {
            (lastSecond - firstSecond) / step + 1
        }
    }
    val selectedSeconds = firstSecond + seconds.currentPage * step
    LaunchedEffect(selectedSeconds) { draftSeconds = selectedSeconds }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            Modifier.fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = stringResource(R.string.exercise_duration),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                DurationWheel(
                    state = minutes,
                    label = stringResource(R.string.minutes_label),
                    unit = R.plurals.duration_minutes,
                    modifier = Modifier.weight(1f)
                )
                DurationWheel(
                    state = seconds,
                    label = stringResource(R.string.seconds_label),
                    unit = R.plurals.duration_seconds,
                    modifier = Modifier.weight(1f),
                    first = firstSecond,
                    step = step
                )
            }
            Button(
                modifier = Modifier.align(Alignment.End),
                enabled = !minutes.isScrollInProgress && !seconds.isScrollInProgress,
                onClick = {
                    onConfirm(minutes.currentPage * 60 + selectedSeconds)
                    scope.launch {
                        sheetState.hide()
                        if (!sheetState.isVisible) onDismiss()
                    }
                }
            ) {
                Text(stringResource(R.string.apply_duration))
            }
        }
    }
}

@Composable
private fun DurationWheel(
    state: PagerState,
    label: String,
    @PluralsRes unit: Int,
    modifier: Modifier,
    first: Int = 0,
    step: Int = 1
) {
    val scope = rememberCoroutineScope()
    val style = MaterialTheme.typography.bodyLarge
    val rowHeight = with(LocalDensity.current) { maxOf(48.dp, style.lineHeight.toDp() + 8.dp) }
    val locale = LocalConfiguration.current.locales[0]
    val value = first + state.currentPage * step
    val spokenValue = pluralStringResource(unit, value, value)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.clearAndSetSemantics { }
        )
        VerticalPager(
            state = state,
            contentPadding = PaddingValues(vertical = rowHeight),
            modifier = Modifier.fillMaxWidth().height(rowHeight * 3)
                .clearAndSetSemantics {
                    contentDescription = label
                    stateDescription = spokenValue
                    if (state.pageCount > 1) {
                        val last = first + (state.pageCount - 1) * step
                        progressBarRangeInfo = ProgressBarRangeInfo(
                            value.toFloat(), first.toFloat()..last.toFloat(), state.pageCount - 2
                        )
                        setProgress { target ->
                            val page = ((target - first) / step).roundToInt()
                                .coerceIn(0, state.pageCount - 1)
                            if (page == state.currentPage) false else {
                                scope.launch { state.scrollToPage(page) }
                                true
                            }
                        }
                    }
                }
        ) { index ->
            val selected = index == state.currentPage
            val colors = MaterialTheme.colorScheme
            Box(
                modifier = Modifier.fillMaxSize()
                    .background(
                        if (selected) colors.secondaryContainer else Color.Transparent,
                        MaterialTheme.shapes.medium
                    )
                    .clickable(enabled = !selected) {
                        scope.launch { state.animateScrollToPage(index) }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = String.format(locale, if (step == 1) "%d" else "%02d", first + index * step),
                    style = style,
                    fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                    color = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant
                )
            }
        }
    }
}
