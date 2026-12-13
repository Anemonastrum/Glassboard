// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.common

import android.content.Context
import android.content.res.Configuration
import android.content.res.TypedArray
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.ImageView
import androidx.core.graphics.ColorUtils
import helium314.keyboard.keyboard.KeyboardTheme
import helium314.keyboard.latin.common.ColorType.*
import helium314.keyboard.latin.settings.Defaults
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.prefs

/** Normal glass material, with an opaque deck until supported window blur is active. */
class GlassColors(context: Context, val isNight: Boolean) : Colors {
    override val themeStyle = KeyboardTheme.STYLE_GLASS
    override val hasKeyBorders = context.prefs().getBoolean(Settings.PREF_THEME_KEY_BORDERS, Defaults.PREF_THEME_KEY_BORDERS)
    private val density = context.resources.displayMetrics.density
    private val image = Settings.readUserBackgroundImage(context, isNight)
    val hasCustomBackground = image != null
    private val deck = if (isNight) 0xff1f1f1f.toInt() else 0xffd1d3d9.toInt()
    private val key = if (isNight) 0xff434343.toInt() else Color.WHITE
    private val functional = if (isNight) 0xff343436.toInt() else 0xffadb3be.toInt()
    private val text = if (isNight) Color.WHITE else 0xff111111.toInt()
    private val accent = if (isNight) 0xff0a84ff.toInt() else 0xff007aff.toInt()
    private val secondary = if (isNight) 0xffdddddd.toInt() else 0xff333333.toInt()
    private val fallback = DefaultColors(themeStyle, hasKeyBorders, accent, deck, key, functional,
        key, text, secondary, text, secondary, keyboardBackground = image)

    override fun haveColorsChanged(context: Context): Boolean =
        isNight != (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES)

    override fun get(color: ColorType): Int = when (color) {
        MAIN_BACKGROUND, NAVIGATION_BAR -> deck
        STRIP_BACKGROUND -> Color.TRANSPARENT
        KEY_BACKGROUND, SPACE_BAR_BACKGROUND, KEY_PREVIEW_BACKGROUND, POPUP_KEYS_BACKGROUND -> key
        FUNCTIONAL_KEY_BACKGROUND -> functional
        KEY_PREVIEW_TEXT, POPUP_KEY_TEXT, SUGGESTED_WORD, SUGGESTION_AUTO_CORRECT,
        SUGGESTION_TYPED_WORD, SUGGESTION_VALID_WORD -> text
        ACTION_KEY_ICON -> Color.BLACK // Both blue fills need dark labels for 4.5:1 contrast.
        else -> fallback.get(color)
    }

    override fun selectAndColorDrawable(attr: TypedArray, color: ColorType): Drawable =
        GlassKeyDrawable(density, get(color), isNight, hasKeyBorders || color == ACTION_KEY_BACKGROUND)

    override fun setColor(drawable: Drawable, color: ColorType) {
        if (color == ACTION_KEY_ICON) drawable.setTint(get(color)) else fallback.setColor(drawable, color)
    }

    override fun setColor(view: ImageView, color: ColorType) {
        if (color == ACTION_KEY_ICON) view.setColorFilter(get(color)) else fallback.setColor(view, color)
    }

    override fun setBackground(view: View, color: ColorType) {
        when (color) {
            MAIN_BACKGROUND -> if (hasCustomBackground) fallback.setBackground(view, color)
                else view.setBackgroundColor(deck)
            STRIP_BACKGROUND -> view.setBackgroundColor(Color.TRANSPARENT)
            // Keep preview's intrinsic size, edge states and padding: text fitting depends on them.
            KEY_PREVIEW_BACKGROUND -> {
                if (view.background == null) view.setBackgroundColor(key)
                else view.background.mutate().setTint(key)
            }
            POPUP_KEYS_BACKGROUND, MORE_SUGGESTIONS_BACKGROUND -> view.background = GradientDrawable().apply {
                setColor(key)
                cornerRadius = 10 * density
            }
            else -> fallback.setBackground(view, color)
        }
    }
}

/** Cached geometry and paints; bounds are visual only, never input hit rectangles. */
private class GlassKeyDrawable(
    private val density: Float, private val fill: Int, private val night: Boolean, private val borders: Boolean
) : Drawable() {
    private val face = RectF()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val pressedFill = ColorUtils.blendARGB(fill, if (night) Color.WHITE else Color.BLACK, 0.18f)
    private var pressed = false
    private var opacity = 255
    private var filter: ColorFilter? = null
    private var radius = 0f

    override fun onBoundsChange(bounds: Rect) {
        val x = minOf(3 * density, bounds.width() / 4f)
        val y = minOf(4 * density, bounds.height() / 4f)
        face.set(bounds.left + x, bounds.top + y, bounds.right - x, bounds.bottom - y)
        radius = minOf(6 * density, face.width() / 4, face.height() / 4)
    }
    override fun isStateful() = true
    override fun onStateChange(state: IntArray): Boolean {
        val next = android.R.attr.state_pressed in state || android.R.attr.state_activated in state
        if (next == pressed) return false
        pressed = next
        invalidateSelf()
        return true
    }
    override fun draw(canvas: Canvas) {
        if (face.isEmpty || (!borders && !pressed)) return
        paint.colorFilter = filter
        paint.style = Paint.Style.FILL
        paint.color = if (pressed) pressedFill else fill
        paint.alpha = opacity
        canvas.drawRoundRect(face, radius, radius, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = minOf(density, face.width() / 4, face.height() / 4)
        paint.color = if (night) 0x22ffffff else 0x18000000
        paint.alpha = Color.alpha(paint.color) * opacity / 255
        canvas.drawRoundRect(face, radius, radius, paint)
    }
    override fun setAlpha(alpha: Int) { opacity = alpha; invalidateSelf() }
    override fun setColorFilter(colorFilter: ColorFilter?) { filter = colorFilter; invalidateSelf() }
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
    override fun getIntrinsicWidth() = (40 * density).toInt()
    override fun getIntrinsicHeight() = (48 * density).toInt()
}
