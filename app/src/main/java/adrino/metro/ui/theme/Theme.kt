package adrino.metro.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import adrino.metro.domain.model.MetroAccents
import adrino.metro.domain.model.MetroThemeMode

val MetroShapes = Shapes(
  extraSmall = RoundedCornerShape(0.dp),
  small = RoundedCornerShape(0.dp),
  medium = RoundedCornerShape(0.dp),
  large = RoundedCornerShape(0.dp),
  extraLarge = RoundedCornerShape(0.dp),
)

@Composable
fun MetroLauncherTheme(
  themeMode: MetroThemeMode = MetroThemeMode.DARK,
  accentColorHex: Long = MetroAccents.defaultAccent.hex,
  content: @Composable () -> Unit,
) {
  val accentColor = Color(accentColorHex)

  val colorScheme = when (themeMode) {
    MetroThemeMode.DARK -> darkColorScheme(
      primary = accentColor,
      onPrimary = MetroPureWhite,
      primaryContainer = accentColor.copy(alpha = 0.25f),
      onPrimaryContainer = MetroPureWhite,
      secondary = accentColor,
      onSecondary = MetroPureWhite,
      background = MetroPitchBlack,
      onBackground = MetroPureWhite,
      surface = MetroDarkSurface,
      onSurface = MetroPureWhite,
      surfaceVariant = MetroDarkSurfaceElevated,
      onSurfaceVariant = MetroDarkMutedText,
      outline = MetroDarkOutline,
      error = MetroCrimsonAlert,
      onError = MetroPureWhite,
    )
    MetroThemeMode.LIGHT -> lightColorScheme(
      primary = accentColor,
      onPrimary = MetroPureWhite,
      primaryContainer = accentColor.copy(alpha = 0.16f),
      onPrimaryContainer = MetroPureBlack,
      secondary = accentColor,
      onSecondary = MetroPureWhite,
      background = MetroLightWhite,
      onBackground = MetroPureBlack,
      surface = MetroLightSurface,
      onSurface = MetroPureBlack,
      surfaceVariant = MetroLightSurfaceElevated,
      onSurfaceVariant = MetroLightMutedText,
      outline = MetroLightOutline,
      error = MetroCrimsonAlert,
      onError = MetroPureWhite,
    )
    MetroThemeMode.TRANSLUCENT -> darkColorScheme(
      primary = accentColor,
      onPrimary = MetroPureWhite,
      primaryContainer = accentColor.copy(alpha = 0.35f),
      onPrimaryContainer = MetroPureWhite,
      secondary = accentColor,
      onSecondary = MetroPureWhite,
      background = Color.Transparent,
      onBackground = MetroPureWhite,
      surface = Color(0xCC12141A),
      onSurface = MetroPureWhite,
      surfaceVariant = Color(0x9920242E),
      onSurfaceVariant = Color(0xFFD6DAE2),
      outline = Color(0x55FFFFFF),
      error = MetroCrimsonAlert,
      onError = MetroPureWhite,
    )
  }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = MetroTypography,
    shapes = MetroShapes,
    content = content,
  )
}
