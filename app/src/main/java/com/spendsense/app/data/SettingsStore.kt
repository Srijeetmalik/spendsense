package com.spendsense.app.data

import android.content.Context

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("spendsense_prefs", Context.MODE_PRIVATE)

    var onboardingDone: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDING, false)
        set(value) = prefs.edit().putBoolean(KEY_ONBOARDING, value).apply()

    var monthlyBudget: Double
        get() = prefs.getFloat(KEY_BUDGET, DEFAULT_BUDGET.toFloat()).toDouble()
        set(value) = prefs.edit().putFloat(KEY_BUDGET, value.toFloat()).apply()

    var autoTrack: Boolean
        get() = prefs.getBoolean(KEY_AUTO_TRACK, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_TRACK, value).apply()

    var lastScanAt: Long
        get() = prefs.getLong(KEY_LAST_SCAN, 0L)
        set(value) = prefs.edit().putLong(KEY_LAST_SCAN, value).apply()

    /** Explicit dark-mode override; `null` means follow the system theme. */
    var darkThemeOverride: Boolean?
        get() = if (prefs.contains(KEY_DARK_THEME)) prefs.getBoolean(KEY_DARK_THEME, false) else null
        set(value) = prefs.edit().apply {
            if (value == null) remove(KEY_DARK_THEME) else putBoolean(KEY_DARK_THEME, value)
        }.apply()

    companion object {
        const val DEFAULT_BUDGET = 40_000.0
        private const val KEY_ONBOARDING = "onboarding_done"
        private const val KEY_BUDGET = "monthly_budget"
        private const val KEY_AUTO_TRACK = "auto_track"
        private const val KEY_LAST_SCAN = "last_scan_at"
        private const val KEY_DARK_THEME = "dark_theme"
    }
}
