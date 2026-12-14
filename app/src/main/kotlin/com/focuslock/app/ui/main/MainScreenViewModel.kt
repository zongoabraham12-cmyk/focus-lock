package com.focuslock.app.ui.main

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.focuslock.app.data.AppRepository
import com.focuslock.app.data.InstalledApp
import com.focuslock.app.data.LockPreferences
import com.focuslock.app.service.BlockerForegroundService
import com.focuslock.app.service.PermissionHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MainUiState(
    val apps: List<InstalledApp> = emptyList(),
    val isLoadingApps: Boolean = true,
    val searchQuery: String = "",
    val selectedPackages: Set<String> = emptySet(),
    val durationHours: Int = 5,
    val durationMinutes: Int = 0,
    val blockSettingsDuringLock: Boolean = true,
    val isLockActive: Boolean = false,
    val remainingMillis: Long = 0L,
    val totalLockMillis: Long = 0L,
    val accessibilityEnabled: Boolean = false,
    val overlayEnabled: Boolean = false,
    val deviceAdminActive: Boolean = false,
    val usageStatsEnabled: Boolean = false,
    val emergencyUnlockCount: Int = 0
) {
    val totalSelectedDurationMillis: Long
        get() = ((durationHours * 60L) + durationMinutes) * 60_000L

    val hasRequiredPermissions: Boolean
        get() = accessibilityEnabled && overlayEnabled
}

class MainScreenViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        val ctx = getApplication<Application>()
        val savedPackages = LockPreferences.getBlockedPackages(ctx)
        val blockSettings = LockPreferences.isBlockSettingsEnabled(ctx)
        val remaining = LockPreferences.remainingMillis(ctx)
        val start = LockPreferences.getLockStartMillis(ctx)
        val end = LockPreferences.getLockEndMillis(ctx)
        val total = if (end > start) end - start else 0L

        _uiState.update {
            it.copy(
                selectedPackages = savedPackages,
                blockSettingsDuringLock = blockSettings,
                isLockActive = remaining > 0L,
                remainingMillis = remaining,
                totalLockMillis = total,
                emergencyUnlockCount = LockPreferences.getEmergencyUnlockCount(ctx)
            )
        }

        refreshPermissions()
        loadApps()
        startTicker()
    }

    fun refreshPermissions() {
        val ctx = getApplication<Application>()
        val remaining = LockPreferences.remainingMillis(ctx)
        _uiState.update {
            it.copy(
                accessibilityEnabled = PermissionHelper.isAccessibilityEnabled(ctx),
                overlayEnabled = PermissionHelper.canDrawOverlays(ctx),
                deviceAdminActive = PermissionHelper.isDeviceAdminActive(ctx),
                usageStatsEnabled = PermissionHelper.hasUsageStatsPermission(ctx),
                isLockActive = remaining > 0L,
                remainingMillis = remaining,
                emergencyUnlockCount = LockPreferences.getEmergencyUnlockCount(ctx)
            )
        }
    }

    fun loadApps() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingApps = true) }
            val apps = AppRepository.loadLaunchableApps(getApplication())
            _uiState.update { it.copy(apps = apps, isLoadingApps = false) }
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun toggleApp(packageName: String) {
        if (_uiState.value.isLockActive) return
        val ctx = getApplication<Application>()
        val updated = _uiState.value.selectedPackages.toMutableSet().apply {
            if (!add(packageName)) remove(packageName)
        }
        LockPreferences.setBlockedPackages(ctx, updated)
        _uiState.update { it.copy(selectedPackages = updated) }
    }

    fun setDuration(hours: Int, minutes: Int) {
        if (_uiState.value.isLockActive) return
        _uiState.update {
            it.copy(
                durationHours = hours.coerceIn(0, 24),
                durationMinutes = if (hours >= 24) 0 else minutes.coerceIn(0, 59)
            )
        }
    }

    fun setBlockSettings(enabled: Boolean) {
        if (_uiState.value.isLockActive) return
        val ctx = getApplication<Application>()
        LockPreferences.setBlockSettingsEnabled(ctx, enabled)
        _uiState.update { it.copy(blockSettingsDuringLock = enabled) }
    }

    fun startLock() {
        val state = _uiState.value
        if (state.isLockActive) return
        if (state.selectedPackages.isEmpty() || state.totalSelectedDurationMillis <= 0L) return

        val ctx = getApplication<Application>()
        val duration = state.totalSelectedDurationMillis
        LockPreferences.setBlockedPackages(ctx, state.selectedPackages)
        LockPreferences.setBlockSettingsEnabled(ctx, state.blockSettingsDuringLock)
        LockPreferences.startLock(ctx, duration)
        BlockerForegroundService.start(ctx)

        _uiState.update {
            it.copy(
                isLockActive = true,
                remainingMillis = duration,
                totalLockMillis = duration
            )
        }
    }

    fun performEmergencyUnlock() {
        val ctx = getApplication<Application>()
        LockPreferences.emergencyUnlock(ctx)
        BlockerForegroundService.stop(ctx)
        _uiState.update {
            it.copy(
                isLockActive = false,
                remainingMillis = 0L,
                totalLockMillis = 0L,
                emergencyUnlockCount = LockPreferences.getEmergencyUnlockCount(ctx)
            )
        }
    }

    private fun startTicker() {
        viewModelScope.launch {
            while (true) {
                delay(1000L)
                val ctx = getApplication<Application>()
                val remaining = LockPreferences.remainingMillis(ctx)
                val wasActive = _uiState.value.isLockActive
                if (wasActive || remaining > 0L) {
                    _uiState.update {
                        it.copy(
                            isLockActive = remaining > 0L,
                            remainingMillis = remaining
                        )
                    }
                }
            }
        }
    }
}
