package com.daysy.app.ui.theme

import com.daysy.app.domain.SurfaceStyle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SurfaceTokensTest {

    private fun alphaOf(argb: Long): Int = ((argb ushr 24) and 0xFFL).toInt()

    @Test
    fun glassSurfaceIsTranslucentWithBorderInLightAndDark() {
        val light = resolveWidgetSurfaceColors(SurfaceStyle.GLASS, isDark = false)
        val dark = resolveWidgetSurfaceColors(SurfaceStyle.GLASS, isDark = true)

        assertNotNull(light.borderArgb)
        assertTrue(alphaOf(light.background) < 0xFF, "Light GLASS background must be translucent")
        assertTrue(alphaOf(light.background) > 0x00, "Light GLASS background must not be fully transparent")

        assertNotNull(dark.borderArgb)
        assertTrue(alphaOf(dark.background) < 0xFF, "Dark GLASS background must be translucent")
        assertTrue(alphaOf(dark.background) > 0x00, "Dark GLASS background must not be fully transparent")
    }

    @Test
    fun lightAndDarkSurfacesAreOpaqueWithoutBorder() {
        val lightFromLight = resolveWidgetSurfaceColors(SurfaceStyle.LIGHT, isDark = false)
        val lightFromDark = resolveWidgetSurfaceColors(SurfaceStyle.LIGHT, isDark = true)
        val darkFromLight = resolveWidgetSurfaceColors(SurfaceStyle.DARK, isDark = false)
        val darkFromDark = resolveWidgetSurfaceColors(SurfaceStyle.DARK, isDark = true)

        listOf(lightFromLight, lightFromDark, darkFromLight, darkFromDark).forEach { colors ->
            assertEquals(0xFF, alphaOf(colors.background))
            assertNull(colors.borderArgb)
        }

        assertEquals(lightFromLight, lightFromDark, "LIGHT style should remain light regardless of system theme")
        assertEquals(darkFromLight, darkFromDark, "DARK style should remain dark regardless of system theme")
        assertNotEquals(lightFromLight.background, darkFromDark.background)
    }

    @Test
    fun allSurfaceStylesResolveCleanly() {
        for (style in SurfaceStyle.entries) {
            for (isDark in listOf(false, true)) {
                val colors = resolveWidgetSurfaceColors(style, isDark = isDark)
                assertTrue(alphaOf(colors.onSurface) == 0xFF, "$style onSurface should be opaque")
                assertTrue(alphaOf(colors.accent) == 0xFF, "$style accent should be opaque")
                assertTrue(alphaOf(colors.onSurfaceVariant) > 0x00, "$style onSurfaceVariant should be visible")
                assertTrue(alphaOf(colors.progressTrack) > 0x00, "$style progressTrack should be visible")
            }
        }
    }

    @Test
    fun dynamicSurfaceFollowsSystemDarkFlag() {
        val light = resolveWidgetSurfaceColors(SurfaceStyle.DYNAMIC, isDark = false)
        val dark = resolveWidgetSurfaceColors(SurfaceStyle.DYNAMIC, isDark = true)

        assertEquals(0xFF, alphaOf(light.background))
        assertEquals(0xFF, alphaOf(dark.background))
        assertNull(light.borderArgb)
        assertNull(dark.borderArgb)
        assertNotEquals(light.background, dark.background)
    }
}
