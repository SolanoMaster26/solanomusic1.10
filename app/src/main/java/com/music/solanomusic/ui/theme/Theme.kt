package com.music.solanomusic.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isSpecified
import java.io.File
import com.music.solanomusic.R
import com.music.solanomusic.data.settings.AppFont
import com.music.solanomusic.data.themes.ThemeManifestParser
import com.music.solanomusic.data.themes.ThemePack

// Apple Music's signature red. No longer the primary accent, but kept for the
// spots (Replay's rank badge) that want that specific red regardless of theme.
val AccentRed = Color(0xFFFA2D48)

private val DarkColors = darkColorScheme(
    primary = Color.White,
    onPrimary = Color.Black,
    background = Color.Black,
    onBackground = Color.White,
    surface = Color(0xFF0D0D0F),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF1C1C1E),
    onSurfaceVariant = Color(0xFF8E8E93),
    outline = Color(0xFF2C2C2E),
)

private val LightColors = lightColorScheme(
    primary = Color.Black,
    onPrimary = Color.White,
    background = Color.White,
    onBackground = Color.Black,
    surface = Color(0xFFF7F7F9),
    onSurface = Color.Black,
    surfaceVariant = Color(0xFFF2F2F7),
    onSurfaceVariant = Color(0xFF6E6E73),
    outline = Color(0xFFE5E5EA),
)

/**
 * SF Pro Display, the face Apple Music itself is set in, drawn one weight
 * lighter than it is asked for.
 *
 * Measured against Apple Music's own screens, every weight here came out a
 * cut heavier than the same text there: its titles are Semibold where these
 * asked for Bold, its metadata Medium where these asked for Semibold. The
 * shift is made once, in the family, so it reaches the type scale and every
 * weight set in place alike and keeps the steps between them: Heavy draws
 * Bold, Bold draws Semibold, Semibold draws Medium, Medium draws Regular.
 * Regular stays Regular — no lighter cut is bundled, and Apple's body text is
 * Regular too. A FontWeight in this app therefore names the step it sits at in
 * the scale, not the cut it draws.
 *
 * Compose synthesises nothing, so a weight outside these falls back to the
 * nearest one listed.
 */
val SFProDisplay = FontFamily(
    Font(R.font.sf_pro_display_regular, FontWeight.W400),
    Font(R.font.sf_pro_display_regular, FontWeight.W500),
    Font(R.font.sf_pro_display_medium, FontWeight.W600),
    Font(R.font.sf_pro_display_semibold, FontWeight.W700),
    Font(R.font.sf_pro_display_bold, FontWeight.W800),
)

/*
 * Letter spacing measured off Apple Music's own screens: the spacing the
 * bundled Display cut needs, at the weight it draws, to set a line to the
 * width Apple sets it. Apple sets text under 20pt in SF Pro Text, which is
 * spaced looser than Display, so the small sizes open up — about +0.25 to
 * +0.4 at 12 to 14 — and the spacing closes as the size grows, to just under
 * nothing for semibold titles at 18 to 24. The large titles had nothing to
 * measure against and follow the same trend.
 */
private val SolanoMusicTypography = Typography(
    displayLarge = TextStyle(fontWeight = FontWeight.W800, fontSize = 34.sp, letterSpacing = (-0.5).sp),
    headlineLarge = TextStyle(fontWeight = FontWeight.W800, fontSize = 30.sp, letterSpacing = (-0.4).sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.W700, fontSize = 22.sp, letterSpacing = (-0.25).sp),
    titleLarge = TextStyle(fontWeight = FontWeight.W700, fontSize = 20.sp, letterSpacing = (-0.2).sp),
    titleMedium = TextStyle(fontWeight = FontWeight.W600, fontSize = 16.sp, letterSpacing = 0.05.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.W400, fontSize = 16.sp, letterSpacing = 0.2.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.W400, fontSize = 14.sp, letterSpacing = 0.3.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.W600, fontSize = 12.sp, letterSpacing = 0.25.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.W600, fontSize = 11.sp, letterSpacing = 0.3.sp),
).withFamily(SFProDisplay)

/**
 * SF Pro Display as the app first shipped it, before [SFProDisplay] moved every
 * weight a cut lighter: each weight draws its own cut, Heavy included. Kept for
 * [AppFont.LEGACY].
 */
val SFProDisplayLegacy = FontFamily(
    Font(R.font.sf_pro_display_regular, FontWeight.W400),
    Font(R.font.sf_pro_display_medium, FontWeight.W500),
    Font(R.font.sf_pro_display_semibold, FontWeight.W600),
    Font(R.font.sf_pro_display_bold, FontWeight.W700),
    Font(R.font.sf_pro_display_heavy, FontWeight.W800),
)

