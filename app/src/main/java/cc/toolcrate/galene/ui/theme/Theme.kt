package cc.toolcrate.galene.ui.theme

import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import cc.toolcrate.galene.data.AccentChoice

/** Family shapes: 4 dp chips and ticks, 10 dp buttons, 14 dp cards, 20 dp sheets (docs/family-look.md). */
val GaleneShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(20.dp),
)

/** True when the system asks for no animation (animator duration scale 0). */
val LocalReducedMotion = staticCompositionLocalOf { false }

/** The `off` colour: the empty ticks of a tick bar, an empty progress bar. */
val LocalOff = staticCompositionLocalOf { Mono.Off }

/** The Material colour roles for [dark] and [accent] (docs/family-look.md, "Colour"). */
fun galeneColors(dark: Boolean, accent: AccentChoice): ColorScheme {
    val a = accentOf(accent)
    val primary = a.accent(dark)
    val tint = a.tint(dark)
    val page = Mono.page(dark)
    val ink = Mono.ink(dark)
    fun scheme(
        card: Color, raised: Color, high: Color, muted: Color, outline: Color, hairline: Color,
    ) = (if (dark) darkColorScheme() else lightColorScheme()).copy(
        primary = primary, onPrimary = page,
        primaryContainer = tint, onPrimaryContainer = ink,
        secondary = ink, onSecondary = page,
        secondaryContainer = tint, onSecondaryContainer = ink,
        tertiary = primary, onTertiary = page,
        tertiaryContainer = tint, onTertiaryContainer = ink,
        background = page, onBackground = ink,
        surface = page, onSurface = ink,
        surfaceVariant = raised, onSurfaceVariant = muted,
        surfaceContainerLowest = page, surfaceContainerLow = card,
        surfaceContainer = page, surfaceContainerHigh = high, surfaceContainerHighest = raised,
        surfaceBright = page, surfaceDim = page,
        outline = outline, outlineVariant = hairline,
        // No red: an error is said in words, in ink.
        error = ink, onError = page, errorContainer = tint, onErrorContainer = ink,
        inverseSurface = ink, inverseOnSurface = page, inversePrimary = a.accent(!dark),
        surfaceTint = page, scrim = Color.Black,
    )
    return if (dark) {
        scheme(Mono.NightCard, Mono.NightRaised, Mono.NightHigh, Mono.NightMuted, Mono.NightOutline, Mono.NightHairline)
    } else {
        scheme(Mono.Card, Mono.Raised, Mono.High, Mono.Muted, Mono.Outline, Mono.Hairline)
    }
}

@Composable
fun GaleneTheme(
    dark: Boolean = isSystemInDarkTheme(),
    accent: AccentChoice = AccentChoice.Default,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val reduced = remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    CompositionLocalProvider(LocalReducedMotion provides reduced, LocalOff provides Mono.off(dark)) {
        MaterialTheme(
            colorScheme = remember(dark, accent) { galeneColors(dark, accent) },
            typography = GaleneTypography,
            shapes = GaleneShapes,
            content = content,
        )
    }
}
