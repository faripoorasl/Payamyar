package app.clearsms.sms

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.provider.Telephony

/**
 * Helpers for checking and requesting the default-SMS-app role.
 *
 * On Android Q+ the [RoleManager] API is used; earlier releases fall back to
 * [Telephony.Sms.Intents.ACTION_CHANGE_DEFAULT]. Some OEM builds ship the
 * role framework stripped or silently refuse the dialog; every failure path
 * here degrades to the system default-apps settings page, where eligible SMS
 * apps can still be promoted by hand - the helper NEVER throws and never
 * returns an intent nothing on the device can resolve.
 */
object DefaultSmsAppHelper {
    /** True when Clear SMS is currently the user's default SMS app. */
    fun isDefaultSmsApp(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            return roleManager != null &&
                roleManager.isRoleAvailable(RoleManager.ROLE_SMS) &&
                roleManager.isRoleHeld(RoleManager.ROLE_SMS)
        }
        return context.packageName == Telephony.Sms.getDefaultSmsPackage(context)
    }

    /**
     * Intent that opens the system dialog asking the user to make Clear SMS
     * the default SMS app. Launch with an activity result launcher.
     *
     * When the role framework is unavailable on this build (a few OEM /
     * Android Go builds strip it), the dialog cannot be shown at all - the
     * returned intent then opens the default-apps settings page instead.
     */
    fun createRequestIntent(context: Context): Intent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_SMS)) {
                return roleManager.createRequestRoleIntent(RoleManager.ROLE_SMS)
            }
            return createDefaultAppsSettingsIntent()
        }
        return Intent(Telephony.Sms.Intents.ACTION_CHANGE_DEFAULT)
            .putExtra(Telephony.Sms.Intents.EXTRA_PACKAGE_NAME, context.packageName)
    }

    /**
     * Opens the system "Default apps" page (`Settings → Apps → Default
     * apps`), where eligible SMS apps can be promoted by hand. The manual
     * fallback when the role dialog is refused, hidden behind an OEM
     * permission prompt, or silently dropped by the device; exposed as a
     * secondary action next to the role request in the onboarding step and
     * the inbox banner (see the per-OEM install guide).
     */
    fun createDefaultAppsSettingsIntent(): Intent = Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)
}
