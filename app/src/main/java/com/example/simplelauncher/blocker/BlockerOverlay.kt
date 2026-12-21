package com.example.simplelauncher.blocker

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class BlockOverlay(private val service: AccessibilityService) {

    private val windowManager =
        service.getSystemService(Context.WINDOW_SERVICE) as WindowManager

    private var overlayView: View? = null

    val isShowing: Boolean
        get() = overlayView != null

    fun show(blockedPackage: String) {
        if (overlayView != null) return

        val layout = LinearLayout(service).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.argb(245, 20, 20, 20))
            setPadding(64, 64, 64, 64)
        }

        val title = TextView(service).apply {
            text = "Táto appka je zablokovaná"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 26f)
            gravity = Gravity.CENTER
        }

        val subtitle = TextView(service).apply {
            text = blockedPackage
            setTextColor(Color.LTGRAY)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            gravity = Gravity.CENTER
            setPadding(0, 16, 0, 64)
        }

        val homeButton = Button(service).apply {
            text = "Späť na domov"
            setOnClickListener {
                service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
                hide()
            }
        }

        layout.addView(title)
        layout.addView(subtitle)
        layout.addView(homeButton)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )

        windowManager.addView(layout, params)
        overlayView = layout
    }

    fun hide() {
        val view = overlayView ?: return
        try {
            windowManager.removeView(view)
        } catch (e: IllegalArgumentException) {
            // View was already removed by the system, nothing to do
        }
        overlayView = null
    }
}