// Heavy, tight typography — the original scale [AppFont.LEGACY] restores.
private val LegacyTypography = Typography(
    displayLarge = TextStyle(fontWeight = FontWeight.W800, fontSize = 34.sp, letterSpacing = (-0.8).sp),
    headlineLarge = TextStyle(fontWeight = FontWeight.W800, fontSize = 30.sp, letterSpacing = (-0.7).sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.W700, fontSize = 22.sp, letterSpacing = (-0.4).sp),
    titleLarge = TextStyle(fontWeight = FontWeight.W700, fontSize = 20.sp, letterSpacing = (-0.3).sp),
    titleMedium = TextStyle(fontWeight = FontWeight.W600, fontSize = 16.sp, letterSpacing = (-0.2).sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.W400, fontSize = 16.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.W400, fontSize = 14.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.W600, fontSize = 12.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.W600, fontSize = 11.sp),
).withFamily(SFProDisplayLegacy)

/** Applies [family] to every style in the scale, so nothing is left on Roboto. */
private fun Typography.withFamily(family: FontFamily) = Typography(
    displayLarge = displayLarge.copy(fontFamily = family),
    displayMedium = displayMedium.copy(fontFamily = family),
    displaySmall = displaySmall.copy(fontFamily = family),
    headlineLarge = headlineLarge.copy(fontFamily = family),
    headlineMedium = headlineMedium.copy(fontFamily = family),
    headlineSmall = headlineSmall.copy(fontFamily = family),
    titleLarge = titleLarge.copy(fontFamily = family),
    titleMedium = titleMedium.copy(fontFamily = family),
    titleSmall = titleSmall.copy(fontFamily = family),
    bodyLarge = bodyLarge.copy(fontFamily = family),
    bodyMedium = bodyMedium.copy(fontFamily = family),
    bodySmall = bodySmall.copy(fontFamily = family),
    labelLarge = labelLarge.copy(fontFamily = family),
    labelMedium = labelMedium.copy(fontFamily = family),
    labelSmall = labelSmall.copy(fontFamily = family),
)

private fun Typography.scaled(scale: Float) = Typography(
    displayLarge = displayLarge.copy(fontSize = displayLarge.fontSize * scale),
    displayMedium = displayMedium.copy(fontSize = displayMedium.fontSize * scale),
    displaySmall = displaySmall.copy(fontSize = displaySmall.fontSize * scale),
    headlineLarge = headlineLarge.copy(fontSize = headlineLarge.fontSize * scale),
    headlineMedium = headlineMedium.copy(fontSize = headlineMedium.fontSize * scale),
    headlineSmall = headlineSmall.copy(fontSize = headlineSmall.fontSize * scale),
    titleLarge = titleLarge.copy(fontSize = titleLarge.fontSize * scale),
    titleMedium = titleMedium.copy(fontSize = titleMedium.fontSize * scale),
    titleSmall = titleSmall.copy(fontSize = titleSmall.fontSize * scale),
    bodyLarge = bodyLarge.copy(fontSize = bodyLarge.fontSize * scale),
    bodyMedium = bodyMedium.copy(fontSize = bodyMedium.fontSize * scale),
    bodySmall = bodySmall.copy(fontSize = bodySmall.fontSize * scale),
    labelLarge = labelLarge.copy(fontSize = labelLarge.fontSize * scale),
    labelMedium = labelMedium.copy(fontSize = labelMedium.fontSize * scale),
    labelSmall = labelSmall.copy(fontSize = labelSmall.fontSize * scale),
)

private fun Typography.withTypeSettings(weight: String, spacing: String): Typography {
    val spacingDelta = when (spacing) { "TIGHT" -> -0.15f; "LOOSE" -> 0.15f; else -> 0f }
    fun style(s: TextStyle): TextStyle {
        val nextWeight = when (weight) {
            "BOLD" -> FontWeight.Bold
            "MEDIUM" -> when (s.fontWeight) {
                FontWeight.W100, FontWeight.W200, FontWeight.W300, FontWeight.W400 -> FontWeight.W500
                FontWeight.W500 -> FontWeight.W600
                FontWeight.W600 -> FontWeight.W700
                else -> FontWeight.W800
            }
            else -> s.fontWeight
        }
        val baseSpacing = if (s.letterSpacing.isSpecified) s.letterSpacing else 0.sp
        return s.copy(fontWeight = nextWeight, letterSpacing = TextUnit(baseSpacing.value + spacingDelta, baseSpacing.type))
    }
    return Typography(
        displayLarge = style(displayLarge), displayMedium = style(displayMedium), displaySmall = style(displaySmall),
        headlineLarge = style(headlineLarge), headlineMedium = style(headlineMedium), headlineSmall = style(headlineSmall),
        titleLarge = style(titleLarge), titleMedium = style(titleMedium), titleSmall = style(titleSmall),
        bodyLarge = style(bodyLarge), bodyMedium = style(bodyMedium), bodySmall = style(bodySmall),
        labelLarge = style(labelLarge), labelMedium = style(labelMedium), labelSmall = style(labelSmall),
    )
}

