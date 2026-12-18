package adrino.metro.ui.feature.allapps

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import adrino.metro.R
import adrino.metro.domain.model.ActiveNotificationSummary
import adrino.metro.domain.model.AllAppsGroupMode
import adrino.metro.domain.model.InstalledApp
import adrino.metro.domain.model.TileSize
import adrino.metro.domain.usecase.GroupAppsUseCase
import adrino.metro.ui.components.metroPressTilt
import adrino.metro.ui.components.rememberDrawableImageBitmap
import adrino.metro.ui.theme.MetroPureWhite
import kotlinx.coroutines.launch

@Composable
fun AllAppsScreen(
  apps: List<InstalledApp>,
  pinnedPackages: Set<String>,
  recentLaunchedPackages: List<String>,
  notificationsByPackage: Map<String, ActiveNotificationSummary>,
  searchQuery: String,
  isJumpGridVisible: Boolean,
  isTranslucentMode: Boolean,
  groupAppsUseCase: GroupAppsUseCase,
  onSearchQueryChange: (String) -> Unit,
  onShowJumpGrid: () -> Unit,
  onHideJumpGrid: () -> Unit,
  onLaunchApp: (InstalledApp, Rect) -> Unit,
  onPinApp: (InstalledApp, TileSize) -> Unit,
  onUnpinApp: (String) -> Unit,
  onOpenAppInfo: (String) -> Unit,
  onUninstallApp: (String) -> Unit,
  onBackToStart: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val listState = rememberLazyListState()
  val coroutineScope = rememberCoroutineScope()
  var selectedAppForMenu by remember { mutableStateOf<InstalledApp?>(null) }
  var groupMode by remember { mutableStateOf(AllAppsGroupMode.ALPHABETICAL) }
  var isCategoryJumpVisible by remember { mutableStateOf(false) }

  val grouped = remember(apps, searchQuery, pinnedPackages, recentLaunchedPackages, notificationsByPackage) {
    groupAppsUseCase(
      apps = apps,
      searchQuery = searchQuery,
      pinnedPackages = pinnedPackages,
      recentLaunchedPackages = recentLaunchedPackages,
      notificationsByPackage = notificationsByPackage,
    )
  }

  BackHandler(enabled = isJumpGridVisible || isCategoryJumpVisible) {
    onHideJumpGrid()
    isCategoryJumpVisible = false
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(if (isTranslucentMode) Color.Transparent else MaterialTheme.colorScheme.background)
      .statusBarsPadding(),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 16.dp),
    ) {
      Spacer(modifier = Modifier.height(28.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .border(2.dp, MaterialTheme.colorScheme.onBackground, CircleShape)
            .clickable(onClick = onBackToStart)
            .testTag("all_apps_back_button"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back to Start",
            tint = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.size(22.dp),
          )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Text(
          text = "all apps",
          style = MaterialTheme.typography.displayMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        AllAppsGroupMode.entries.forEach { mode ->
          val active = groupMode == mode
          Column(
            modifier = Modifier
              .clickable {
                groupMode = mode
                coroutineScope.launch { listState.scrollToItem(0) }
              }
              .padding(vertical = 6.dp)
              .testTag("apps_group_tab_${mode.name.lowercase()}"),
          ) {
            Text(
              text = mode.label,
              style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Light,
              ),
              color = if (active) MaterialTheme.colorScheme.onBackground
              else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
            )
            Spacer(modifier = Modifier.height(3.dp))
            Box(
              modifier = Modifier
                .width(42.dp)
                .height(3.dp)
                .background(if (active) MaterialTheme.colorScheme.primary else Color.Transparent),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .border(1.5.dp, MaterialTheme.colorScheme.outline)
          .background(MaterialTheme.colorScheme.surface)
          .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Filled.Search,
          contentDescription = stringResource(R.string.search_apps_hint),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Box(modifier = Modifier.weight(1f)) {
          if (searchQuery.isEmpty()) {
            Text(
              text = stringResource(R.string.search_apps_hint),
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          BasicTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(
              color = MaterialTheme.colorScheme.onSurface,
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("search_apps_input"),
          )
        }
        if (searchQuery.isNotEmpty()) {
          IconButton(
            onClick = { onSearchQueryChange("") },
            modifier = Modifier.size(48.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = "Clear search",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      val hasItems = when (groupMode) {
        AllAppsGroupMode.ALPHABETICAL -> grouped.alphabeticalGroups.isNotEmpty()
        AllAppsGroupMode.CATEGORIES -> grouped.categoryGroups.isNotEmpty()
        AllAppsGroupMode.START_AND_LIVE -> grouped.startLiveSections.isNotEmpty()
      }

      if (!hasItems) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = if (groupMode == AllAppsGroupMode.START_AND_LIVE && searchQuery.isBlank()) {
              "Launch or pin apps to see live, recent, and Start groups here."
            } else {
              stringResource(R.string.no_apps_found)
            },
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      } else {
        LazyColumn(
          state = listState,
          contentPadding = PaddingValues(bottom = 36.dp),
          modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        ) {
          when (groupMode) {
            AllAppsGroupMode.ALPHABETICAL -> {
              grouped.alphabeticalGroups.forEach { (letter, sectionApps) ->
                item(key = "header_$letter") {
                  Box(
                    modifier = Modifier
                      .padding(top = 12.dp, bottom = 8.dp)
                      .size(48.dp)
                      .background(MaterialTheme.colorScheme.primary)
                      .clickable(onClick = onShowJumpGrid)
                      .testTag("jump_letter_$letter"),
                    contentAlignment = Alignment.BottomStart,
                  ) {
                    Text(
                      text = letter.toString(),
                      style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Light),
                      color = MetroPureWhite,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                  }
                }
                items(
                  items = sectionApps,
                  key = { "az_${it.packageName}/${it.activityName}" },
                ) { app ->
                  AllAppsRow(
                    app = app,
                    isPinned = app.packageName in pinnedPackages,
                    notification = notificationsByPackage[app.packageName],
                    isTranslucentMode = isTranslucentMode,
                    onTap = { bounds -> onLaunchApp(app, bounds) },
                    onLongPressOrMenu = { selectedAppForMenu = app },
                  )
                }
              }
            }

            AllAppsGroupMode.CATEGORIES -> {
              grouped.categoryGroups.forEach { (category, sectionApps) ->
                item(key = "cat_header_${category.name}") {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(top = 12.dp, bottom = 8.dp)
                      .height(48.dp)
                      .background(MaterialTheme.colorScheme.primary)
                      .clickable { isCategoryJumpVisible = true }
                      .padding(horizontal = 12.dp)
                      .testTag("category_header_${category.name.lowercase()}"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = category.label,
                      style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Light),
                      color = MetroPureWhite,
                    )
                    Text(
                      text = "${sectionApps.size}",
                      style = MaterialTheme.typography.titleMedium,
                      color = MetroPureWhite.copy(alpha = 0.85f),
                    )
                  }
                }
                items(
                  items = sectionApps,
                  key = { "cat_${category.name}_${it.packageName}/${it.activityName}" },
                ) { app ->
                  AllAppsRow(
                    app = app,
                    isPinned = app.packageName in pinnedPackages,
                    notification = notificationsByPackage[app.packageName],
                    isTranslucentMode = isTranslucentMode,
                    onTap = { bounds -> onLaunchApp(app, bounds) },
                    onLongPressOrMenu = { selectedAppForMenu = app },
                  )
                }
              }
            }

            AllAppsGroupMode.START_AND_LIVE -> {
              grouped.startLiveSections.forEach { (sectionTitle, sectionApps) ->
                item(key = "live_header_$sectionTitle") {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(top = 12.dp, bottom = 8.dp)
                      .height(44.dp)
                      .background(MaterialTheme.colorScheme.primary)
                      .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = sectionTitle,
                      style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Light),
                      color = MetroPureWhite,
                    )
                    Text(
                      text = "${sectionApps.size}",
                      style = MaterialTheme.typography.titleMedium,
                      color = MetroPureWhite.copy(alpha = 0.85f),
                    )
                  }
                }
                items(
                  items = sectionApps,
                  key = { "live_${sectionTitle}_${it.packageName}/${it.activityName}" },
                ) { app ->
                  AllAppsRow(
                    app = app,
                    isPinned = app.packageName in pinnedPackages,
                    notification = notificationsByPackage[app.packageName],
                    isTranslucentMode = isTranslucentMode,
                    onTap = { bounds -> onLaunchApp(app, bounds) },
                    onLongPressOrMenu = { selectedAppForMenu = app },
                  )
                }
              }
            }
          }
        }
      }
    }

    AnimatedVisibility(
      visible = isJumpGridVisible,
      enter = fadeIn(tween(200)) + scaleIn(initialScale = 1.08f, animationSpec = tween(220)),
      exit = fadeOut(tween(160)) + scaleOut(targetScale = 1.05f, animationSpec = tween(160)),
    ) {
      AlphabetJumpGridOverlay(
        availableLetters = grouped.sectionIndexMap.keys,
        onSelectLetter = { chosen ->
          onHideJumpGrid()
          val targetIdx = grouped.sectionIndexMap[chosen]
          if (targetIdx != null) {
            coroutineScope.launch { listState.animateScrollToItem(targetIdx) }
          }
        },
        onDismiss = onHideJumpGrid,
      )
    }

    AnimatedVisibility(
      visible = isCategoryJumpVisible,
      enter = fadeIn(tween(200)) + scaleIn(initialScale = 1.06f, animationSpec = tween(220)),
      exit = fadeOut(tween(160)) + scaleOut(targetScale = 1.04f, animationSpec = tween(160)),
    ) {
      CategoryJumpOverlay(
        categories = grouped.categoryGroups.mapValues { it.value.size },
        onSelectCategory = { cat ->
          isCategoryJumpVisible = false
          val targetIdx = grouped.categoryIndexMap[cat]
          if (targetIdx != null) {
            coroutineScope.launch { listState.animateScrollToItem(targetIdx) }
          }
        },
        onDismiss = { isCategoryJumpVisible = false },
      )
    }

    selectedAppForMenu?.let { app ->
      AppActionDialog(
        app = app,
        isPinned = app.packageName in pinnedPackages,
        onDismiss = { selectedAppForMenu = null },
        onPinWithSize = { size ->
          onPinApp(app, size)
          selectedAppForMenu = null
        },
        onUnpin = {
          onUnpinApp(app.packageName)
          selectedAppForMenu = null
        },
        onOpenInfo = {
          onOpenAppInfo(app.packageName)
          selectedAppForMenu = null
        },
        onUninstall = {
          onUninstallApp(app.packageName)
          selectedAppForMenu = null
        },
      )
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AllAppsRow(
  app: InstalledApp,
  isPinned: Boolean,
  notification: ActiveNotificationSummary?,
  isTranslucentMode: Boolean,
  onTap: (Rect) -> Unit,
  onLongPressOrMenu: () -> Unit,
) {
  val iconBitmap = rememberDrawableImageBitmap(app.icon, sizePx = 96)
  var iconBounds by remember { mutableStateOf(Rect.Zero) }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .height(60.dp)
      .metroPressTilt()
      .combinedClickable(
        onClick = { onTap(iconBounds) },
        onLongClick = onLongPressOrMenu,
      )
      .padding(vertical = 6.dp)
      .testTag("app_row_${app.packageName}"),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    val boxColor = if (isTranslucentMode) {
      MaterialTheme.colorScheme.primary.copy(alpha = 0.68f)
    } else {
      MaterialTheme.colorScheme.primary
    }
    Box(
      modifier = Modifier
        .size(46.dp)
        .onGloballyPositioned { coords -> iconBounds = coords.boundsInRoot() }
        .background(boxColor)
        .then(
          if (isTranslucentMode) Modifier.border(1.dp, Color.White.copy(alpha = 0.24f))
          else Modifier
        ),
      contentAlignment = Alignment.Center,
    ) {
      if (iconBitmap != null) {
        Image(
          bitmap = iconBitmap,
          contentDescription = app.label,
          modifier = Modifier.size(32.dp),
        )
      } else {
        Icon(
          imageVector = Icons.Filled.Apps,
          contentDescription = app.label,
          tint = MetroPureWhite,
          modifier = Modifier.size(26.dp),
        )
      }
    }

    Spacer(modifier = Modifier.width(14.dp))

    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = app.label,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onBackground,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      val media = notification?.mediaPlayback
      val hasMeta = isPinned || media != null || (notification != null && notification.count > 0)
      if (hasMeta) {
        val meta = buildString {
          if (media != null) {
            append(if (media.isPlaying) "playing • ${media.trackTitle}" else "paused • ${media.trackTitle}")
          } else {
            if (isPinned) append("pinned")
            if (notification != null && notification.count > 0) {
              if (isNotEmpty()) append(" • ")
              append("${notification.count} new")
            }
          }
        }
        Text(
          text = meta,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    IconButton(
      onClick = onLongPressOrMenu,
      modifier = Modifier
        .size(48.dp)
        .testTag("app_menu_${app.packageName}"),
    ) {
      Icon(
        imageVector = Icons.Filled.MoreHoriz,
        contentDescription = "Options for ${app.label}",
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
