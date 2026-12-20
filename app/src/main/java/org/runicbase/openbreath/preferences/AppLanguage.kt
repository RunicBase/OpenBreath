package org.runicbase.openbreath.preferences

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.core.content.edit
import org.runicbase.openbreath.R

internal enum class AppLanguage(
    val tag: String,
    @get:StringRes val label: Int
) {
    System("", R.string.system_default),
    // Keep the picker order fixed by native name, grouped by script.
    // Android's resource folder uses the legacy code "in"; locale APIs report "id".
    Indonesian("id", R.string.language_indonesian),
    Czech("cs", R.string.language_czech),
    Danish("da", R.string.language_danish),
    German("de", R.string.language_german),
    English("en", R.string.language_english),
    Spanish("es", R.string.language_spanish),
    French("fr", R.string.language_french),
    Italian("it", R.string.language_italian),
    Dutch("nl", R.string.language_dutch),
    NorwegianBokmal("nb", R.string.language_norwegian_bokmal),
    Polish("pl", R.string.language_polish),
    PortugueseBrazil("pt-BR", R.string.language_portuguese_brazil),
    Finnish("fi", R.string.language_finnish),
    Swedish("sv", R.string.language_swedish),
    Vietnamese("vi", R.string.language_vietnamese),
    Turkish("tr", R.string.language_turkish),
    Russian("ru", R.string.language_russian),
    Ukrainian("uk", R.string.language_ukrainian),
    Hindi("hi", R.string.language_hindi),
    ChineseSimplified("zh-Hans", R.string.language_chinese_simplified),
    Japanese("ja", R.string.language_japanese),
    Korean("ko", R.string.language_korean);

    companion object {
        private const val KEY = "language"

        fun migratePreference(context: Context) {
            if (Build.VERSION.SDK_INT < 33) return

            val saved = context.settingsPreferences().getString(KEY, null) ?: return
            val manager = context.getSystemService(LocaleManager::class.java)

            if (manager.applicationLocales.isEmpty) {
                manager.applicationLocales = LocaleList.forLanguageTags(saved)
            }

            context.settingsPreferences().edit { remove(KEY) }
        }

        fun current(context: Context): AppLanguage {
            val tag = if (Build.VERSION.SDK_INT >= 33) {
                context.getSystemService(LocaleManager::class.java)
                    .applicationLocales[0]?.toLanguageTag()
            } else {
                context.settingsPreferences().getString(KEY, null)
            }

            return entries.firstOrNull {
                it.tag.equals(tag, ignoreCase = true)
            } ?: entries.firstOrNull {
                // e.g. "zh-Hans-CN" from the system's per-app language settings selects "zh-Hans".
                it != System && tag?.startsWith("${it.tag}-", ignoreCase = true) == true
            } ?: entries.firstOrNull {
                it.tag.equals(tag?.substringBefore('-'), ignoreCase = true)
            } ?: System
        }

        fun select(context: Context, language: AppLanguage) {
            if (current(context) == language) return

            if (Build.VERSION.SDK_INT >= 33) {
                context.getSystemService(LocaleManager::class.java)
                    .applicationLocales = LocaleList.forLanguageTags(language.tag)
            } else {
                context.settingsPreferences().edit {
                    if (language == System) {
                        remove(KEY)
                    } else {
                        putString(KEY, language.tag)
                    }
                }
            }
        }
    }
}

@Composable
internal fun ProvideAppLanguage(
    language: AppLanguage,
    content: @Composable () -> Unit
) {
    if (Build.VERSION.SDK_INT >= 33) {
        content()
        return
    }

    val base = LocalContext.current
    val configuration = LocalConfiguration.current

    val localized = remember(base, configuration, language) {
        if (language == AppLanguage.System) {
            base
        } else {
            val override = Configuration().apply {
                setLocales(LocaleList.forLanguageTags(language.tag))
            }

            base.createConfigurationContext(override)
        }
    }

    // The sheet uses a separate dialog context and needs the same localized resources.
    CompositionLocalProvider(
        LocalContext provides localized,
        LocalConfiguration provides Configuration(
            localized.resources.configuration
        ),
        LocalResources providesComputed {
            // Android can update the existing Resources instance in place.
            LocalConfiguration.currentValue
            localized.resources
        },
        content = content
    )
}
