package org.runicbase.openbreath.ui.settings

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.first
import org.runicbase.openbreath.R
import org.runicbase.openbreath.exercise.hasVibrator
import org.runicbase.openbreath.preferences.AppAppearance
import org.runicbase.openbreath.preferences.AppLanguage
import org.runicbase.openbreath.preferences.CountdownPreference
import org.runicbase.openbreath.preferences.FullscreenPreference
import org.runicbase.openbreath.preferences.HapticFeedbackPreference
import org.runicbase.openbreath.preferences.KeepScreenOnPreference

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsSheet(
    language: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    appearance: AppAppearance,
    onAppearanceChange: (AppAppearance) -> Unit,
    onDismiss: () -> Unit
) {
    var page by rememberSaveable { mutableStateOf(SettingsPage.Overview) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    // Changing page height during opening can stretch the sheet past its anchor.
    var shownPage by remember { mutableStateOf(page) }
    LaunchedEffect(page) {
        snapshotFlow { sheetState.currentValue == SheetValue.Expanded }.first { it }
        shownPage = page
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        BackHandler(enabled = page != SettingsPage.Overview) { page = page.parent }
        SettingsTypography {
            // Animate height explicitly to prevent jumps between pages.
            AnimatedContent(
                targetState = shownPage,
                transitionSpec = {
                    (fadeIn(tween(SETTINGS_FADE_IN_MS, delayMillis = SETTINGS_FADE_OUT_MS)) togetherWith
                        fadeOut(tween(SETTINGS_FADE_OUT_MS)))
                        .using(
                            SizeTransform(clip = true) { _, _ ->
                                tween(SETTINGS_TRANSITION_MS, easing = FastOutSlowInEasing)
                            }
                        )
                },
                label = "Settings page"
            ) { target ->
                Column(
                    Modifier.fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 24.dp)
                ) {
                    when (target) {
                        SettingsPage.Overview -> SettingsOverview(
                            language = language,
                            appearance = appearance,
                            onAppearanceChange = onAppearanceChange,
                            onOpenLanguages = { page = SettingsPage.Language },
                            onOpenAbout = { page = SettingsPage.About }
                        )
                        SettingsPage.Language -> LanguageMenu(
                            language = language,
                            onSelect = { option ->
                                if (option != language) onLanguageChange(option)
                                page = SettingsPage.Overview
                            },
                            onBack = { page = SettingsPage.Overview }
                        )
                        SettingsPage.About -> AboutMenu(
                            onBack = { page = SettingsPage.Overview },
                            onOpenLicense = { page = SettingsPage.License },
                            onOpenThirdPartyLicenses = { page = SettingsPage.ThirdPartyLicenses }
                        )
                        SettingsPage.License, SettingsPage.ThirdPartyLicenses -> LicenseMenu(
                            thirdParty = target == SettingsPage.ThirdPartyLicenses,
                            onBack = { page = SettingsPage.About }
                        )
                    }
                }
            }
        }
    }
}

/** Restore Material 3 line spacing locally to preserve text measurements on other screens. */
@Composable
private fun SettingsTypography(content: @Composable () -> Unit) {
    val typography = MaterialTheme.typography
    val settingsTypography = remember(typography) {
        typography.copy(
            bodyLarge = typography.bodyLarge.copy(
                lineHeightStyle = LineHeightStyle(
                    alignment = LineHeightStyle.Alignment.Center,
                    trim = LineHeightStyle.Trim.None
                )
            )
        )
    }
    MaterialTheme(typography = settingsTypography, content = content)
}

private const val SETTINGS_TRANSITION_MS = 280
private const val SETTINGS_FADE_OUT_MS = 80
private const val SETTINGS_FADE_IN_MS = SETTINGS_TRANSITION_MS - SETTINGS_FADE_OUT_MS

private enum class SettingsPage {
    Overview, Language, About, License, ThirdPartyLicenses;

    val parent: SettingsPage
        get() = when (this) {
            License, ThirdPartyLicenses -> About
            else -> Overview
        }
}

@Composable
private fun SettingsOverview(
    language: AppLanguage,
    appearance: AppAppearance,
    onAppearanceChange: (AppAppearance) -> Unit,
    onOpenLanguages: () -> Unit,
    onOpenAbout: () -> Unit
) {
    SettingsHeading(
        text = stringResource(R.string.settings),
        modifier = Modifier.padding(horizontal = 24.dp)
    )
    CategoryHeading(stringResource(R.string.general), Modifier.padding(top = 20.dp))
    AppearanceSetting(appearance, onAppearanceChange)
    SettingsListItem(
        icon = R.drawable.ic_language,
        title = stringResource(R.string.language),
        subtitle = stringResource(language.label),
        onClick = onOpenLanguages
    )

    CategoryDivider()
    CategoryHeading(stringResource(R.string.breathing_exercises))
    KeepScreenOnSetting()
    HapticFeedbackSetting()
    FullscreenSetting()
    CountdownSetting()

    CategoryDivider()
    CategoryHeading(stringResource(R.string.information))
    SettingsListItem(
        icon = R.drawable.ic_info_outline,
        title = stringResource(R.string.about_openbreath),
        onClick = onOpenAbout
    )
}

@Composable
private fun CategoryHeading(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(start = 24.dp, end = 24.dp, bottom = 4.dp)
            .semantics { heading() }
    )
}

@Composable
private fun CategoryDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant
    )
}

