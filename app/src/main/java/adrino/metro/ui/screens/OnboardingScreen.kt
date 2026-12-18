package adrino.metro.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import adrino.metro.model.MetroAccents
import adrino.metro.model.MetroThemeMode
import adrino.metro.model.ThemePreferences
import adrino.metro.ui.components.MetroEaseOut
import adrino.metro.ui.theme.MetroPureWhite

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MetroOnboardingScreen(
  preferences: ThemePreferences,
  isNotificationAccessEnabled: Boolean,
  isDefaultLauncher: Boolean,
  onSetThemeMode: (MetroThemeMode) -> Unit,
  onSetAccentColor: (Long) -> Unit,
  onOpenNotificationSettings: () -> Unit,
  onRequestDefaultLauncher: () -> Unit,
  onFinishOnboarding: () -> Unit,
) {
  var step by remember { mutableIntStateOf(0) }
  val totalSteps = 4

  BackHandler(enabled = step > 0) {
    step = (step - 1).coerceAtLeast(0)
  }

  val accentColor = Color(preferences.accentColorHex)
  val bgColor = if (preferences.themeMode == MetroThemeMode.TRANSLUCENT) {
    Color(0xD90A0C12)
  } else {
    MaterialTheme.colorScheme.background
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(bgColor)
      .statusBarsPadding()
      .navigationBarsPadding()
      .padding(horizontal = 24.dp, vertical = 16.dp),
  ) {
    // Top Metro step strip + skip
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(totalSteps) { idx ->
          Box(
            modifier = Modifier
              .width(if (idx == step) 36.dp else 18.dp)
              .height(4.dp)
              .background(
                if (idx <= step) accentColor
                else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.25f)
              )
          )
        }
      }
      Box(
        modifier = Modifier
          .height(48.dp)
          .clickable(onClick = onFinishOnboarding)
          .padding(horizontal = 8.dp)
          .testTag("onboarding_skip_button"),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "skip",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    // Animated horizontal Metro step content
    Box(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth(),
    ) {
      AnimatedContent(
        targetState = step,
        transitionSpec = {
          val forward = targetState >= initialState
          (slideInHorizontally(tween(300, easing = MetroEaseOut)) { if (forward) it / 3 else -it / 3 } +
            fadeIn(tween(260))) togetherWith
            (slideOutHorizontally(tween(220)) { if (forward) -it / 4 else it / 4 } +
              fadeOut(tween(180)))
        },
        label = "onboardingStep",
      ) { currentStep ->
        Column(
          modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.Center,
        ) {
          when (currentStep) {
            0 -> OnboardingWelcomeStep(accentColor = accentColor)
            1 -> OnboardingThemeStep(
              preferences = preferences,
              onSetThemeMode = onSetThemeMode,
              onSetAccentColor = onSetAccentColor,
            )
            2 -> OnboardingLiveFeaturesStep(
              accentColor = accentColor,
              isNotificationAccessEnabled = isNotificationAccessEnabled,
              onOpenNotificationSettings = onOpenNotificationSettings,
            )
            else -> OnboardingDefaultHomeStep(
              accentColor = accentColor,
              isDefaultLauncher = isDefaultLauncher,
              onRequestDefaultLauncher = onRequestDefaultLauncher,
            )
          }
        }
      }
    }

    // Bottom Metro Navigation Controls
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(top = 12.dp, bottom = 6.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (step > 0) {
        Row(
          modifier = Modifier
            .height(52.dp)
            .border(1.5.dp, MaterialTheme.colorScheme.outline)
            .clickable { step = (step - 1).coerceAtLeast(0) }
            .padding(horizontal = 18.dp)
            .testTag("onboarding_back_button"),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Previous",
            tint = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "back",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
          )
        }
      } else {
        Spacer(modifier = Modifier.width(1.dp))
      }

      val isLast = step == totalSteps - 1
      Row(
        modifier = Modifier
          .height(52.dp)
          .background(accentColor)
          .clickable {
            if (isLast) onFinishOnboarding() else step++
          }
          .padding(horizontal = 22.dp)
          .testTag(if (isLast) "onboarding_finish_button" else "onboarding_next_button"),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = if (isLast) "start metro" else "next",
          style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
          color = MetroPureWhite,
        )
        Spacer(modifier = Modifier.width(10.dp))
        Icon(
          imageVector = if (isLast) Icons.Filled.Check else Icons.AutoMirrored.Filled.ArrowForward,
          contentDescription = if (isLast) "Start MetroTile" else "Next",
          tint = MetroPureWhite,
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }
}

@Composable
private fun BigMetroHeading(
  kicker: String,
  headline: String,
  subtitle: String,
  accentColor: Color,
) {
  Text(
    text = kicker,
    style = MaterialTheme.typography.titleMedium,
    color = accentColor,
  )
  Spacer(modifier = Modifier.height(6.dp))
  Text(
    text = headline,
    style = MaterialTheme.typography.displayLarge.copy(
      fontSize = 54.sp,
      lineHeight = 56.sp,
      fontWeight = FontWeight.Light,
      letterSpacing = (-1.6).sp,
    ),
    color = MaterialTheme.colorScheme.onBackground,
  )
  Spacer(modifier = Modifier.height(14.dp))
  Text(
    text = subtitle,
    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Light),
    color = MaterialTheme.colorScheme.onSurfaceVariant,
  )
}

