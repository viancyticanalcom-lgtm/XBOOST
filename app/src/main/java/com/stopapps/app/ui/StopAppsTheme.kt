package com.stopapps.app.ui

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

/**
 * HIG-principled theme translated to Material 3 (not iOS chrome):
 * - Grouped background hierarchy: page background is a quiet gray/black,
 *   content sits on raised surface "groups" (HIG color.md › grouped
 *   backgrounds, lists-and-tables.md › grouped style).
 * - One restrained accent (blue) for interactive elements and status;
 *   everything else is neutral label/secondary-label tones.
 * - Semantic light/dark pairs defined by role, respecting the system
 *   appearance with no app-level appearance switch (dark-mode.md).
 * - Type scale mapped from HIG sizes (tokens.md): Large Title 34,
 *   Title 28/22/20, Headline 17 semibold, Body 17, Subhead 15,
 *   Footnote 13, Caption 12. System font (Roboto) throughout.
 * Dynamic color is off by default so the accent stays consistent and
 * contrast-verified in both appearances.
 */
private val LightColors = lightColorScheme(
    primary = Color(0xFF638600),            // accent, 5.2:1 on white
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEAF7C6),
    onPrimaryContainer = Color(0xFF263500),
    secondary = Color(0xFF52636A),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE5EEF0),
    onSecondaryContainer = Color(0xFF14252D),
    tertiary = Color(0xFF638600),           // "running" status only
    onTertiary = Color.White,
    error = Color(0xFFC81E1E),
    onError = Color.White,
    errorContainer = Color(0xFFFDECEC),
    onErrorContainer = Color(0xFF7A1010),
    background = Color(0xFFF3F7F8),         // grouped page background
    onBackground = Color(0xFF14252D),
    surface = Color.White,                  // grouped card surface
    onSurface = Color(0xFF14252D),
    surfaceVariant = Color(0xFFE5EEF0),
    onSurfaceVariant = Color(0xFF52656D),   // secondary label, 5.4:1 on grouped bg
    outline = Color(0xFFA8BBC2),
    outlineVariant = Color(0xFFDCE7EA),     // hairline separators
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFB8F500),            // accent, brighter for dark bg
    onPrimary = Color(0xFF001A33),
    primaryContainer = Color(0xFF164B4A),
    onPrimaryContainer = Color(0xFFEAF7C6),
    secondary = Color(0xFFAABAC4),
    onSecondary = Color(0xFF14252D),
    secondaryContainer = Color(0xFF243440),
    onSecondaryContainer = Color(0xFFF3F7F8),
    tertiary = Color(0xFFB8F500),
    onTertiary = Color(0xFF263500),
    error = Color(0xFFFF6961),
    onError = Color(0xFF3D0000),
    errorContainer = Color(0xFF5C1414),
    onErrorContainer = Color(0xFFFDECEC),
    background = Color(0xFF0B1118),               // grouped page background (dark)
    onBackground = Color.White,
    surface = Color(0xFF14252D),            // grouped card surface (dark)
    onSurface = Color.White,
    surfaceVariant = Color(0xFF243440),
    onSurfaceVariant = Color(0xFFAABAC4),   // secondary label, 7.9:1 on surface
    outline = Color(0xFF425563),
    outlineVariant = Color(0xFF293B47),
)

/** HIG type scale mapped onto Material 3 roles (sizes in sp, system font). */
private val AppTypography = Typography(
    displaySmall = TextStyle( // Large Title
        fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold,
        fontSize = 34.sp, lineHeight = 41.sp
    ),
    headlineMedium = TextStyle( // Title 1
        fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold,
        fontSize = 28.sp, lineHeight = 34.sp
    ),
    headlineSmall = TextStyle( // Title 2
        fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold,
        fontSize = 22.sp, lineHeight = 28.sp
    ),
    titleLarge = TextStyle( // Title 3
        fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp, lineHeight = 25.sp
    ),
    titleMedium = TextStyle( // Headline
        fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp, lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp, lineHeight = 20.sp
    ),
    bodyLarge = TextStyle( // Body
        fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal,
        fontSize = 17.sp, lineHeight = 22.sp
    ),
    bodyMedium = TextStyle( // Subhead
        fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal,
        fontSize = 15.sp, lineHeight = 20.sp
    ),
    bodySmall = TextStyle( // Footnote
        fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal,
        fontSize = 13.sp, lineHeight = 18.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp, lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp, lineHeight = 18.sp
    ),
    labelSmall = TextStyle( // Caption / section headers
        fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp, lineHeight = 16.sp
    ),
)

@Composable
fun StopAppsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        // Edge-to-edge: bars stay transparent (enforced at targetSdk 36);
        // only the icon appearance follows the theme.
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !darkTheme
        controller.isAppearanceLightNavigationBars = !darkTheme
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content
    )
}
