// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import helium314.keyboard.latin.BuildConfig
import helium314.keyboard.latin.R
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class GlassboardIdentityTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test fun installsBesideUpstreamWithoutProviderCollision() {
        assertTrue(BuildConfig.APPLICATION_ID.startsWith("io.github.anemonastrum.glassboard"))
        assertEquals("${BuildConfig.APPLICATION_ID}.clipprovider", context.getString(R.string.clipboard_provider_authority))
        assertEquals("${BuildConfig.APPLICATION_ID}.provider", context.getString(R.string.gesture_data_provider_authority))
    }

    @Test fun keyboardPickerShowsForkName() {
        assertTrue(context.getString(R.string.english_ime_name).contains("Glassboard"))
    }
}
