// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.otp

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import helium314.keyboard.latin.settings.Defaults
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.prefs

/** Primary OTP source: incoming SMS (needs RECEIVE_SMS). Never logs or stores the body. */
class OtpSmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        if (!context.prefs().getBoolean(Settings.PREF_OTP_SUGGESTIONS, Defaults.PREF_OTP_SUGGESTIONS)) return
        val msgs = Telephony.Sms.Intents.getMessagesFromIntent(intent)?.takeIf { it.isNotEmpty() } ?: return
        val body = msgs.joinToString("") { it.messageBody.orEmpty() }
        val code = OtpExtractor.extract(body) ?: return
        OtpStore.put(OtpCode(code, msgs[0].originatingAddress ?: "SMS", System.currentTimeMillis()))
        OtpClipboard.save(context, code)
    }
}
