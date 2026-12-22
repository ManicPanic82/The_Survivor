package com.manicpanic82.survivor.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guards the pure P2 design-token values: the Emergency Console type scale must
 * stay glanceable (generous body line heights), hierarchical (titles ordered)
 * and honest about its font (system font only, no bundled font files).
 */
class ThemeTokensTest {

    private val typography = SurvivorTypography

    @Test
    fun bodyRolesKeepGenerousLineHeight() {
        // At-a-glance readability: line height is at least 1.4x the font size.
        for (style in listOf(typography.bodyLarge, typography.bodyMedium, typography.bodySmall)) {
            val ratio = style.lineHeight.value / style.fontSize.value
            assertTrue("line height $ratio must be >= 1.4 for ${style.fontSize}", ratio >= 1.4f)
        }
    }

    @Test
    fun titleHierarchyIsOrderedAndBoldEnough() {
        assertTrue(typography.titleLarge.fontSize > typography.titleMedium.fontSize)
        assertTrue(typography.titleMedium.fontSize > typography.titleSmall.fontSize)
        for (style in listOf(typography.titleLarge, typography.titleMedium, typography.titleSmall)) {
            assertTrue("titles must be semi-bold or heavier", (style.fontWeight?.weight ?: 0) >= 600)
        }
    }

    @Test
    fun labelsUseTabularFigures() {
        for (style in listOf(typography.labelLarge, typography.labelMedium, typography.labelSmall)) {
            assertEquals("tnum", style.fontFeatureSettings)
        }
    }

    @Test
    fun allOverriddenStylesUseTheSystemFont() {
        val overridden: List<TextStyle> = listOf(
            typography.headlineSmall,
            typography.titleLarge, typography.titleMedium, typography.titleSmall,
            typography.bodyLarge, typography.bodyMedium, typography.bodySmall,
            typography.labelLarge, typography.labelMedium, typography.labelSmall,
        )
        for (style in overridden) {
            assertEquals(FontFamily.Default, style.fontFamily)
        }
    }
}
