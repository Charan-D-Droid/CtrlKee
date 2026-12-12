// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.otp

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import helium314.keyboard.latin.settings.Defaults
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.prefs

/** Fallback OTP source (email apps etc.); Android 15+ redacts SMS OTP text here, see [OtpSmsReceiver]. Never logs or stores text. */
class OtpNotificationListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName) return
        val n = sbn.notification
        if (sbn.isOngoing || n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        if (!prefs().getBoolean(Settings.PREF_OTP_SUGGESTIONS, Defaults.PREF_OTP_SUGGESTIONS)) return
        val e = n.extras ?: return
        val text = buildString {
            for (k in listOf(Notification.EXTRA_TITLE, Notification.EXTRA_TEXT, Notification.EXTRA_BIG_TEXT, Notification.EXTRA_SUB_TEXT))
                e.getCharSequence(k)?.let { append(it).append('\n') }
            e.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.forEach { append(it).append('\n') }
        }
        val code = OtpExtractor.extract(text) ?: return
        val label = try {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(sbn.packageName, 0)).toString()
        } catch (_: Exception) { sbn.packageName }
        OtpStore.put(OtpCode(code, label, sbn.postTime))
        OtpClipboard.save(this, code)
    }
}
