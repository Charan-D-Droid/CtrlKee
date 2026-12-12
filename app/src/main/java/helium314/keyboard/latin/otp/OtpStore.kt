// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.otp

/** A code, where it came from and when. The notification text itself is never kept. */
data class OtpCode(val code: String, val source: String, val postedAtMs: Long)

/** In-memory only; nothing here is ever persisted or logged. */
object OtpStore {
    const val TTL_MS = 5 * 60 * 1000L
    private val lock = Any()
    private val codes = ArrayList<OtpCode>()
    @Volatile var onChanged: (() -> Unit)? = null

    fun put(code: OtpCode) {
        synchronized(lock) {
            val now = System.currentTimeMillis()
            codes.removeAll { it.code == code.code || now - it.postedAtMs > TTL_MS }
            codes.add(code)
        }
        onChanged?.invoke()
    }

    fun latest(nowMs: Long = System.currentTimeMillis()): OtpCode? = synchronized(lock) {
        codes.filter { nowMs - it.postedAtMs <= TTL_MS }.maxByOrNull { it.postedAtMs }
    }

    fun consume(code: String) {
        // a newer code replaces every older one, so a used code never makes a stale one pop up
        synchronized(lock) {
            val usedAt = codes.filter { it.code == code }.maxOfOrNull { it.postedAtMs } ?: return@synchronized
            codes.removeAll { it.postedAtMs <= usedAt }
        }
        onChanged?.invoke()
    }

    fun clear() {
        synchronized(lock) { codes.clear() }
        onChanged?.invoke()
    }
}
