package io.github.alihabibian.taskchin.ui

import android.content.Context
import android.content.res.Configuration
import androidx.annotation.ArrayRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

class AppStrings(private val context: Context) {
    fun get(@StringRes id: Int): String = context.getString(id)

    fun get(@StringRes id: Int, vararg formatArgs: Any): String = context.getString(id, *formatArgs)

    fun getArray(@ArrayRes id: Int): Array<String> = context.resources.getStringArray(id)
}

@Composable
fun rememberAppStrings(languagePreference: String): Pair<String, AppStrings> {
    val context = LocalContext.current
    val systemLanguage = context.resources.configuration.locales[0]?.language
        ?.takeIf { it == "fa" || it == "en" }
        ?: Locale.getDefault().language.takeIf { it == "fa" || it == "en" }
        ?: "en"
    val language = if (languagePreference == "system") systemLanguage else languagePreference
    val localizedContext = remember(context, language) {
        val configuration = Configuration(context.resources.configuration).apply {
            setLocale(Locale.forLanguageTag(language))
        }
        context.createConfigurationContext(configuration)
    }
    val strings = remember(localizedContext) { AppStrings(localizedContext) }
    return language to strings
}
