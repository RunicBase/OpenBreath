package org.runicbase.openbreath.preferences

import android.content.Context
import android.content.SharedPreferences

/** Renaming this file requires migrating existing preferences. */
private const val SETTINGS_FILE = "settings"

internal fun Context.settingsPreferences(): SharedPreferences =
    getSharedPreferences(SETTINGS_FILE, Context.MODE_PRIVATE)
