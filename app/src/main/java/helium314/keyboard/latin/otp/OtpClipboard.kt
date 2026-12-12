// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.otp

import android.content.Context
import helium314.keyboard.latin.database.ClipboardDao
import helium314.keyboard.latin.settings.Defaults
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.prefs

/**
 * Adds a detected code to CtrlKee's clipboard history as a PINNED entry, so the retention timer and "clear" never remove it.
 * Only the code is stored, never the message text. Off with the "Keep OTP codes in clipboard history" setting.
 */
object OtpClipboard {
    fun save(context: Context, code: String) {
        if (!context.prefs().getBoolean(Settings.PREF_OTP_TO_CLIPBOARD, Defaults.PREF_OTP_TO_CLIPBOARD)) return
        ClipboardDao.getInstance(context)?.addClip(System.currentTimeMillis(), true, code)
    }
}
