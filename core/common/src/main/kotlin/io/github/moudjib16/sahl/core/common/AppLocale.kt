package io.github.moudjib16.sahl.core.common

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.LocaleList
import java.util.Locale

/** The language Sahl is drawn in; SYSTEM follows the phone, with English as the fallback. */
enum class AppLanguage(val code: String?) {
    SYSTEM(null),
    ENGLISH("en"),
    FRENCH("fr"),
    ARABIC("ar"),
}

/** The digits numbers are shown in. Amounts and dates are stored the same either way. */
enum class DigitStyle(val numberingSystem: String) {
    LATIN("latn"),
    ARABIC_INDIC("arab"),
}

/** The languages Sahl has resource folders for. */
private val appLanguageCodes = setOf("en", "fr", "ar")

/**
 * The locale to draw in: the language the user chose (or the phone's when it is one Sahl speaks,
 * English otherwise), with the phone's region kept so dates, weeks and numbers keep the phone's
 * conventions, and the chosen numbering system.
 */
fun resolveAppLocale(device: Locale, language: AppLanguage, digits: DigitStyle): Locale {
    val code = language.code ?: device.language.takeIf { it in appLanguageCodes } ?: "en"
    return Locale.Builder()
        .setLocale(device)
        .setLanguage(code)
        .setUnicodeLocaleKeyword("nu", digits.numberingSystem)
        .build()
}

/**
 * Holds the locale the whole process is drawn in, with the chosen language and digits and the
 * Resources built for them. The DataStore read that decides them happens before Hilt exists, in
 * the Application's attachBaseContext. The Application hands these Resources out from
 * getResources(), so strings read through the application context elsewhere (notifications,
 * workers, widgets) follow a language switch without the process restarting.
 */
object AppLocale {
    @Volatile
    private var device: Locale? = null

    @Volatile
    private var language: AppLanguage? = null

    @Volatile
    private var digits: DigitStyle? = null

    @Volatile
    private var locale: Locale? = null

    @Volatile
    private var baseContext: Context? = null

    @Volatile
    private var localizedResources: Resources? = null

    /** The phone's locale, kept even while the app draws in another language. */
    val deviceLocale: Locale
        get() = device ?: Locale.getDefault()

    /** The Resources for the current locale, rebuilt on every [update]. */
    val resources: Resources?
        get() = localizedResources

    /** Applies the stored choice to [base] and remembers the phone's locale for later changes. */
    fun apply(base: Context, language: AppLanguage, digits: DigitStyle) {
        if (device == null) device = base.resources.configuration.locales[0]
        baseContext = base
        update(language, digits)
    }

    /** Re-applies after a setting changes, without touching the remembered phone locale. */
    fun update(language: AppLanguage, digits: DigitStyle) {
        this.language = language
        this.digits = digits
        val resolved = resolveAppLocale(device ?: Locale.getDefault(), language, digits)
        locale = resolved
        Locale.setDefault(resolved)
        rebuildResources(resolved)
    }

    /**
     * The phone's locale changed (or the system reset the default locale, as a dark-mode toggle
     * does): resolve the remembered choice against the new phone locale and put it back as the
     * default, so drawing that happens outside an activity keeps the chosen language and digits.
     */
    fun onDeviceLocaleChanged(newDevice: Locale) {
        device = newDevice
        val chosen = language ?: return
        update(chosen, digits ?: DigitStyle.LATIN)
    }

    private fun rebuildResources(resolved: Locale) {
        val base = baseContext ?: return
        val configuration = Configuration(base.resources.configuration).apply {
            setLocale(resolved)
            setLocales(LocaleList(resolved))
        }
        localizedResources = base.createConfigurationContext(configuration).resources
    }

    /** [base] with the app's locale, for contexts Android creates outside the Application. */
    fun wrap(base: Context): Context {
        val resolved = locale ?: return base
        Locale.setDefault(resolved)
        val configuration = Configuration(base.resources.configuration).apply {
            setLocale(resolved)
            setLocales(LocaleList(resolved))
        }
        return base.createConfigurationContext(configuration)
    }
}
