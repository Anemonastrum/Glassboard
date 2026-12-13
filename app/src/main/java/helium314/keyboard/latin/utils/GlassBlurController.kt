// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.utils

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.View
import android.view.Window
import android.view.WindowManager
import androidx.annotation.RequiresApi
import java.util.function.Consumer

/** Public window blur only: never blur unused IME decor or another app's entire window. */
class GlassBlurController {
    private var cleanup: Runnable? = null

    fun attach(window: Window, panel: View, isNight: Boolean) {
        detach()
        if (Build.VERSION.SDK_INT < 31) return
        val decor = window.decorView
        val panelLocation = IntArray(2)
        val decorLocation = IntArray(2)
        panel.getLocationInWindow(panelLocation)
        decor.getLocationInWindow(decorLocation)
        // ponytail: Window blur has no public per-view bounds; upgrade when Android exposes backdrop regions.
        if (!fillsWindow(decor.width, decor.height, panelLocation[0] - decorLocation[0],
                panelLocation[1] - decorLocation[1], panel.width, panel.height)) return
        cleanup = Api31.attach(window, panel, isNight)
    }

    fun detach() {
        cleanup?.run()
        cleanup = null
    }

    companion object {
        @JvmStatic
        fun shouldBlur(sdk: Int, enabled: Boolean, glass: Boolean, customBackground: Boolean,
            floating: Boolean, fullscreen: Boolean) =
            sdk >= 31 && enabled && glass && !customBackground && !floating && !fullscreen

        @JvmStatic
        fun isPanelBounded(windowWidth: Int, windowHeight: Int, x: Int, y: Int, width: Int, height: Int) =
            windowWidth > 0 && windowHeight > 0 && width > 0 && height > 0 && x >= 0 && y >= 0 &&
                x.toLong() + width <= windowWidth && y.toLong() + height <= windowHeight

        @JvmStatic
        fun fillsWindow(windowWidth: Int, windowHeight: Int, x: Int, y: Int, width: Int, height: Int) =
            isPanelBounded(windowWidth, windowHeight, x, y, width, height) &&
                x == 0 && y == 0 && width == windowWidth && height == windowHeight
    }

    @RequiresApi(31)
    private object Api31 {
        fun attach(window: Window, panel: View, night: Boolean): Runnable? {
            val manager = panel.context.getSystemService(WindowManager::class.java) ?: return null
            val originalPanel = panel.background
            val originalWindow = window.decorView.background
            val frost = GradientDrawable().apply {
                setColor(if (night) 0xe61f1f1f.toInt() else 0xe6d1d3d9.toInt())
                cornerRadius = 16 * panel.resources.displayMetrics.density
            }
            val radius = (24 * panel.resources.displayMetrics.density).toInt()
            var attached = true
            fun update(enabled: Boolean) {
                if (!attached) return
                if (enabled) {
                    window.setBackgroundDrawable(frost)
                    window.setBackgroundBlurRadius(radius)
                    panel.background = android.graphics.drawable.ColorDrawable(Color.TRANSPARENT)
                } else {
                    window.setBackgroundBlurRadius(0)
                    window.setBackgroundDrawable(originalWindow)
                    panel.background = originalPanel
                }
            }
            val listener = Consumer<Boolean> { enabled -> update(enabled) }
            manager.addCrossWindowBlurEnabledListener(panel.context.mainExecutor, listener)
            update(manager.isCrossWindowBlurEnabled)
            return Runnable {
                attached = false
                manager.removeCrossWindowBlurEnabledListener(listener)
                window.setBackgroundBlurRadius(0)
                window.setBackgroundDrawable(originalWindow)
                panel.background = originalPanel
            }
        }
    }
}
