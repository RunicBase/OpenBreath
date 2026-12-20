package org.runicbase.openbreath.exercise

import android.content.Context
import androidx.annotation.StringRes
import androidx.core.content.edit
import org.runicbase.openbreath.R
import org.runicbase.openbreath.preferences.settingsPreferences

internal enum class BreathAction(@get:StringRes val label: Int) {
    Inhale(R.string.breath_phase_inhale),
    Hold(R.string.breath_phase_hold),
    Exhale(R.string.breath_phase_exhale)
}

internal data class BreathPhase(val action: BreathAction, val seconds: Int)

internal enum class BreathingExercise(
    val id: String,
    @get:StringRes val title: Int,
    private val presetPhases: List<BreathPhase>
) {
    Relaxation(
        "relaxation",
        R.string.breathing_exercise_relaxation,
        listOf(BreathPhase(BreathAction.Inhale, 4), BreathPhase(BreathAction.Exhale, 6))
    ),
    EqualBreathing(
        "equal_breathing",
        R.string.breathing_exercise_equal,
        listOf(BreathPhase(BreathAction.Inhale, 5), BreathPhase(BreathAction.Exhale, 5))
    ),
    BoxBreathing(
        "box_breathing",
        R.string.breathing_exercise_box,
        listOf(
            BreathPhase(BreathAction.Inhale, 4),
            BreathPhase(BreathAction.Hold, 4),
            BreathPhase(BreathAction.Exhale, 4),
            BreathPhase(BreathAction.Hold, 4)
        )
    ),
    FourSevenEight(
        "four_seven_eight",
        R.string.breathing_exercise_478,
        listOf(
            BreathPhase(BreathAction.Inhale, 4),
            BreathPhase(BreathAction.Hold, 7),
            BreathPhase(BreathAction.Exhale, 8)
        )
    ),
    PhysiologicalSigh(
        "physiological_sigh",
        R.string.breathing_exercise_sigh,
        listOf(
            BreathPhase(BreathAction.Inhale, 2),
            BreathPhase(BreathAction.Inhale, 1),
            BreathPhase(BreathAction.Exhale, 6)
        )
    ),
    Custom("custom", R.string.breathing_exercise_custom, emptyList());

    fun phases(custom: CustomRhythm): List<BreathPhase> = if (this == Custom) custom.phases else presetPhases

    fun save(context: Context) {
        context.settingsPreferences().edit { putString(KEY, id) }
    }

    companion object {
        private const val KEY = "breathing_exercise"

        fun current(context: Context): BreathingExercise {
            val id = context.settingsPreferences().getString(KEY, null)
            return entries.firstOrNull { it.id == id } ?: Relaxation
        }
    }
}