@Composable
private fun OnboardingWelcomeStep(accentColor: Color) {
  BigMetroHeading(
    kicker = "metrotile 8.1",
    headline = "hello.\nstart, alive.",
    subtitle = "Square and wide tiles that flip with live updates, album art, and your own photos.",
    accentColor = accentColor,
  )
  Spacer(modifier = Modifier.height(28.dp))

  // Mini animated-style Metro tile showcase
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Column(
      modifier = Modifier
        .weight(1f)
        .height(112.dp)
        .background(accentColor)
        .padding(12.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Icon(
        imageVector = Icons.Filled.Schedule,
        contentDescription = null,
        tint = MetroPureWhite,
        modifier = Modifier.size(28.dp),
      )
      Text(
        text = "clock & date",
        style = MaterialTheme.typography.titleMedium,
        color = MetroPureWhite,
      )
    }
    Column(
      modifier = Modifier
        .weight(1f)
        .height(112.dp)
        .background(accentColor.copy(alpha = 0.78f))
        .padding(12.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Icon(
        imageVector = Icons.Filled.PhotoLibrary,
        contentDescription = null,
        tint = MetroPureWhite,
        modifier = Modifier.size(28.dp),
      )
      Text(
        text = "live gallery",
        style = MaterialTheme.typography.titleMedium,
        color = MetroPureWhite,
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OnboardingThemeStep(
  preferences: ThemePreferences,
  onSetThemeMode: (MetroThemeMode) -> Unit,
  onSetAccentColor: (Long) -> Unit,
) {
  val accentColor = Color(preferences.accentColorHex)
  BigMetroHeading(
    kicker = "personalize",
    headline = "make it\nyours.",
    subtitle = "Switch between dark, light, or frosted translucent backdrop with your favorite tile color.",
    accentColor = accentColor,
  )
  Spacer(modifier = Modifier.height(24.dp))

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    MetroThemeMode.entries.forEach { mode ->
      val selected = preferences.themeMode == mode
      Box(
        modifier = Modifier
          .weight(1f)
          .height(50.dp)
          .background(if (selected) accentColor else MaterialTheme.colorScheme.surface)
          .border(1.5.dp, if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outline)
          .clickable { onSetThemeMode(mode) }
          .testTag("onboarding_theme_${mode.label}"),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = mode.label,
          style = MaterialTheme.typography.titleMedium,
          color = if (selected) MetroPureWhite else MaterialTheme.colorScheme.onSurface,
        )
      }
    }
  }

  Spacer(modifier = Modifier.height(18.dp))

  FlowRow(
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    MetroAccents.palette.take(12).forEach { accent ->
      val selected = preferences.accentColorHex == accent.hex
      Box(
        modifier = Modifier
          .size(48.dp)
          .background(Color(accent.hex))
          .then(
            if (selected) Modifier.border(2.5.dp, MaterialTheme.colorScheme.onBackground) else Modifier
          )
          .clickable { onSetAccentColor(accent.hex) }
          .testTag("onboarding_accent_${accent.name.lowercase()}"),
        contentAlignment = Alignment.Center,
      ) {
        if (selected) {
          Icon(
            imageVector = Icons.Filled.Check,
            contentDescription = accent.name,
            tint = MetroPureWhite,
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun OnboardingLiveFeaturesStep(
  accentColor: Color,
  isNotificationAccessEnabled: Boolean,
  onOpenNotificationSettings: () -> Unit,
) {
  BigMetroHeading(
    kicker = "live updates",
    headline = "badges &\nalbum art.",
    subtitle = "Show unread message counts and live album covers from Spotify or YouTube Music right on their tiles.",
    accentColor = accentColor,
  )
  Spacer(modifier = Modifier.height(24.dp))

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .background(MaterialTheme.colorScheme.surface)
      .border(1.5.dp, if (isNotificationAccessEnabled) accentColor else MaterialTheme.colorScheme.outline)
      .clickable(onClick = onOpenNotificationSettings)
      .padding(16.dp)
      .testTag("onboarding_notification_access_button"),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier = Modifier
        .size(48.dp)
        .background(accentColor),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = if (isNotificationAccessEnabled) Icons.Filled.Check else Icons.Filled.NotificationsActive,
        contentDescription = "Notification Access",
        tint = MetroPureWhite,
        modifier = Modifier.size(24.dp),
      )
    }
    Spacer(modifier = Modifier.width(14.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = if (isNotificationAccessEnabled) "live access enabled" else "enable notification access",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = if (isNotificationAccessEnabled) {
          "App badges and now-playing music tiles are active."
        } else {
          "Tap to turn on live notification counts and music cover art."
        },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Icon(
      imageVector = Icons.Filled.GraphicEq,
      contentDescription = null,
      tint = accentColor,
      modifier = Modifier.size(22.dp),
    )
  }
}

@Composable
private fun OnboardingDefaultHomeStep(
  accentColor: Color,
  isDefaultLauncher: Boolean,
  onRequestDefaultLauncher: () -> Unit,
) {
  BigMetroHeading(
    kicker = "ready",
    headline = "your home\nscreen.",
    subtitle = "Set MetroTile as your default launcher so pressing Home always brings you back to Start.",
    accentColor = accentColor,
  )
  Spacer(modifier = Modifier.height(24.dp))

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .background(MaterialTheme.colorScheme.surface)
      .border(1.5.dp, if (isDefaultLauncher) accentColor else MaterialTheme.colorScheme.outline)
      .clickable(onClick = onRequestDefaultLauncher)
      .padding(16.dp)
      .testTag("onboarding_default_launcher_button"),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier = Modifier
        .size(48.dp)
        .background(accentColor),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = if (isDefaultLauncher) Icons.Filled.Check else Icons.Filled.Home,
        contentDescription = "Default Home Launcher",
        tint = MetroPureWhite,
        modifier = Modifier.size(24.dp),
      )
    }
    Spacer(modifier = Modifier.width(14.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = if (isDefaultLauncher) "default launcher active" else "set as default launcher",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = if (isDefaultLauncher) {
          "MetroTile is ready as your device Home screen."
        } else {
          "Tap to open the system Home chooser."
        },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
