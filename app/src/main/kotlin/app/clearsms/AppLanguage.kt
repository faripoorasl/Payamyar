package app.clearsms

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import app.clearsms.domain.model.AppLanguageMode
import java.util.Locale

/**
 * The in-app display language (Settings → Appearance → App language).
 *
 * Three choices: follow the system language ([AppLanguageMode.SYSTEM], the
 * default and the pre-fa.5 behaviour), or pin the app to Persian / English
 * regardless of what the phone itself is set to. Persian ships as a full
 * translation (values-fa), English as the default resource set.
 *
 * Persistence is a PLAIN SharedPreferences file, not the settings DataStore:
 * the choice has to be readable in `attachBaseContext`, which runs before
 * Hilt has built anything (DataStore reads are async and cannot complete
 * there). A synchronous `getSharedPreferences` read is the only thing that
 * works at that point.
 *
 * How the choice takes effect:
 * - Android 13+ (API 33): [apply] writes the system per-app locale through
 *   [LocaleManager], so the platform applies and persists it, recreates the
 *   activities itself, mirrors the choice into Settings → Apps → Clear SMS →
 *   Language, and needs `android:localeConfig` in the manifest to offer the
 *   list. "System default" clears the override.
 * - Android 12 and below: [wrap] rewrites the base context of the
 *   Application and both activities so every resource lookup (Compose
 *   strings, notifications, shortcuts) resolves in the pinned language, and
 *   [apply] recreates the front activity. The choice is process-local and
 *   re-applied from the pref on every creation.
 * - Upgrades: [wrap] also runs on 13+ (a choice made on an older Android
 *   keeps working after an OS upgrade), and it is a no-op when the context
 *   already carries the requested locales - the two mechanisms never fight.
 */
object AppLanguage {
    private const val PREFS_FILE = "app_language"
    private const val KEY_TAG = "tag"

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_FILE, Context.MODE_PRIVATE)

    /** The persisted selection; [AppLanguageMode.SYSTEM] when nothing was saved yet. */
    fun mode(context: Context): AppLanguageMode =
        when (prefs(context).getString(KEY_TAG, null)) {
            "fa" -> AppLanguageMode.PERSIAN
            "en" -> AppLanguageMode.ENGLISH
            else -> AppLanguageMode.SYSTEM
        }

    /** The BCP-47 tag [mode] pins, or "" for "follow the system language". */
    fun tag(mode: AppLanguageMode): String =
        when (mode) {
            AppLanguageMode.SYSTEM -> ""
            AppLanguageMode.PERSIAN -> "fa"
            AppLanguageMode.ENGLISH -> "en"
        }

    /**
     * Wraps [context] so its resources resolve in the pinned language. The
     * return value is a no-op when no language is pinned (the common case)
     * or the context already resolves there - so the system-applied per-app
     * locale on Android 13+ is never fought, only re-affirmed.
     */
    fun wrap(context: Context): Context {
        val tag = prefs(context).getString(KEY_TAG, null) ?: return context
        if (tag.isEmpty()) return context
        val config = Configuration(context.resources.configuration)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            val locales = LocaleList.forLanguageTags(tag)
            if (context.resources.configuration.locales == locales) return context
            config.setLocales(locales)
        } else {
            // API 23 has no LocaleList; a single-locale override covers it.
            // The pinned tags are bare language codes ("fa", "en"), so the
            // plain constructor is exact (Locale.forLanguageTags is missing
            // from the Android SDK's Locale stub).
            val locale = Locale(tag)
            if (context.resources.configuration.locale.language == locale.language) return context
            config.setLocale(locale)
        }
        return context.createConfigurationContext(config)
    }

    /**
     * Applies a new selection picked in the settings dialog. Persists it
     * first (so a process death between the write and the recreation keeps
     * the choice), then lets the platform take it from here: on Android 13+
     * [LocaleManager] triggers the recreation itself, below that the front
     * activity is recreated explicitly and the wrapped Application context
     * picks the new pref up on its next creation (notifications, services).
     */
    fun apply(context: Context, mode: AppLanguageMode) {
        val tag = tag(mode)
        prefs(context).edit().putString(KEY_TAG, tag).apply()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeManager = context.getSystemService(LocaleManager::class.java) ?: return
            localeManager.setApplicationLocales(
                if (tag.isEmpty()) {
                    // "System default": clear the per-app override entirely.
                    LocaleList.getEmptyLocaleList()
                } else {
                    LocaleList.forLanguageTags(tag)
                },
            )
        } else {
            (context as? Activity)?.recreate()
        }
    }
}
