package org.runicbase.openbreath.preferences

import android.content.Context
import androidx.core.content.edit

internal object KeepScreenOnPreference {
    private const val KEY = "keep_screen_on"

    fun current(context: Context): Boolean = context.settingsPreferences().getBoolean(KEY, true)

    fun save(context: Context, enabled: Boolean) {
        context.settingsPreferences().edit { putBoolean(KEY, enabled) }
    }
}
