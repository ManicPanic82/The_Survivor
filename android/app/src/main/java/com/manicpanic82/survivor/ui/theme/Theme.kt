package com.manicpanic82.survivor.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Emergency Console palette (approved UI direction, variant 1 iteration 2).
 *
 * Graphite surfaces with AA+ contrast for low light. Danger red is reserved for
 * emergency affordances (call strip, escalation banners) - never for decoration.
 */
val DangerRed = Color(0xFFB42318)

/** Danger red on dark surfaces (emergency affordances). */
val DangerRedDark = Color(0xFFD92D20)

/** Lighter danger red for text/glyphs on dark graphite (keeps AA contrast). */
val DangerRedText = Color(0xFFFF6B5E)

/** Amber: warnings, no-signal notices, SAMPLE labels. Never a "safe" state. */
val WarningAmber = Color(0xFFF5A524)

/** Deeper amber for text on light surfaces (AA contrast; [WarningAmber] fails on white). */
val WarningAmberOnLight = Color(0xFFB54708)

/** Green: a capability that is actually ready. */
val SuccessGreen = Color(0xFF12B76A)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF1E40AF),
    onPrimary = Color.White,
    secondary = Color(0xFF475569),
    onSecondary = Color.White,
    tertiary = WarningAmber,
    onTertiary = Color(0xFF111827),
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF111827),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111827),
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = Color(0xFF334155),
    error = DangerRed,
    onError = Color.White,
    outline = Color(0xFF94A3B8)
)

/**
 * Emergency Console dark scheme.
 * background #121417, surface #1B1F24, surfaceVariant #262B32,
 * onSurface #F2F4F7, onSurfaceVariant #AEB6C2, outline #39414B.
 */
private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF93C5FD),
    onPrimary = Color(0xFF0B1B33),
    primaryContainer = Color(0xFF1E3A5F),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = Color(0xFFAEB6C2),
    onSecondary = Color(0xFF121417),
    tertiary = WarningAmber,
    onTertiary = Color(0xFF121417),
    background = Color(0xFF121417),
    onBackground = Color(0xFFF2F4F7),
    surface = Color(0xFF1B1F24),
    onSurface = Color(0xFFF2F4F7),
    surfaceVariant = Color(0xFF262B32),
    onSurfaceVariant = Color(0xFFAEB6C2),
    surfaceContainerLowest = Color(0xFF0E1013),
    surfaceContainerLow = Color(0xFF16191D),
    surfaceContainer = Color(0xFF1B1F24),
    surfaceContainerHigh = Color(0xFF232830),
    surfaceContainerHighest = Color(0xFF2B313A),
    error = DangerRedDark,
    onError = Color.White,
    errorContainer = Color(0xFF3B1210),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF39414B),
    outlineVariant = Color(0xFF2A3038),
)

/**
 * Emergency Console type scale (P2 design tokens).
 *
 * System font only - no font files. Bodies sit one step above the Material 3
 * defaults with generous line heights so text stays glanceable under stress;
 * titles carry semi-bold weight for a strong hierarchy; labels use tabular
 * figures (tnum) so counts, compass readouts and "n of m" progress do not
 * jitter as digits change.
 */
val SurvivorTypography: Typography = Typography().copy(
    // Critical step instruction text - the largest body role.
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 26.sp,
        lineHeight = 34.sp,
        letterSpacing = 0.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 23.sp,
        lineHeight = 30.sp,
        letterSpacing = 0.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 26.sp,
        letterSpacing = 0.1.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.1.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 17.sp,
        lineHeight = 26.sp,
        letterSpacing = 0.25.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.2.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.25.sp,
    ),
    // Labels: tabular figures, slightly tracked for small-size legibility.
    labelLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.4.sp,
        fontFeatureSettings = "tnum",
    ),
    // labelMedium also labels the bottom navigation bar: kept at the default
    // 12sp so 200% font scale still fits the fixed-height NavigationBar.
    labelMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.5.sp,
        fontFeatureSettings = "tnum",
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.5.sp,
        fontFeatureSettings = "tnum",
    ),
)

/**
 * Emergency Console shapes (P2 design tokens): firm panel corners that read as
 * equipment, not pills. Emergency call controls keep [androidx.compose.ui.graphics.RectangleShape]
 * where they set it explicitly.
 */
val SurvivorShapes: Shapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun SurvivorTheme(
    darkTheme: Boolean = androidx.compose.foundation.isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = SurvivorTypography,
        shapes = SurvivorShapes,
        content = content
    )
}

/**
 * Red for the emergency call affordance, resolved against the current surface so
 * both schemes keep AA contrast. Danger red stays reserved for emergency affordances.
 */
@Composable
fun emergencyCallRed(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) DangerRedText else DangerRed

/** Amber for no-signal/warning text, resolved against the current surface for AA contrast. */
@Composable
fun warningTextColor(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) WarningAmber else WarningAmberOnLight
