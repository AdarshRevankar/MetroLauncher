package adrino.metro.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import adrino.metro.R
import adrino.metro.model.IconPackInfo
import adrino.metro.model.MetroAccents
import adrino.metro.model.MetroThemeMode
import adrino.metro.model.ThemePreferences
import adrino.metro.model.TileKind
import adrino.metro.model.TileSize
import adrino.metro.ui.components.rememberDrawableImageBitmap
import adrino.metro.ui.theme.MetroPureWhite

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MetroSettingsScreen(
  preferences: ThemePreferences,
  availableIconPacks: List<IconPackInfo>,
  isNotificationAccessEnabled: Boolean,
  isDefaultLauncher: Boolean,
  onSetThemeMode: (MetroThemeMode) -> Unit,
  onSetAccentColor: (Long) -> Unit,
  onSetTileGapDp: (Int) -> Unit,
  onSetShowSmallLabels: (Boolean) -> Unit,
  onSelectIconPack: (String?) -> Unit,
  onPinLiveTile: (TileKind, String, TileSize) -> Unit,
  onOpenGalleryViewer: () -> Unit,
  onOpenNotificationSettings: () -> Unit,
  onOpenDefaultLauncherSettings: () -> Unit,
  onReplayOnboarding: () -> Unit,
  onResetLayout: () -> Unit,
  onClose: () -> Unit,
) {
  BackHandler(onBack = onClose)

  val screenBg = if (preferences.themeMode == MetroThemeMode.TRANSLUCENT) {
    Color(0xCC0A0C12)
  } else {
    MaterialTheme.colorScheme.background
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(screenBg)
      .statusBarsPadding()
      .navigationBarsPadding()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 20.dp, vertical = 12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(
        onClick = onClose,
        modifier = Modifier
          .size(48.dp)
          .testTag("settings_back_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowBack,
          contentDescription = "Back",
          tint = MaterialTheme.colorScheme.onBackground,
        )
      }
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = stringResource(R.string.settings_title),
        style = MaterialTheme.typography.displayMedium,
        color = MaterialTheme.colorScheme.onBackground,
      )
    }

    Spacer(modifier = Modifier.height(20.dp))

    // Theme Mode: Dark, Light, Translucent (with blur)
    SectionTitle("theme & backdrop")
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      MetroThemeMode.entries.forEach { mode ->
        ThemeChoiceButton(
          label = mode.label,
          selected = preferences.themeMode == mode,
          onClick = { onSetThemeMode(mode) },
          tag = "theme_${mode.label}_button",
          modifier = Modifier.weight(1f),
        )
      }
    }
    Text(
      text = when (preferences.themeMode) {
        MetroThemeMode.DARK -> "Pitch black Metro dark canvas"
        MetroThemeMode.LIGHT -> "Crisp white Metro light canvas"
        MetroThemeMode.TRANSLUCENT -> "Frosted translucent tiles over blurred scenic backdrop"
      },
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(top = 6.dp),
    )

    Spacer(modifier = Modifier.height(22.dp))

    // Accent Color Picker
    SectionTitle("accent color")
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      MetroAccents.palette.forEach { accent ->
        val selected = preferences.accentColorHex == accent.hex
        Box(
          modifier = Modifier
            .size(52.dp)
            .background(Color(accent.hex))
            .then(
              if (selected) Modifier.border(2.5.dp, MaterialTheme.colorScheme.onBackground)
              else Modifier
            )
            .clickable { onSetAccentColor(accent.hex) }
            .testTag("accent_swatch_${accent.name.lowercase()}"),
          contentAlignment = Alignment.Center,
        ) {
          if (selected) {
            Icon(
              imageVector = Icons.Filled.Check,
              contentDescription = accent.name,
              tint = MetroPureWhite,
              modifier = Modifier.size(22.dp),
            )
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(22.dp))

    // Grid Spacing
    SectionTitle("tile spacing")
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      listOf(4 to "tight", 8 to "classic", 12 to "open").forEach { (gap, label) ->
        ThemeChoiceButton(
          label = label,
          selected = preferences.tileGapDp == gap,
          onClick = { onSetTileGapDp(gap) },
          tag = "gap_${label}_button",
          modifier = Modifier.weight(1f),
        )
      }
    }

    Spacer(modifier = Modifier.height(14.dp))

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .height(56.dp)
        .clickable { onSetShowSmallLabels(!preferences.showSmallTileLabels) },
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "show labels on small tiles",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
          text = "Display app titles inside 1x1 square tiles",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Switch(
        checked = preferences.showSmallTileLabels,
        onCheckedChange = onSetShowSmallLabels,
        modifier = Modifier.testTag("small_labels_switch"),
      )
    }

    Spacer(modifier = Modifier.height(20.dp))

    // Pin Built-in Live Tiles
    SectionTitle("pin live tiles")
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      QuickPinTileButton(
        icon = Icons.Filled.PhotoLibrary,
        label = "Gallery",
        onClick = { onPinLiveTile(TileKind.LIVE_GALLERY, "Photos", TileSize.WIDE) },
        tag = "pin_live_gallery",
        modifier = Modifier.weight(1f),
      )
      QuickPinTileButton(
        icon = Icons.Filled.Schedule,
        label = "Clock",
        onClick = { onPinLiveTile(TileKind.CLOCK_CALENDAR, "Clock & Date", TileSize.MEDIUM) },
        tag = "pin_live_clock",
        modifier = Modifier.weight(1f),
      )
      QuickPinTileButton(
        icon = Icons.Filled.Storage,
        label = "Device",
        onClick = { onPinLiveTile(TileKind.SYSTEM_STATS, "Device", TileSize.MEDIUM) },
        tag = "pin_live_stats",
        modifier = Modifier.weight(1f),
      )
    }

    Spacer(modifier = Modifier.height(22.dp))

    // 3rd-Party Icon Packs
    SectionTitle("icon pack")
    IconPackOptionRow(
      label = "system default icons",
      subtitle = "Use original full-color app icons",
      iconDrawable = null,
      selected = preferences.selectedIconPackPackage == null,
      onClick = { onSelectIconPack(null) },
      tag = "icon_pack_default",
    )
    availableIconPacks.forEach { pack ->
      Spacer(modifier = Modifier.height(8.dp))
      IconPackOptionRow(
        label = pack.label,
        subtitle = pack.packageName,
        iconDrawable = pack.icon,
        selected = preferences.selectedIconPackPackage == pack.packageName,
        onClick = { onSelectIconPack(pack.packageName) },
        tag = "icon_pack_${pack.packageName}",
      )
    }
    if (availableIconPacks.isEmpty()) {
      Text(
        text = "No 3rd-party icon packs detected yet. Install any Nova or ADW-compatible icon pack to use custom icons here.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 8.dp),
      )
    }

    Spacer(modifier = Modifier.height(22.dp))

    // System Integrations
    SectionTitle("system & live updates")
    SettingsActionCard(
      icon = Icons.Filled.NotificationsActive,
      title = "live badges & music cover art",
      subtitle = if (isNotificationAccessEnabled) {
        "Active — unread counts and live Spotify/YouTube Music album art enabled"
      } else {
        "Tap to grant Notification Access for badges and live album art"
      },
      onClick = onOpenNotificationSettings,
      tag = "settings_notification_access_button",
    )

    Spacer(modifier = Modifier.height(10.dp))

    SettingsActionCard(
      icon = Icons.Filled.PhotoLibrary,
      title = "live gallery photos",
      subtitle = "Add your own photos or set a pinned live tile preview",
      onClick = onOpenGalleryViewer,
      tag = "settings_gallery_photos_button",
    )

    Spacer(modifier = Modifier.height(10.dp))

    SettingsActionCard(
      icon = Icons.Filled.Home,
      title = "default home launcher",
      subtitle = if (isDefaultLauncher) {
        "Active — MetroTile is your default Home screen"
      } else {
        "Tap to set MetroTile as your device Home screen"
      },
      onClick = onOpenDefaultLauncherSettings,
      tag = "settings_default_home_button",
    )

    Spacer(modifier = Modifier.height(10.dp))

    SettingsActionCard(
      icon = Icons.Filled.Slideshow,
      title = "welcome tour",
      subtitle = "Replay the MetroTile setup & theme walkthrough",
      onClick = onReplayOnboarding,
      tag = "settings_replay_onboarding_button",
    )

    Spacer(modifier = Modifier.height(10.dp))

    SettingsActionCard(
      icon = Icons.Filled.Refresh,
      title = "reset start layout",
      subtitle = "Restore default Windows Phone 8.1 mosaic",
      onClick = onResetLayout,
      tag = "settings_reset_layout_button",
    )

    Spacer(modifier = Modifier.height(24.dp))
  }
}

