package org.runicbase.openbreath.preferences

import android.content.Context
import androidx.core.content.edit

internal object CountdownPreference {
    private const val KEY = "preparation_countdown"

    fun current(context: Context): Boolean = context.settingsPreferences().getBoolean(KEY, true)

    fun save(context: Context, enabled: Boolean) {
        context.settingsPreferences().edit { putBoolean(KEY, enabled) }
    }
}
