package cc.toolcrate.galene.ui.theme

import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/** Family shapes: 24 dp cards, 28 dp sheets (docs/family-look.md). */
val GaleneShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/** True when the system asks for no animation (animator duration scale 0). */
val LocalReducedMotion = staticCompositionLocalOf { false }

private val LightColors = lightColorScheme(
    primary = Mono.Accent, onPrimary = Mono.OnAccent,
    primaryContainer = Mono.Tint, onPrimaryContainer = Mono.Ink,
    secondary = Mono.Ink, onSecondary = Mono.Page,
    secondaryContainer = Mono.Tint, onSecondaryContainer = Mono.Ink,
    tertiary = Mono.Accent, onTertiary = Mono.OnAccent,
    tertiaryContainer = Mono.Tint, onTertiaryContainer = Mono.Ink,
    background = Mono.Page, onBackground = Mono.Ink,
    surface = Mono.Page, onSurface = Mono.Ink,
    surfaceVariant = Mono.Raised, onSurfaceVariant = Mono.Muted,
    surfaceContainerLowest = Mono.Page, surfaceContainerLow = Mono.Card,
    surfaceContainer = Mono.Page, surfaceContainerHigh = Mono.High, surfaceContainerHighest = Mono.Raised,
    outline = Mono.Line, outlineVariant = Mono.Hairline,
    // No red: an error is said in words, in ink.
    error = Mono.Ink, onError = Mono.Page, errorContainer = Mono.Tint, onErrorContainer = Mono.Ink,
    inverseSurface = Mono.Ink, inverseOnSurface = Mono.Page, inversePrimary = Mono.NightAccent,
    surfaceTint = Mono.Page, scrim = Mono.Ink,
)

private val DarkColors = darkColorScheme(
    primary = Mono.NightAccent, onPrimary = Mono.NightOnAccent,
    primaryContainer = Mono.NightTint, onPrimaryContainer = Mono.NightInk,
    secondary = Mono.NightInk, onSecondary = Mono.NightPage,
    secondaryContainer = Mono.NightTint, onSecondaryContainer = Mono.NightInk,
    tertiary = Mono.NightAccent, onTertiary = Mono.NightOnAccent,
    tertiaryContainer = Mono.NightTint, onTertiaryContainer = Mono.NightInk,
    background = Mono.NightPage, onBackground = Mono.NightInk,
    surface = Mono.NightPage, onSurface = Mono.NightInk,
    surfaceVariant = Mono.NightRaised, onSurfaceVariant = Mono.NightMuted,
    surfaceContainerLowest = Mono.NightPage, surfaceContainerLow = Mono.NightCard,
    surfaceContainer = Mono.NightPage, surfaceContainerHigh = Mono.NightHigh, surfaceContainerHighest = Mono.NightRaised,
    outline = Mono.NightLine, outlineVariant = Mono.NightHairline,
    error = Mono.NightInk, onError = Mono.NightPage, errorContainer = Mono.NightTint, onErrorContainer = Mono.NightInk,
    inverseSurface = Mono.NightInk, inverseOnSurface = Mono.NightPage, inversePrimary = Mono.Accent,
    surfaceTint = Mono.NightPage, scrim = Mono.NightPage,
)

@Composable
fun GaleneTheme(
    dark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val reduced = remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    CompositionLocalProvider(LocalReducedMotion provides reduced) {
        MaterialTheme(
            colorScheme = if (dark) DarkColors else LightColors,
            typography = GaleneTypography,
            shapes = GaleneShapes,
            content = content,
        )
    }
}