@Composable
private fun SectionTitle(text: String) {
  Text(
    text = text,
    style = MaterialTheme.typography.titleMedium,
    color = MaterialTheme.colorScheme.primary,
    modifier = Modifier.padding(bottom = 8.dp),
  )
}

@Composable
private fun ThemeChoiceButton(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  tag: String,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .height(48.dp)
      .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
      .border(1.dp, if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outline)
      .clickable(onClick = onClick)
      .testTag(tag),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.titleMedium,
      color = if (selected) MetroPureWhite else MaterialTheme.colorScheme.onSurface,
    )
  }
}

@Composable
private fun QuickPinTileButton(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  onClick: () -> Unit,
  tag: String,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .height(72.dp)
      .background(MaterialTheme.colorScheme.primary)
      .clickable(onClick = onClick)
      .padding(8.dp)
      .testTag(tag),
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = label,
      tint = MetroPureWhite,
      modifier = Modifier.size(22.dp),
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = MetroPureWhite,
    )
  }
}

@Composable
private fun SettingsActionCard(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  subtitle: String,
  onClick: () -> Unit,
  tag: String,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .background(MaterialTheme.colorScheme.surface)
      .border(1.dp, MaterialTheme.colorScheme.outline)
      .clickable(onClick = onClick)
      .padding(14.dp)
      .testTag(tag),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier = Modifier
        .size(44.dp)
        .background(MaterialTheme.colorScheme.primary),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = title,
        tint = MetroPureWhite,
        modifier = Modifier.size(22.dp),
      )
    }
    Spacer(modifier = Modifier.width(14.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun IconPackOptionRow(
  label: String,
  subtitle: String,
  iconDrawable: android.graphics.drawable.Drawable?,
  selected: Boolean,
  onClick: () -> Unit,
  tag: String,
) {
  val iconBitmap = rememberDrawableImageBitmap(iconDrawable, sizePx = 96)
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface)
      .border(
        width = if (selected) 2.dp else 1.dp,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
      )
      .clickable(onClick = onClick)
      .padding(12.dp)
      .testTag(tag),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier = Modifier
        .size(44.dp)
        .background(MaterialTheme.colorScheme.primary),
      contentAlignment = Alignment.Center,
    ) {
      if (iconBitmap != null) {
        Image(
          bitmap = iconBitmap,
          contentDescription = label,
          modifier = Modifier.size(30.dp),
        )
      } else {
        Icon(
          imageVector = Icons.Filled.Apps,
          contentDescription = label,
          tint = MetroPureWhite,
          modifier = Modifier.size(24.dp),
        )
      }
    }
    Spacer(modifier = Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = label,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    if (selected) {
      Icon(
        imageVector = Icons.Filled.Check,
        contentDescription = "Selected",
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(22.dp),
      )
    }
  }
}
