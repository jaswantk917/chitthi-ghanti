package io.github.jaswantk917.chitthi.ui.theme

import android.app.Activity
import android.content.Context
import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTonalElevationEnabled
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import io.github.jaswantk917.sheet.AppFont
import io.github.jaswantk917.sheet.DarkMode
import io.github.jaswantk917.sheet.LocalDarkTheme
import io.github.jaswantk917.sheet.SuitePalettes
import io.github.jaswantk917.sheet.SuitePalettes.toAmoled
import io.github.jaswantk917.sheet.isDark

// Expressive leans on big, soft corners; the "increased" steps are what cards and sheets use
private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
    largeIncreased = RoundedCornerShape(28.dp),
    extraLargeIncreased = RoundedCornerShape(36.dp),
    extraExtraLarge = RoundedCornerShape(48.dp),
)

enum class Palette(val displayName: String) {
    Chitthi("Chitthi"),
    Wallpaper("Wallpaper"),
    Violet("Violet"),
    Coral("Coral"),
    Ember("Ember"),
    Forest("Forest"),
    Lagoon("Lagoon"),
    Azure("Azure"),
    Fuchsia("Fuchsia"),
}

fun Palette.colorScheme(context: Context, dark: Boolean): ColorScheme = when (this) {
    Palette.Chitthi -> if (dark) SuitePalettes.tringDark else SuitePalettes.tringLight
    Palette.Wallpaper -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        if (dark) SuitePalettes.tringDark else SuitePalettes.tringLight
    }
    Palette.Violet -> if (dark) SuitePalettes.violetDark else SuitePalettes.violetLight
    Palette.Coral -> if (dark) SuitePalettes.coralDark else SuitePalettes.coralLight
    Palette.Ember -> if (dark) SuitePalettes.emberDark else SuitePalettes.emberLight
    Palette.Forest -> if (dark) SuitePalettes.forestDark else SuitePalettes.forestLight
    Palette.Lagoon -> if (dark) SuitePalettes.lagoonDark else SuitePalettes.lagoonLight
    Palette.Azure -> if (dark) SuitePalettes.azureDark else SuitePalettes.azureLight
    Palette.Fuchsia -> if (dark) SuitePalettes.fuchsiaDark else SuitePalettes.fuchsiaLight
}

@Composable
fun ChitthiTheme(
    palette: Palette = Palette.Chitthi,
    amoled: Boolean = false,
    darkMode: DarkMode = DarkMode.SYSTEM,
    font: AppFont = AppFont.BOLD,
    content: @Composable () -> Unit,
) {
    val dark = darkMode.isDark()
    val context = LocalContext.current
    val base = palette.colorScheme(context, dark)
    val trueBlack = dark && amoled
    // pure black only means something in the dark
    val colorScheme = if (trueBlack) base.toAmoled() else base
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context as? Activity ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(activity.window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }
    CompositionLocalProvider(
        LocalDarkTheme provides dark,
        LocalTonalElevationEnabled provides !trueBlack,
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
            shapes = AppShapes,
            typography = appTypography(font),
        ) {
            // screens draw on plain backgrounds, not Surfaces, so bare Text would otherwise fall back to black
            CompositionLocalProvider(LocalContentColor provides colorScheme.onSurface, content = content)
        }
    }
}