@Composable
private fun KeepScreenOnSetting() {
    val context = LocalContext.current
    var checked by remember { mutableStateOf(KeepScreenOnPreference.current(context)) }

    SwitchSetting(
        icon = R.drawable.ic_appearance_system,
        title = stringResource(R.string.keep_screen_on),
        subtitle = stringResource(R.string.during_breathing_exercise),
        checked = checked,
        onCheckedChange = { enabled ->
            checked = enabled
            KeepScreenOnPreference.save(context, enabled)
        }
    )
}

@Composable
private fun HapticFeedbackSetting() {
    val context = LocalContext.current
    var checked by remember { mutableStateOf(HapticFeedbackPreference.current(context)) }
    val available = remember { context.hasVibrator() }

    SwitchSetting(
        icon = R.drawable.ic_haptic,
        title = stringResource(R.string.haptic_feedback),
        subtitle = stringResource(R.string.vibrate_on_phase_change),
        checked = checked && available,
        enabled = available,
        onCheckedChange = { enabled ->
            checked = enabled
            HapticFeedbackPreference.save(context, enabled)
        }
    )
}

@Composable
private fun FullscreenSetting() {
    val context = LocalContext.current
    var checked by remember { mutableStateOf(FullscreenPreference.current(context)) }

    SwitchSetting(
        icon = R.drawable.ic_fullscreen,
        title = stringResource(R.string.fullscreen_mode),
        subtitle = stringResource(R.string.hide_bars_during_exercise),
        checked = checked,
        onCheckedChange = { enabled ->
            checked = enabled
            FullscreenPreference.save(context, enabled)
        }
    )
}

@Composable
private fun CountdownSetting() {
    val context = LocalContext.current
    var checked by remember { mutableStateOf(CountdownPreference.current(context)) }

    SwitchSetting(
        icon = R.drawable.ic_countdown,
        title = stringResource(R.string.preparation_countdown),
        subtitle = stringResource(R.string.preparation_countdown_description),
        checked = checked,
        onCheckedChange = { enabled ->
            checked = enabled
            CountdownPreference.save(context, enabled)
        }
    )
}

@Composable
private fun SwitchSetting(
    @DrawableRes icon: Int,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    SettingsListItem(
        icon = icon,
        title = title,
        subtitle = subtitle,
        enabled = enabled,
        modifier = Modifier.toggleable(
            value = checked,
            enabled = enabled,
            role = Role.Switch,
            onValueChange = onCheckedChange
        )
    ) {
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

@Composable
internal fun SettingsListItem(
    @DrawableRes icon: Int,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null
) {
    val interaction = if (onClick != null) {
        modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick)
    } else {
        modifier
    }
    val defaultColors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    // ListItem has no enabled state in Material 3 1.4, so apply its own disabled colors directly.
    val colors = if (enabled) defaultColors else defaultColors.copy(
        headlineColor = defaultColors.disabledHeadlineColor,
        leadingIconColor = defaultColors.disabledLeadingIconColor
    )
    ListItem(
        modifier = interaction.padding(horizontal = 8.dp),
        colors = colors,
        leadingContent = {
            Icon(painterResource(icon), contentDescription = null)
        },
        headlineContent = {
            Text(title, style = MaterialTheme.typography.bodyLarge)
        },
        supportingContent = if (subtitle != null) {
            {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant else defaultColors.disabledHeadlineColor
                )
            }
        } else {
            null
        },
        trailingContent = if (onClick != null) {
            { Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null) }
        } else {
            trailingContent
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppearanceSetting(appearance: AppAppearance, onSelect: (AppAppearance) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 8.dp)) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier.fillMaxWidth()
        ) {
            val segmentColors = SegmentedButtonDefaults.colors(
                activeContainerColor = colors.secondaryContainer,
                activeContentColor = colors.onSecondaryContainer,
                activeBorderColor = colors.outlineVariant,
                inactiveBorderColor = colors.outlineVariant,
                inactiveContentColor = colors.onSurfaceVariant
            )
            AppAppearance.entries.forEachIndexed { index, option ->
                SegmentedButton(
                    selected = appearance == option,
                    onClick = { onSelect(option) },
                    shape = SegmentedButtonDefaults.itemShape(index, AppAppearance.entries.size),
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = segmentColors,
                    icon = {},
                    label = {
                        Icon(
                            painter = painterResource(option.icon),
                            contentDescription = stringResource(option.label)
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun SettingsHeading(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier.semantics { heading() },
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.SemiBold
    )
}

@Composable
internal fun SubpageHeader(
    title: String,
    onBack: () -> Unit,
    backLabel: String = stringResource(R.string.back_to_settings)
) {
    Row(
        modifier = Modifier.padding(start = 12.dp, end = 24.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_back),
                contentDescription = backLabel
            )
        }
        // Align the heading with the list item text.
        SettingsHeading(title, Modifier.padding(start = 4.dp))
    }
}

@Composable
private fun LanguageMenu(
    language: AppLanguage,
    onSelect: (AppLanguage) -> Unit,
    onBack: () -> Unit
) {
    SubpageHeader(stringResource(R.string.language), onBack)
    Column(Modifier.selectableGroup()) {
        AppLanguage.entries.forEach { option ->
            val selected = language == option
            Row(
                modifier = Modifier.fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .selectable(
                        selected = selected,
                        role = Role.RadioButton,
                        onClick = { onSelect(option) }
                    )
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = selected, onClick = null)
                Text(
                    text = stringResource(option.label),
                    modifier = Modifier.padding(start = 16.dp),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
