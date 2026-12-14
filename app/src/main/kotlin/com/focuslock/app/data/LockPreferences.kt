package com.focuslock.app.data

import android.content.Context
import android.content.SharedPreferences

object LockPreferences {
    private const val PREFS_NAME = "focus_lock_prefs"
    private const val KEY_BLOCKED_PACKAGES = "blocked_packages"
    private const val KEY_LOCK_START_MILLIS = "lock_start_millis"
    private const val KEY_LOCK_END_MILLIS = "lock_end_millis"
    private const val KEY_BLOCK_SETTINGS = "block_settings_during_lock"
    private const val KEY_EMERGENCY_COUNT = "emergency_unlock_count"

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getBlockedPackages(context: Context): Set<String> =
        prefs(context).getStringSet(KEY_BLOCKED_PACKAGES, emptySet())?.toSet() ?: emptySet()

    fun setBlockedPackages(context: Context, packages: Set<String>) {
        if (isLockActive(context)) return
        prefs(context).edit().putStringSet(KEY_BLOCKED_PACKAGES, packages.toSet()).apply()
    }

    fun isBlockSettingsEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_BLOCK_SETTINGS, true)

    fun setBlockSettingsEnabled(context: Context, enabled: Boolean) {
        if (isLockActive(context)) return
        prefs(context).edit().putBoolean(KEY_BLOCK_SETTINGS, enabled).apply()
    }

    fun startLock(context: Context, durationMillis: Long) {
        val now = System.currentTimeMillis()
        prefs(context).edit()
            .putLong(KEY_LOCK_START_MILLIS, now)
            .putLong(KEY_LOCK_END_MILLIS, now + durationMillis)
            .apply()
    }

    fun getLockStartMillis(context: Context): Long =
        prefs(context).getLong(KEY_LOCK_START_MILLIS, 0L)

    fun getLockEndMillis(context: Context): Long =
        prefs(context).getLong(KEY_LOCK_END_MILLIS, 0L)

    fun remainingMillis(context: Context): Long {
        val end = getLockEndMillis(context)
        if (end <= 0L) return 0L
        val remaining = end - System.currentTimeMillis()
        if (remaining <= 0L) {
            clearExpiredLock(context)
            return 0L
        }
        return remaining
    }

    fun isLockActive(context: Context): Boolean = remainingMillis(context) > 0L

    fun emergencyUnlock(context: Context) {
        val currentCount = getEmergencyUnlockCount(context)
        prefs(context).edit()
            .putLong(KEY_LOCK_START_MILLIS, 0L)
            .putLong(KEY_LOCK_END_MILLIS, 0L)
            .putInt(KEY_EMERGENCY_COUNT, currentCount + 1)
            .apply()
    }

    fun getEmergencyUnlockCount(context: Context): Int =
        prefs(context).getInt(KEY_EMERGENCY_COUNT, 0)

    private fun clearExpiredLock(context: Context) {
        prefs(context).edit()
            .putLong(KEY_LOCK_START_MILLIS, 0L)
            .putLong(KEY_LOCK_END_MILLIS, 0L)
            .apply()
    }
}
