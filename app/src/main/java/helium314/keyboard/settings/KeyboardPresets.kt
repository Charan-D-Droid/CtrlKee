// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings

import android.content.Context
import androidx.core.content.edit
import helium314.keyboard.keyboard.KeyboardSwitcher
import helium314.keyboard.keyboard.KeyboardTheme
import helium314.keyboard.latin.common.Constants.Separators
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.settings.createPrefKeyForBooleanSettings
import helium314.keyboard.latin.utils.LayoutType
import helium314.keyboard.latin.utils.ToolbarKey
import helium314.keyboard.latin.utils.ToolbarKey.*
import helium314.keyboard.latin.utils.prefs

/**
 * A preset is a bundle of existing settings. Applying one overwrites those settings, selecting "default" removes them
 * so they fall back to the app defaults.
 */
object KeyboardPresets {
    const val DEFAULT = "default"
    const val BLACKBERRY = "blackberry"
    val ALL = listOf(DEFAULT, BLACKBERRY)

    private const val BLACKBERRY_FUNCTIONAL_LAYOUT = "functional_keys_blackberry"
    private const val BLACKBERRY_KEY_GAP = 0.2f // thin lines between keys instead of gaps
    private const val BLACKBERRY_FONT_SCALE = 1.15f

    private val keyGapPrefKeys = (0..3).map { createPrefKeyForBooleanSettings(Settings.PREF_KEY_GAP_SCALE_PREFIX, it, 2) }

    /** first the [enabled] keys in the given order, then all remaining keys disabled (same format as the default toolbar prefs) */
    private fun toolbarPref(enabled: List<ToolbarKey>) =
        (enabled.map { it to true } + ToolbarKey.entries.filterNot { it in enabled || it == CLOSE_HISTORY }.map { it to false })
            .joinToString(Separators.ENTRY) { it.first.name + Separators.KV + it.second }

    fun apply(context: Context, preset: String) {
        val prefs = context.prefs()
        prefs.edit {
            if (preset == BLACKBERRY) {
                putString(Settings.PREF_THEME_COLORS, KeyboardTheme.THEME_BLACKBERRY)
                putString(Settings.PREF_THEME_COLORS_NIGHT, KeyboardTheme.THEME_BLACKBERRY)
                putString(Settings.PREF_THEME_STYLE, KeyboardTheme.STYLE_MATERIAL)
                putBoolean(Settings.PREF_THEME_KEY_BORDERS, true)
                putBoolean(Settings.PREF_SHOW_HINTS, false)
                putBoolean(Settings.PREF_STRETCH_SHORT_ROWS, true)
                putBoolean(Settings.PREF_FLICK_PREDICTIONS, true)
                putFloat(Settings.PREF_FONT_SCALE, BLACKBERRY_FONT_SCALE)
                // BlackBerry toolbar: voice, emoji, settings, text editing, clipboard; emoji and clipboard also next to the suggestions
                putString(Settings.PREF_TOOLBAR_KEYS, toolbarPref(listOf(VOICE, EMOJI, SETTINGS, SELECT_WORD, COPY, PASTE, CLIPBOARD, UNDO, REDO, LEFT, RIGHT)))
                putString(Settings.PREF_PINNED_TOOLBAR_KEYS, toolbarPref(listOf(EMOJI, CLIPBOARD)))
                keyGapPrefKeys.forEach { putFloat(it, BLACKBERRY_KEY_GAP) }
            } else {
                listOf(
                    Settings.PREF_THEME_COLORS, Settings.PREF_THEME_COLORS_NIGHT, Settings.PREF_THEME_STYLE,
                    Settings.PREF_THEME_KEY_BORDERS, Settings.PREF_SHOW_HINTS, Settings.PREF_STRETCH_SHORT_ROWS,
                    Settings.PREF_FLICK_PREDICTIONS, Settings.PREF_FONT_SCALE,
                    Settings.PREF_TOOLBAR_KEYS, Settings.PREF_PINNED_TOOLBAR_KEYS,
                ).plus(keyGapPrefKeys).forEach { remove(it) }
            }
        }
        Settings.writeDefaultLayoutName(if (preset == BLACKBERRY) BLACKBERRY_FUNCTIONAL_LAYOUT else null, LayoutType.FUNCTIONAL, prefs)
        KeyboardSwitcher.getInstance().setThemeNeedsReload()
    }
}
