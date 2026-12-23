package helium314.keyboard

import androidx.core.content.edit
import helium314.keyboard.latin.BuildConfig
import helium314.keyboard.latin.LatinIME
import helium314.keyboard.latin.checkVersionUpgrade
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.settings.createPrefKeyForBooleanSettings
import helium314.keyboard.latin.utils.prefs
import helium314.keyboard.settings.KeyboardPresets
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

@RunWith(RobolectricTestRunner::class)
@Config(shadows = [
    ShadowInputMethodManager2::class
])
class UpgradeSpacingTest {
    private val latinIME = Robolectric.setupService(LatinIME::class.java)
    private val prefs = latinIME.prefs()
    private val gapKey = createPrefKeyForBooleanSettings(Settings.PREF_KEY_GAP_SCALE_PREFIX, 0, 2)

    private fun updateFrom(version: Int) {
        prefs.edit { putInt(Settings.PREF_VERSION_CODE, version) }
        checkVersionUpgrade(latinIME)
        assertEquals(BuildConfig.VERSION_CODE, prefs.getInt(Settings.PREF_VERSION_CODE, 0))
    }

    @Test fun updateUndoesStretchedRowAndWideGaps() {
        prefs.edit { putBoolean(Settings.PREF_STRETCH_SHORT_ROWS, true).putFloat(gapKey, 1.75f) }
        updateFrom(9)
        assertFalse(prefs.contains(Settings.PREF_STRETCH_SHORT_ROWS))
        assertFalse(prefs.contains(gapKey))
    }

    @Test fun updateKeepsThinGapsOfBlackberryPreset() {
        KeyboardPresets.apply(latinIME, KeyboardPresets.BLACKBERRY)
        prefs.edit { putFloat(gapKey, 1.75f) }
        updateFrom(9)
        assertEquals(0.2f, prefs.getFloat(gapKey, 0f))
    }
}
