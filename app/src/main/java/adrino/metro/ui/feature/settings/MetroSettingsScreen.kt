package adrino.metro.ui.feature.settings

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesomeMosaic
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PushPin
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import adrino.metro.BuildConfig
import adrino.metro.R
import adrino.metro.domain.model.AppUsageMetric
import adrino.metro.domain.model.IconPackInfo
import adrino.metro.domain.model.InstalledApp
import adrino.metro.domain.model.MetroAccents
import adrino.metro.domain.model.MetroThemeMode
import adrino.metro.domain.model.ThemePreferences
import adrino.metro.domain.model.TileKind
import adrino.metro.domain.model.TileSize
import adrino.metro.ui.components.rememberDrawableImageBitmap
import adrino.metro.ui.theme.MetroPureWhite
import adrino.metro.ui.viewmodel.LauncherViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MetroSettingsScreen(
  preferences: ThemePreferences,
  availableIconPacks: List<IconPackInfo>,
  rankedUsageApps: List<AppUsageMetric>,
  appsByPackage: Map<String, InstalledApp>,
  pinnedPackages: Set<String>,
  isNotificationAccessEnabled: Boolean,
  isUsageAccessGranted: Boolean,
  isDefaultLauncher: Boolean,
  onSetThemeMode: (MetroThemeMode) -> Unit,
  onSetAccentColor: (Long) -> Unit,
  onSetTileGapDp: (Int) -> Unit,
  onSetShowSmallLabels: (Boolean) -> Unit,
  onSetUseAlbumArtAsBackdrop: (Boolean) -> Unit,
  onClearPinnedAlbumArt: () -> Unit,
  onSelectIconPack: (String?) -> Unit,
  onPinLiveTile: (TileKind, String, TileSize) -> Unit,
  onPinApp: (InstalledApp, TileSize) -> Unit,
  onApplySmartUsageLayout: () -> Unit,
  onApplySmartLayoutFromDefaults: () -> Unit,
  onLinkGalleryFolder: (String) -> Unit,
  onOpenGalleryApp: () -> Unit,
  onOpenGalleryViewer: () -> Unit,
  onOpenNotificationSettings: () -> Unit,
  onOpenUsageAccessSettings: () -> Unit,
  onOpenDefaultLauncherSettings: () -> Unit,
  onOpenGitHubReference: () -> Unit,
  onReplayOnboarding: () -> Unit,
  onResetLayout: () -> Unit,
  onClose: () -> Unit,
) {
  BackHandler(onBack = onClose)

  val folderPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocumentTree(),
  ) { treeUri ->
    if (treeUri != null) {
      onLinkGalleryFolder(treeUri.toString())
    }
  }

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
      .padding(horizontal = 20.dp, vertical = 20.dp),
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

    Spacer(modifier = Modifier.height(22.dp))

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
        MetroThemeMode.TRANSLUCENT -> "Frosted translucent tiles over blurred gallery backdrop"
      },
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(top = 6.dp),
    )

    Spacer(modifier = Modifier.height(12.dp))

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .height(58.dp)
        .clickable { onSetUseAlbumArtAsBackdrop(!preferences.useAlbumArtAsBackdrop) },
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Filled.Album,
          contentDescription = "Album art wallpaper",
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column {
          Text(
            text = "music album art wallpaper",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = "Use active music cover art as live homescreen backdrop",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      Switch(
        checked = preferences.useAlbumArtAsBackdrop,
        onCheckedChange = onSetUseAlbumArtAsBackdrop,
        modifier = Modifier.testTag("album_art_backdrop_switch"),
      )
    }
    if (!preferences.pinnedAlbumArtPackage.isNullOrBlank()) {
      Box(
        modifier = Modifier
          .padding(top = 4.dp)
          .height(48.dp)
          .border(1.dp, MaterialTheme.colorScheme.outline)
          .clickable(onClick = onClearPinnedAlbumArt)
          .padding(horizontal = 12.dp)
          .testTag("clear_pinned_album_art_button"),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "clear pinned music app wallpaper",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
      }
    }

    Spacer(modifier = Modifier.height(22.dp))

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

    SectionTitle("tile spacing")
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      listOf(4 to "tight", 6 to "classic", 10 to "open").forEach { (gap, label) ->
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
          text = "Display app titles inside 1×1 square tiles",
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

    Spacer(modifier = Modifier.height(22.dp))

    SectionTitle("most used apps & smart layout")
    SettingsActionCard(
      icon = Icons.Filled.Insights,
      title = if (isUsageAccessGranted) "usage insights active" else "enable usage access",
      subtitle = if (isUsageAccessGranted) {
        "Ranking your apps from trailing 7-day screen time and launches"
      } else {
        "Grant Usage Access to rank apps by device usage (currently using MetroTile opens)"
      },
      onClick = onOpenUsageAccessSettings,
      tag = "settings_usage_access_button",
    )

    Spacer(modifier = Modifier.height(10.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier
          .weight(1f)
          .height(48.dp)
          .background(MaterialTheme.colorScheme.primary)
          .clickable(onClick = onApplySmartUsageLayout)
          .padding(horizontal = 10.dp)
          .testTag("settings_smart_arrange_button"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
      ) {
        Icon(
          imageVector = Icons.Filled.AutoAwesomeMosaic,
          contentDescription = "Smart arrange existing tiles",
          tint = MetroPureWhite,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "auto-size tiles",
          style = MaterialTheme.typography.labelMedium,
          color = MetroPureWhite,
          maxLines = 1,
        )
      }
      Row(
        modifier = Modifier
          .weight(1f)
          .height(48.dp)
          .border(1.5.dp, MaterialTheme.colorScheme.primary)
          .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
          .clickable(onClick = onApplySmartLayoutFromDefaults)
          .padding(horizontal = 10.dp)
          .testTag("settings_build_top_mosaic_button"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
      ) {
        Text(
          text = "pin top mosaic",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onBackground,
          maxLines = 1,
        )
      }
    }

    val topMetrics = rankedUsageApps.take(6)
    if (topMetrics.isNotEmpty()) {
      Spacer(modifier = Modifier.height(10.dp))
      topMetrics.forEach { metric ->
        val app = appsByPackage[metric.packageName] ?: return@forEach
        val isPinned = app.packageName in pinnedPackages
        UsageAppRow(
          app = app,
          metric = metric,
          isPinned = isPinned,
          onPin = { onPinApp(app, metric.suggestedSize) },
        )
        Spacer(modifier = Modifier.height(6.dp))
      }
    }

    Spacer(modifier = Modifier.height(18.dp))

    SectionTitle("pin live tiles")
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      QuickPinTileButton(
        icon = Icons.Filled.PhotoLibrary,
        label = "Gallery",
        onClick = { onPinLiveTile(TileKind.LIVE_GALLERY, "Photos", TileSize.FULL) },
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

    SectionTitle("live gallery")
    SettingsActionCard(
      icon = Icons.Filled.FolderOpen,
      title = if (preferences.galleryTreeUri.isNullOrBlank()) "connect gallery folder" else "change gallery folder",
      subtitle = if (preferences.galleryTreeUri.isNullOrBlank()) {
        "Select DCIM/Camera or Pictures to update your Photos tile live"
      } else {
        "Live folder connected — tap to switch to another folder"
      },
      onClick = { folderPickerLauncher.launch(null) },
      tag = "settings_link_gallery_folder_button",
    )
    Spacer(modifier = Modifier.height(8.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      ThemeChoiceButton(
        label = "manage photos",
        selected = false,
        onClick = onOpenGalleryViewer,
        tag = "settings_gallery_photos_button",
        modifier = Modifier.weight(1f),
      )
      ThemeChoiceButton(
        label = "open gallery",
        selected = false,
        onClick = onOpenGalleryApp,
        tag = "settings_open_gallery_app_button",
        modifier = Modifier.weight(1f),
      )
    }

    Spacer(modifier = Modifier.height(22.dp))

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
      subtitle = "Restore default 6-column Windows Phone 8.1 mosaic",
      onClick = onResetLayout,
      tag = "settings_reset_layout_button",
    )

    Spacer(modifier = Modifier.height(24.dp))

    SectionTitle("about & source")
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .background(MaterialTheme.colorScheme.surface)
        .border(1.dp, MaterialTheme.colorScheme.outline)
        .padding(14.dp),
    ) {
      Text(
        text = "MetroTile Launcher",
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = "Version ${BuildConfig.VERSION_NAME} • Windows Phone 8.1 6-column Metro experience",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(12.dp))
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .background(MaterialTheme.colorScheme.primary)
          .clickable(onClick = onOpenGitHubReference)
          .padding(horizontal = 12.dp)
          .testTag("settings_github_link_button"),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Filled.Code,
          contentDescription = "GitHub repository",
          tint = MetroPureWhite,
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "source & reference on github",
            style = MaterialTheme.typography.labelMedium,
            color = MetroPureWhite,
          )
          Text(
            text = LauncherViewModel.GITHUB_REPO_URL,
            style = MaterialTheme.typography.labelSmall,
            color = MetroPureWhite.copy(alpha = 0.88f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Icon(
          imageVector = Icons.Filled.OpenInNew,
          contentDescription = "Open link",
          tint = MetroPureWhite,
          modifier = Modifier.size(18.dp),
        )
      }
    }

    Spacer(modifier = Modifier.height(28.dp))
  }
}

@Composable
private fun UsageAppRow(
  app: InstalledApp,
  metric: AppUsageMetric,
  isPinned: Boolean,
  onPin: () -> Unit,
) {
  val iconBitmap = rememberDrawableImageBitmap(app.icon, sizePx = 96)
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .background(MaterialTheme.colorScheme.surface)
      .border(1.dp, MaterialTheme.colorScheme.outline)
      .padding(10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier = Modifier
        .size(40.dp)
        .background(MaterialTheme.colorScheme.primary),
      contentAlignment = Alignment.Center,
    ) {
      if (iconBitmap != null) {
        Image(
          bitmap = iconBitmap,
          contentDescription = app.label,
          modifier = Modifier.size(28.dp),
        )
      } else {
        Icon(
          imageVector = Icons.Filled.Apps,
          contentDescription = app.label,
          tint = MetroPureWhite,
          modifier = Modifier.size(22.dp),
        )
      }
    }
    Spacer(modifier = Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = app.label,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      val stats = buildString {
        append(metric.tierLabel)
        if (metric.foregroundTimeMs > 0L) {
          append(" • ${metric.formattedForegroundTime}")
        } else if (metric.inAppLaunchCount > 0) {
          append(" • ${metric.inAppLaunchCount} opens")
        }
        append(" • ${metric.suggestedSize.label}")
      }
      Text(
        text = stats,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    Box(
      modifier = Modifier
        .height(48.dp)
        .background(if (isPinned) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary)
        .clickable(enabled = !isPinned, onClick = onPin)
        .padding(horizontal = 12.dp)
        .testTag("usage_pin_${app.packageName}"),
      contentAlignment = Alignment.Center,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Filled.PushPin,
          contentDescription = if (isPinned) "Pinned" else "Pin ${app.label}",
          tint = if (isPinned) MaterialTheme.colorScheme.onSurfaceVariant else MetroPureWhite,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = if (isPinned) "pinned" else "pin",
          style = MaterialTheme.typography.labelMedium,
          color = if (isPinned) MaterialTheme.colorScheme.onSurfaceVariant else MetroPureWhite,
        )
      }
    }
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
      maxLines = 1,
    )
  }
}

@Composable
private fun QuickPinTileButton(
  icon: ImageVector,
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
  icon: ImageVector,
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
