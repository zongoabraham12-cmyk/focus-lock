package com.focuslock.app.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import com.focuslock.app.data.LockPreferences
import com.focuslock.app.ui.block.BlockOverlayActivity

class AppBlockerAccessibilityService : AccessibilityService() {

    private var lastBlockedPkg: String? = null
    private var lastBlockedTimeMs: Long = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return

        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName || pkg == "com.android.systemui") return

        if (!LockPreferences.isLockActive(this)) return

        val blockedPackages = LockPreferences.getBlockedPackages(this)
        val isAppBlocked = pkg in blockedPackages
        val isSettingsBlocked = LockPreferences.isBlockSettingsEnabled(this) && pkg in ANTI_TAMPER_PACKAGES

        if (!isAppBlocked && !isSettingsBlocked) return

        val now = System.currentTimeMillis()
        if (pkg == lastBlockedPkg && now - lastBlockedTimeMs < 600L) {
            return
        }
        lastBlockedPkg = pkg
        lastBlockedTimeMs = now

        performGlobalAction(GLOBAL_ACTION_HOME)

        val intent = Intent(this, BlockOverlayActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
            putExtra(BlockOverlayActivity.EXTRA_BLOCKED_PACKAGE, pkg)
            putExtra(BlockOverlayActivity.EXTRA_IS_SETTINGS_BLOCK, isSettingsBlocked && !isAppBlocked)
        }
        startActivity(intent)
    }

    override fun onInterrupt() {
        // Required override; nothing to clean up.
    }

    companion object {
        val ANTI_TAMPER_PACKAGES = setOf(
            "com.android.settings",
            "com.android.packageinstaller",
            "com.google.android.packageinstaller",
            "com.samsung.android.packageinstaller",
            "com.miui.securitycenter"
        )
    }
}