/** Every colour role from a theme's seven colours, so no component keeps a default. */
private fun ColorScheme.withPack(pack: ThemePack): ColorScheme {
    val c = pack.manifest.colors
    fun color(value: String) = Color(ThemeManifestParser.argb(value))
    val accent = color(c.accent)
    val onAccent = if (accent.luminance() > 0.18f) Color.Black else Color.White
    val background = color(c.background)
    val surface = color(c.surface)
    val card = color(c.card)
    val text = color(c.text)
    val secondaryText = color(c.textSecondary)
    val outline = color(c.outline)
    return copy(
        primary = accent, onPrimary = onAccent, primaryContainer = card, onPrimaryContainer = text,
        secondary = accent, onSecondary = onAccent, secondaryContainer = card, onSecondaryContainer = text,
        tertiary = accent, onTertiary = onAccent, tertiaryContainer = card, onTertiaryContainer = text,
        background = background, onBackground = text,
        surface = surface, onSurface = text,
        surfaceVariant = card, onSurfaceVariant = secondaryText,
        surfaceTint = accent, inversePrimary = accent,
        inverseSurface = text, inverseOnSurface = background,
        surfaceBright = card, surfaceDim = background,
        surfaceContainerLowest = background, surfaceContainerLow = surface,
        surfaceContainer = surface, surfaceContainerHigh = card, surfaceContainerHighest = card,
        outline = outline, outlineVariant = outline,
    )
}

private fun shapesFor(corners: Int): Shapes {
    val r = corners.coerceIn(0, 32)
    return Shapes(
        extraSmall = RoundedCornerShape((r / 4).dp),
        small = RoundedCornerShape((r / 2).dp),
        medium = RoundedCornerShape(r.dp),
        large = RoundedCornerShape((r * 4 / 3).dp),
        extraLarge = RoundedCornerShape((r * 2).dp),
    )
}

@Composable
fun SolanoMusicTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    font: AppFont = AppFont.DEFAULT,
    customFontPath: String? = null,
    customAccent: Color? = null,
    pureBlack: Boolean = false,
    systemColors: Boolean = false,
    highTextContrast: Boolean = false,
    textScale: Float = 1f,
    textWeight: String = "NORMAL",
    textSpacing: String = "NORMAL",
    themePack: ThemePack? = null,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val dynamic = systemColors && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val customFontFamily = remember(customFontPath) {
        customFontPath?.let { path -> runCatching { FontFamily(Font(file = File(path), weight = FontWeight.W400)) }.getOrNull() }
    }
    val packFontFamily = remember(themePack) {
        themePack?.let { pack ->
            pack.manifest.font?.let { font ->
                runCatching {
                    FontFamily(
                        listOfNotNull(
                            pack.file(font.regular)?.let { Font(file = it, weight = FontWeight.W400) },
                            font.bold?.let { pack.file(it) }?.let { Font(file = it, weight = FontWeight.W700) },
                        ),
                    )
                }.getOrNull()
            }
        }
    }
    val corners = themePack?.manifest?.corners
    MaterialTheme(
        shapes = if (corners != null) shapesFor(corners) else Shapes(),
        colorScheme = (if (dynamic) {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else if (darkTheme) DarkColors else LightColors).let { base ->
            val accent = customAccent ?: base.primary
            base.copy(
                primary = accent,
                onPrimary = if (accent.luminance() > 0.5f) Color.Black else Color.White,
                onSurfaceVariant = if (highTextContrast) {
                    if (darkTheme) Color(0xFFE1E1E6) else Color(0xFF3A3A3C)
                } else base.onSurfaceVariant,
                background = if (darkTheme && pureBlack) Color.Black else base.background,
                surface = if (darkTheme && pureBlack) Color.Black else base.surface,
            )
        }.let { own -> if (themePack != null) own.withPack(themePack) else own },
        typography = (when (font) {
            AppFont.DEFAULT -> SolanoMusicTypography
            AppFont.LEGACY -> LegacyTypography
            AppFont.SERIF -> SolanoMusicTypography.withFamily(FontFamily.Serif)
            AppFont.MONOSPACE -> SolanoMusicTypography.withFamily(FontFamily.Monospace)
            AppFont.CUSTOM -> customFontFamily?.let(SolanoMusicTypography::withFamily) ?: SolanoMusicTypography
        }).let { own -> packFontFamily?.let(own::withFamily) ?: own }
            .withTypeSettings(textWeight, textSpacing).scaled(textScale.coerceIn(0.85f, 1.25f)),
        content = content,
    )
}

/**
 * Draws the status and navigation bar glyphs dark or light.
 *
 * `enableEdgeToEdge()` decides this from the *system* dark-mode setting, which
 * is the wrong input the moment the in-app theme disagrees with it: Light theme
 * on a phone in dark mode left white icons on a white bar, invisible. The bars
 * have to follow the content the app is actually painting. The player supplies
 * its own stable light-icon value and paints contrast behind it; every other
 * surface follows the theme. Hence a parameter rather than reading it here.
 */
@Composable
fun SystemBarIcons(dark: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return
    val window = findWindow(view) ?: return
    SideEffect {
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = dark
            isAppearanceLightNavigationBars = dark
        }
    }
}

