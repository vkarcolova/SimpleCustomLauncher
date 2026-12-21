package com.example.simplelauncher.blocker

import android.accessibilityservice.AccessibilityService
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import com.example.simplelauncher.data.BlockSettings

class BlockerService : AccessibilityService() {

    private var lastForegroundPackage: String? = null
    private lateinit var overlay: BlockOverlay

    private val ignoredPackages = setOf("com.android.systemui")

    override fun onServiceConnected() {
        super.onServiceConnected()
        overlay = BlockOverlay(this)
        Log.d(TAG, "Service connected")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return

        val packageName = event.packageName?.toString() ?: return
        val className = event.className?.toString().orEmpty()

        // Events from our own app include our overlay window, so we must not
        // treat them as "switched to another app". Only the launcher activity
        // means the user is back home.
        if (packageName == this.packageName) {
            if (className.endsWith("MainActivity")) {
                Log.d(TAG, "Back on launcher")
                lastForegroundPackage = packageName
                overlay.hide()
            }
            return
        }

        if (packageName == lastForegroundPackage) return
        lastForegroundPackage = packageName

        if (packageName in ignoredPackages) return

        Log.d(TAG, "Switched to: $packageName")

        val blocked = BlockSettings.getBlockedPackages(this)
        if (packageName in blocked) {
            Log.d(TAG, "BLOCKED: $packageName, showing overlay")
            overlay.show(packageName)
        } else {
            overlay.hide()
        }
    }

    override fun onInterrupt() {
        overlay.hide()
        Log.d(TAG, "Service interrupted")
    }

    override fun onDestroy() {
        overlay.hide()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "BlockerService"
    }
}