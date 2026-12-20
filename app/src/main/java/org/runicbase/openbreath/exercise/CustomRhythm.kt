package org.runicbase.openbreath.exercise

import android.content.Context
import androidx.compose.runtime.saveable.listSaver
import androidx.core.content.edit
import org.runicbase.openbreath.preferences.settingsPreferences

/** Phase lengths of the custom exercise in seconds. A hold of 0 seconds is skipped. */
internal data class CustomRhythm(
    val inhale: Int,
    val holdAfterInhale: Int,
    val exhale: Int,
    val holdAfterExhale: Int
) {
    val phases: List<BreathPhase> = buildList {
        add(BreathPhase(BreathAction.Inhale, inhale))
        if (holdAfterInhale > 0) add(BreathPhase(BreathAction.Hold, holdAfterInhale))
        add(BreathPhase(BreathAction.Exhale, exhale))
        if (holdAfterExhale > 0) add(BreathPhase(BreathAction.Hold, holdAfterExhale))
    }

    val cycleSeconds: Int
        get() = inhale + holdAfterInhale + exhale + holdAfterExhale

    fun save(context: Context) {
        context.settingsPreferences().edit {
            putInt(KEY_INHALE, inhale)
            putInt(KEY_HOLD_AFTER_INHALE, holdAfterInhale)
            putInt(KEY_EXHALE, exhale)
            putInt(KEY_HOLD_AFTER_EXHALE, holdAfterExhale)
        }
    }

    companion object {
        const val MAX_SECONDS = 20
        val BREATH_RANGE = 1..MAX_SECONDS
        val HOLD_RANGE = 0..MAX_SECONDS
        val Default = CustomRhythm(inhale = 4, holdAfterInhale = 0, exhale = 6, holdAfterExhale = 0)

        private const val KEY_INHALE = "custom_inhale"
        private const val KEY_HOLD_AFTER_INHALE = "custom_hold_after_inhale"
        private const val KEY_EXHALE = "custom_exhale"
        private const val KEY_HOLD_AFTER_EXHALE = "custom_hold_after_exhale"

        fun current(context: Context): CustomRhythm {
            val preferences = context.settingsPreferences()
            fun read(key: String, range: IntRange, default: Int): Int =
                preferences.getInt(key, default).takeIf { it in range } ?: default
            return CustomRhythm(
                inhale = read(KEY_INHALE, BREATH_RANGE, Default.inhale),
                holdAfterInhale = read(KEY_HOLD_AFTER_INHALE, HOLD_RANGE, Default.holdAfterInhale),
                exhale = read(KEY_EXHALE, BREATH_RANGE, Default.exhale),
                holdAfterExhale = read(KEY_HOLD_AFTER_EXHALE, HOLD_RANGE, Default.holdAfterExhale)
            )
        }

        /** Keeps unapplied changes across configuration changes and process death. */
        val Saver = listSaver<CustomRhythm, Int>(
            save = { listOf(it.inhale, it.holdAfterInhale, it.exhale, it.holdAfterExhale) },
            restore = { CustomRhythm(it[0], it[1], it[2], it[3]) }
        )
    }
}
