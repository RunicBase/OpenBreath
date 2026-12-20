package org.runicbase.openbreath.preferences

import android.content.Context
import androidx.core.content.edit

internal object FullscreenPreference {
    private const val KEY = "fullscreen"

    fun current(context: Context): Boolean = context.settingsPreferences().getBoolean(KEY, false)

    fun save(context: Context, enabled: Boolean) {
        context.settingsPreferences().edit { putBoolean(KEY, enabled) }
    }
}
