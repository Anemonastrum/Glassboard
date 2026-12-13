// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.view.View
import androidx.core.graphics.ColorUtils
import androidx.test.core.app.ApplicationProvider
import helium314.keyboard.keyboard.KeyboardTheme
import helium314.keyboard.latin.common.ColorType
import helium314.keyboard.latin.common.GlassColors
import helium314.keyboard.latin.settings.Defaults
import helium314.keyboard.latin.utils.prefs
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.assertFalse

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GlassColorsTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test fun freshInstallSelectsGlassWithoutBreakingLegacyStyles() {
        context.prefs().edit().clear().commit()
        assertTrue(KeyboardTheme.getColorsForCurrentTheme(context) is GlassColors)
        assertTrue(Defaults.PREF_THEME_KEY_BORDERS)
        assertTrue(KeyboardTheme.STYLES.contains("Glass"))
        assertEquals(KeyboardTheme.STYLE_ROUNDED, Defaults.PREF_ICON_STYLE(context.prefs()))
        context.prefs().edit().putString("theme_style", KeyboardTheme.STYLE_HOLO).commit()
        assertFalse(KeyboardTheme.getColorsForCurrentTheme(context) is GlassColors)
        context.prefs().edit().clear().commit()
    }

    @Test fun renderedKeysUseNormalIosPaletteWithoutPillGeometry() {
        val attrs = context.obtainStyledAttributes(intArrayOf())
        try {
            for ((night, expected) in listOf(false to Color.WHITE, true to Color.rgb(67, 67, 67))) {
                val colors = GlassColors(context, night)
                val key = colors.selectAndColorDrawable(attrs, ColorType.KEY_BACKGROUND)
                val bitmap = Bitmap.createBitmap(80, 100, Bitmap.Config.ARGB_8888)
                key.setBounds(0, 0, 80, 100)
                key.draw(Canvas(bitmap))
                assertEquals(expected, bitmap.getPixel(40, 50))
                assertEquals(0, Color.alpha(bitmap.getPixel(0, 50)))
                assertEquals(255, Color.alpha(bitmap.getPixel(20, 12)))
                assertTrue(ColorUtils.calculateContrast(colors.get(ColorType.ACTION_KEY_ICON),
                    colors.get(ColorType.ACTION_KEY_BACKGROUND)) >= 4.5)
            }
        } finally { attrs.recycle() }
    }

    @Test fun explicitLegacyPaletteAndBorderChoiceAreRetained() {
        context.prefs().edit().clear().putString("theme_colors", KeyboardTheme.THEME_FOREST).commit()
        assertFalse(KeyboardTheme.getColorsForCurrentTheme(context) is GlassColors)
        context.prefs().edit().clear().putBoolean("theme_key_borders", false).commit()
        assertFalse(KeyboardTheme.getColorsForCurrentTheme(context).hasKeyBorders)
        context.prefs().edit().clear().commit()
    }

    @Test fun suggestionAndPreviewMaterialsKeepTextAndSizingReadable() {
        for (night in listOf(false, true)) {
            val colors = GlassColors(context, night)
            val preview = View(context)
            preview.background = android.graphics.drawable.GradientDrawable().apply { setSize(80, 100) }
            colors.setBackground(preview, ColorType.KEY_PREVIEW_BACKGROUND)
            assertEquals(80, preview.background.intrinsicWidth)
            assertEquals(100, preview.background.intrinsicHeight)
            assertTrue(ColorUtils.calculateContrast(colors.get(ColorType.KEY_PREVIEW_TEXT),
                colors.get(ColorType.KEY_PREVIEW_BACKGROUND)) >= 4.5)
            assertTrue(ColorUtils.calculateContrast(colors.get(ColorType.SUGGESTED_WORD),
                colors.get(ColorType.MAIN_BACKGROUND)) >= 4.5)
        }
    }

    @Test fun defaultGlassTypefaceIsRegularWithoutChangingCustomFontResolver() {
        val themed = android.view.ContextThemeWrapper(context, helium314.keyboard.latin.R.style.KeyboardTheme_LXX_Base_Border)
        val attrs = themed.obtainStyledAttributes(null, helium314.keyboard.latin.R.styleable.Keyboard_Key,
            helium314.keyboard.latin.R.attr.keyboardViewStyle, 0)
        try {
            assertEquals(android.graphics.Typeface.NORMAL, attrs.getInt(
                helium314.keyboard.latin.R.styleable.Keyboard_Key_keyTypeface, -1))
        } finally { attrs.recycle() }
    }

    @Test fun customBackgroundImageStillRenders() {
        val file = helium314.keyboard.latin.settings.Settings.getCustomBackgroundFile(context, false, false)
        val image = Bitmap.createBitmap(20, 20, Bitmap.Config.ARGB_8888)
        image.eraseColor(Color.MAGENTA)
        file.parentFile!!.mkdirs()
        try {
            file.outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
            helium314.keyboard.latin.settings.Settings.clearCachedBackgroundImages()
            context.prefs().edit().clear().commit()
            val panel = View(context)
            panel.layout(0, 0, 40, 40)
            KeyboardTheme.getColorsForCurrentTheme(context).setBackground(panel, ColorType.MAIN_BACKGROUND)
            val bitmap = Bitmap.createBitmap(40, 40, Bitmap.Config.ARGB_8888)
            panel.background.setBounds(0, 0, 40, 40)
            panel.background.draw(Canvas(bitmap))
            assertEquals(Color.MAGENTA, bitmap.getPixel(20, 20))
        } finally {
            file.delete()
            helium314.keyboard.latin.settings.Settings.clearCachedBackgroundImages()
        }
    }

    @Test fun deckFallbackIsOpaqueAndLabelsStayReadable() {
        for (night in listOf(false, true)) {
            val colors = GlassColors(context, night)
            val view = View(context)
            colors.setBackground(view, ColorType.MAIN_BACKGROUND)
            val bitmap = Bitmap.createBitmap(40, 40, Bitmap.Config.ARGB_8888)
            view.background.setBounds(0, 0, 40, 40)
            view.background.draw(Canvas(bitmap))
            assertEquals(255, Color.alpha(bitmap.getPixel(20, 20)))
            assertTrue(ColorUtils.calculateContrast(colors.get(ColorType.KEY_TEXT), colors.get(ColorType.KEY_BACKGROUND)) >= 4.5)
            assertTrue(ColorUtils.calculateContrast(colors.get(ColorType.FUNCTIONAL_KEY_TEXT), colors.get(ColorType.FUNCTIONAL_KEY_BACKGROUND)) >= 4.5)
        }
    }

    @Test fun keyMaterialsRenderPressedAndRestoreAtCompactSizes() {
        val attrs = context.obtainStyledAttributes(intArrayOf())
        try {
            for (night in listOf(false, true)) {
                val colors = GlassColors(context, night)
                for (role in listOf(ColorType.KEY_BACKGROUND, ColorType.FUNCTIONAL_KEY_BACKGROUND,
                    ColorType.SPACE_BAR_BACKGROUND, ColorType.ACTION_KEY_BACKGROUND, ColorType.POPUP_KEYS_BACKGROUND)) {
                    val key = colors.selectAndColorDrawable(attrs, role)
                    val bitmap = Bitmap.createBitmap(80, 100, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bitmap)
                    key.setBounds(0, 0, 80, 100)
                    key.draw(canvas)
                    val normal = bitmap.getPixel(40, 50)
                    assertEquals(255, Color.alpha(normal))
                    assertTrue(key.isStateful)
                    key.state = intArrayOf(android.R.attr.state_pressed)
                    key.draw(canvas)
                    assertTrue(bitmap.getPixel(40, 50) != normal)
                    key.state = intArrayOf()
                    key.draw(canvas)
                    assertEquals(normal, bitmap.getPixel(40, 50))
                    key.setBounds(0, 0, 1, 1)
                    key.draw(canvas)
                    key.setBounds(0, 0, 0, 0)
                    key.draw(canvas)
                }
            }
        } finally { attrs.recycle() }
    }
}
