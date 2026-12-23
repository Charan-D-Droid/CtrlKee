// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings

import android.content.Context
import android.content.SharedPreferences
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
import org.json.JSONObject

/**
 * A preset is a bundle of existing settings. Applying BlackBerry first saves the values of the settings it overwrites,
 * choosing "default" puts those saved values back. If no preset was applied, choosing "default" changes nothing.
 */
object KeyboardPresets {
    const val DEFAULT = "default"
    const val BLACKBERRY = "blackberry"
    val ALL = listOf(DEFAULT, BLACKBERRY)

    private const val BACKUP_KEY = "keyboard_preset_backup"
    private const val BLACKBERRY_FUNCTIONAL_LAYOUT = "functional_keys_blackberry"
    private const val BLACKBERRY_KEY_GAP = 0.2f // thin lines between keys instead of gaps
    private const val BLACKBERRY_FONT_SCALE = 1.15f

    private val keyGapPrefKeys = (0..3).map { createPrefKeyForBooleanSettings(Settings.PREF_KEY_GAP_SCALE_PREFIX, it, 2) }
    private val functionalLayoutKey = Settings.PREF_LAYOUT_PREFIX + LayoutType.FUNCTIONAL.name

    /** every setting a preset may change */
    private val coveredKeys = listOf(
        Settings.PREF_THEME_COLORS, Settings.PREF_THEME_COLORS_NIGHT, Settings.PREF_THEME_STYLE,
        Settings.PREF_THEME_KEY_BORDERS, Settings.PREF_SHOW_HINTS, Settings.PREF_STRETCH_SHORT_ROWS,
        Settings.PREF_FLICK_PREDICTIONS, Settings.PREF_FONT_SCALE,
        Settings.PREF_TOOLBAR_KEYS, Settings.PREF_PINNED_TOOLBAR_KEYS, functionalLayoutKey,
    ) + keyGapPrefKeys

    /** first the [enabled] keys in the given order, then all remaining keys disabled (same format as the default toolbar prefs) */
    private fun toolbarPref(enabled: List<ToolbarKey>) =
        (enabled.map { it to true } + ToolbarKey.entries.filterNot { it in enabled || it == CLOSE_HISTORY }.map { it to false })
            .joinToString(Separators.ENTRY) { it.first.name + Separators.KV + it.second }

    private fun backup(prefs: SharedPreferences): String {
        val json = JSONObject()
        coveredKeys.forEach { key ->
            when (val v = prefs.all[key]) {
                is Boolean -> json.put(key, "b$v")
                is Float -> json.put(key, "f$v")
                is String -> json.put(key, "s$v")
            }
        }
        return json.toString()
    }

    /** Undoes the stretched middle row and the wide key gaps that updates up to 1.5.1 forced on. */
    fun fixKeySpacing(prefs: SharedPreferences) = prefs.edit {
        remove(Settings.PREF_STRETCH_SHORT_ROWS)
        if (prefs.contains(BACKUP_KEY)) keyGapPrefKeys.forEach { putFloat(it, BLACKBERRY_KEY_GAP) }
        else keyGapPrefKeys.forEach { remove(it) }
    }

    fun apply(context: Context, preset: String) {
        val prefs = context.prefs()
        if (preset == BLACKBERRY) {
            // don't overwrite the backup when applying twice
            if (!prefs.contains(BACKUP_KEY)) prefs.edit { putString(BACKUP_KEY, backup(prefs)) }
            prefs.edit {
                putString(Settings.PREF_THEME_COLORS, KeyboardTheme.THEME_BLACKBERRY)
                putString(Settings.PREF_THEME_COLORS_NIGHT, KeyboardTheme.THEME_BLACKBERRY)
                putString(Settings.PREF_THEME_STYLE, KeyboardTheme.STYLE_MATERIAL)
                putBoolean(Settings.PREF_THEME_KEY_BORDERS, true)
                putBoolean(Settings.PREF_SHOW_HINTS, false)
                putBoolean(Settings.PREF_STRETCH_SHORT_ROWS, false)
                putBoolean(Settings.PREF_FLICK_PREDICTIONS, true)
                putFloat(Settings.PREF_FONT_SCALE, BLACKBERRY_FONT_SCALE)
                // BlackBerry toolbar: voice, emoji, settings, text editing, clipboard; emoji and clipboard also next to the suggestions
                putString(Settings.PREF_TOOLBAR_KEYS, toolbarPref(listOf(VOICE, EMOJI, SETTINGS, SELECT_WORD, COPY, PASTE, CLIPBOARD, UNDO, REDO, LEFT, RIGHT)))
                putString(Settings.PREF_PINNED_TOOLBAR_KEYS, toolbarPref(listOf(EMOJI, CLIPBOARD)))
                putString(functionalLayoutKey, BLACKBERRY_FUNCTIONAL_LAYOUT)
                keyGapPrefKeys.forEach { putFloat(it, BLACKBERRY_KEY_GAP) }
            }
        } else {
            val saved = prefs.getString(BACKUP_KEY, null) ?: return // no preset was applied, nothing to undo
            val json = JSONObject(saved)
            prefs.edit {
                coveredKeys.forEach { key ->
                    val v = json.optString(key, "")
                    when {
                        v.isEmpty() -> remove(key)
                        v[0] == 'b' -> putBoolean(key, v.substring(1).toBoolean())
                        v[0] == 'f' -> putFloat(key, v.substring(1).toFloat())
                        else -> putString(key, v.substring(1))
                    }
                }
                remove(BACKUP_KEY)
            }
        }
        KeyboardSwitcher.getInstance().setThemeNeedsReload()
    }
}
