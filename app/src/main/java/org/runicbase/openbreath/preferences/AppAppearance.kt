package org.runicbase.openbreath.preferences

import android.app.UiModeManager
import android.content.Context
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.content.edit
import org.runicbase.openbreath.R

internal enum class AppAppearance(
    val key: String,
    @get:StringRes val label: Int,
    @get:DrawableRes val icon: Int
) {
    System("system", R.string.system_default, R.drawable.ic_appearance_system),
    Light("light", R.string.appearance_light, R.drawable.ic_appearance_light),
    Dark("dark", R.string.appearance_dark, R.drawable.ic_appearance_dark);

    fun applyToAndroid(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val mode = when (this) {
                Light -> UiModeManager.MODE_NIGHT_NO
                Dark -> UiModeManager.MODE_NIGHT_YES
                // Clears the package's night-mode override.
                System -> UiModeManager.MODE_NIGHT_AUTO
            }
            context.getSystemService(UiModeManager::class.java).setApplicationNightMode(mode)
        }
    }

    fun save(context: Context) {
        context.settingsPreferences().edit { putString(KEY, key) }
        applyToAndroid(context)
    }

    companion object {
        private const val KEY = "appearance"

        fun current(context: Context): AppAppearance {
            val key = context.settingsPreferences().getString(KEY, null)
            return entries.firstOrNull { it.key == key } ?: System
        }
    }
}
