package org.runicbase.openbreath.exercise

import android.content.Context
import androidx.core.content.edit
import org.runicbase.openbreath.preferences.settingsPreferences

internal object ExerciseDuration {
    const val DEFAULT_SECONDS = 120
    const val MIN_SECONDS = 30
    const val MAX_MINUTES = 60
    const val STEP_SECONDS = 10
    private const val KEY = "exercise_duration_seconds"

    private fun valid(seconds: Int) =
        seconds in MIN_SECONDS..(MAX_MINUTES * 60) && seconds % STEP_SECONDS == 0

    fun current(context: Context): Int {
        val saved = context.settingsPreferences().getInt(KEY, DEFAULT_SECONDS)
        return if (valid(saved)) saved else DEFAULT_SECONDS
    }

    fun save(context: Context, seconds: Int) {
        require(valid(seconds))
        context.settingsPreferences().edit { putInt(KEY, seconds) }
    }
}
