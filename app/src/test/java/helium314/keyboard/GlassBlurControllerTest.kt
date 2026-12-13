// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard

import android.graphics.Color
import android.view.View
import android.widget.FrameLayout
import androidx.test.core.app.ApplicationProvider
import helium314.keyboard.latin.utils.GlassBlurController
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class GlassBlurControllerTest {
    @Test fun onlySupportedNormalGlassWindowsAreEligible() {
        assertTrue(GlassBlurController.shouldBlur(31, true, true, false, false, false))
        assertFalse(GlassBlurController.shouldBlur(30, true, true, false, false, false))
        assertFalse(GlassBlurController.shouldBlur(31, false, true, false, false, false))
        assertFalse(GlassBlurController.shouldBlur(31, true, false, false, false, false))
        assertFalse(GlassBlurController.shouldBlur(31, true, true, true, false, false))
        assertFalse(GlassBlurController.shouldBlur(31, true, true, false, true, false))
        assertFalse(GlassBlurController.shouldBlur(31, true, true, false, false, true))
    }

    @Test fun detachedPanelRemainsOpaqueAndDetachIsIdempotent() {
        val panel = View(ApplicationProvider.getApplicationContext())
        panel.setBackgroundColor(Color.GRAY)
        val original = panel.background
        val controller = GlassBlurController()
        controller.detach()
        controller.detach()
        assertTrue(panel.background === original)
    }

    @Test fun fullHeightImeDecorRejectsPanelOnlyBackdrop() {
        assertFalse(GlassBlurController.fillsWindow(400, 800, 0, 500, 400, 300))
        assertTrue(GlassBlurController.fillsWindow(400, 300, 0, 0, 400, 300))
        assertFalse(GlassBlurController.fillsWindow(0, 0, 0, 0, 0, 0))
    }

    @Test fun ineligibleAttachAndDetachPreserveBackground() {
        val activity = org.robolectric.Robolectric.buildActivity(android.app.Activity::class.java).setup().get()
        val panel = View(activity)
        activity.setContentView(panel)
        panel.setBackgroundColor(Color.GRAY)
        val original = panel.background
        val controller = GlassBlurController()
        controller.attach(activity.window, panel, false)
        controller.detach()
        controller.detach()
        assertTrue(panel.background === original)
        activity.finish()
    }

    @Test fun backdropOnlyCoversPanelNotUnusedImeArea() {
        val panel = View(ApplicationProvider.getApplicationContext())
        val parent = FrameLayout(panel.context)
        parent.addView(panel)
        parent.layout(0, 0, 400, 800)
        panel.layout(0, 500, 400, 800)
        assertTrue(GlassBlurController.isPanelBounded(400, 800, 0, 500, 400, 300))
        assertFalse(GlassBlurController.isPanelBounded(400, 800, 0, 0, 0, 0))
        assertFalse(GlassBlurController.isPanelBounded(400, 800, -1, 500, 400, 300))
        assertFalse(GlassBlurController.isPanelBounded(400, 800, 0, 500, 400, 301))
    }
}
