package adrino.metro.ui.screens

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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import adrino.metro.R
import adrino.metro.model.ActiveNotificationSummary
import adrino.metro.model.AppCategory
import adrino.metro.model.InstalledApp
import adrino.metro.model.TileSize
import adrino.metro.ui.components.metroPressTilt
import adrino.metro.ui.components.rememberDrawableImageBitmap
import adrino.metro.ui.theme.MetroPureWhite
import kotlinx.coroutines.launch

enum class AllAppsGroupMode(val label: String) {
  ALPHABETICAL("a-z"),
  CATEGORIES("groups"),
  START_AND_LIVE("pinned"),
}

@Composable
fun AllAppsScreen(
  apps: List<InstalledApp>,
  pinnedPackages: Set<String>,
  recentLaunchedPackages: List<String>,
  notificationsByPackage: Map<String, ActiveNotificationSummary>,
  searchQuery: String,
  isJumpGridVisible: Boolean,
  isTranslucentMode: Boolean,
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

  val filteredApps = remember(apps, searchQuery) {
    val q = searchQuery.trim().lowercase()
    if (q.isEmpty()) apps else apps.filter { it.label.lowercase().contains(q) }
  }

  val alphabeticalGroups = remember(filteredApps) {
    filteredApps.groupBy { it.sectionKey }.toSortedMap(compareBy { if (it == '#') 'z' + 1 else it })
  }

  val categoryGroups = remember(filteredApps) {
    filteredApps
      .groupBy { it.category }
      .toSortedMap(compareBy { it.ordinal })
  }

  val startLiveSections = remember(filteredApps, pinnedPackages, recentLaunchedPackages, notificationsByPackage) {
    val activeLive = filteredApps.filter {
      val notif = notificationsByPackage[it.packageName]
      notif != null && (notif.count > 0 || notif.mediaPlayback != null)
    }
    val recentMap = recentLaunchedPackages.withIndex().associate { it.value to it.index }
    val recentApps = filteredApps
      .filter { it.packageName in recentMap }
      .sortedBy { recentMap[it.packageName] ?: Int.MAX_VALUE }
    val pinnedApps = filteredApps.filter { it.packageName in pinnedPackages }

    buildList {
      if (activeLive.isNotEmpty()) add("live & now playing" to activeLive)
      if (recentApps.isNotEmpty()) add("recently opened" to recentApps)
      if (pinnedApps.isNotEmpty()) add("pinned to start" to pinnedApps)
    }
  }

  val sectionIndexMap = remember(alphabeticalGroups) {
    val map = mutableMapOf<Char, Int>()
    var idx = 0
    alphabeticalGroups.forEach { (letter, sectionApps) ->
      map[letter] = idx
      idx += 1 + sectionApps.size
    }
    map
  }

  val categoryIndexMap = remember(categoryGroups) {
    val map = mutableMapOf<AppCategory, Int>()
    var idx = 0
    categoryGroups.forEach { (cat, sectionApps) ->
      map[cat] = idx
      idx += 1 + sectionApps.size
    }
    map
  }

  BackHandler(enabled = isJumpGridVisible || isCategoryJumpVisible) {
    onHideJumpGrid()
    isCategoryJumpVisible = false
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .statusBarsPadding(),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 16.dp),
    ) {
      Spacer(modifier = Modifier.height(10.dp))

      // Top Header Row: Back Circle + "all apps" title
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

      // Windows Phone Pivot Grouping Strip (a-z | groups | pinned)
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

      // Metro Search Input Bar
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
        AllAppsGroupMode.ALPHABETICAL -> alphabeticalGroups.isNotEmpty()
        AllAppsGroupMode.CATEGORIES -> categoryGroups.isNotEmpty()
        AllAppsGroupMode.START_AND_LIVE -> startLiveSections.isNotEmpty()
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
              alphabeticalGroups.forEach { (letter, sectionApps) ->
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
              categoryGroups.forEach { (category, sectionApps) ->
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
              startLiveSections.forEach { (sectionTitle, sectionApps) ->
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

    // WP 8.1 Alphabetical Jump Grid Overlay
    AnimatedVisibility(
      visible = isJumpGridVisible,
      enter = fadeIn(tween(200)) + scaleIn(initialScale = 1.08f, animationSpec = tween(220)),
      exit = fadeOut(tween(160)) + scaleOut(targetScale = 1.05f, animationSpec = tween(160)),
    ) {
      AlphabetJumpGridOverlay(
        availableLetters = sectionIndexMap.keys,
        onSelectLetter = { chosen ->
          onHideJumpGrid()
          val targetIdx = sectionIndexMap[chosen]
          if (targetIdx != null) {
            coroutineScope.launch { listState.animateScrollToItem(targetIdx) }
          }
        },
        onDismiss = onHideJumpGrid,
      )
    }

    // Category Jump Overlay
    AnimatedVisibility(
      visible = isCategoryJumpVisible,
      enter = fadeIn(tween(200)) + scaleIn(initialScale = 1.06f, animationSpec = tween(220)),
      exit = fadeOut(tween(160)) + scaleOut(targetScale = 1.04f, animationSpec = tween(160)),
    ) {
      CategoryJumpOverlay(
        categories = categoryGroups.mapValues { it.value.size },
        onSelectCategory = { cat ->
          isCategoryJumpVisible = false
          val targetIdx = categoryIndexMap[cat]
          if (targetIdx != null) {
            coroutineScope.launch { listState.animateScrollToItem(targetIdx) }
          }
        },
        onDismiss = { isCategoryJumpVisible = false },
      )
    }

    // Long-press / Menu Dialog for Pinning & App Management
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

@Composable
private fun CategoryJumpOverlay(
  categories: Map<AppCategory, Int>,
  onSelectCategory: (AppCategory) -> Unit,
  onDismiss: () -> Unit,
) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background.copy(alpha = 0.96f))
      .clickable(onClick = onDismiss)
      .statusBarsPadding()
      .navigationBarsPadding()
      .padding(20.dp),
    contentAlignment = Alignment.Center,
  ) {
    LazyVerticalGrid(
      columns = GridCells.Fixed(2),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      items(categories.entries.toList()) { (cat, count) ->
        Column(
          modifier = Modifier
            .height(92.dp)
            .background(MaterialTheme.colorScheme.primary)
            .clickable { onSelectCategory(cat) }
            .padding(12.dp)
            .testTag("jump_category_${cat.name.lowercase()}"),
          verticalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "$count",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Light),
            color = MetroPureWhite.copy(alpha = 0.85f),
          )
          Text(
            text = cat.label,
            style = MaterialTheme.typography.titleMedium,
            color = MetroPureWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@Composable
private fun AlphabetJumpGridOverlay(
  availableLetters: Set<Char>,
  onSelectLetter: (Char) -> Unit,
  onDismiss: () -> Unit,
) {
  val allChars = remember { listOf('#') + ('a'..'z').toList() }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background.copy(alpha = 0.96f))
      .clickable(onClick = onDismiss)
      .statusBarsPadding()
      .navigationBarsPadding()
      .padding(20.dp),
    contentAlignment = Alignment.Center,
  ) {
    LazyVerticalGrid(
      columns = GridCells.Fixed(4),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      items(allChars) { ch ->
        val isAvailable = ch in availableLetters
        Box(
          modifier = Modifier
            .aspectRatio(1f)
            .background(
              if (isAvailable) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            )
            .clickable(enabled = isAvailable) { onSelectLetter(ch) }
            .padding(10.dp)
            .testTag("jump_grid_cell_$ch"),
          contentAlignment = Alignment.BottomStart,
        ) {
          Text(
            text = ch.toString(),
            style = MaterialTheme.typography.headlineLarge.copy(fontSize = 30.sp),
            color = if (isAvailable) MetroPureWhite
            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
          )
        }
      }
    }
  }
}

@Composable
private fun AppActionDialog(
  app: InstalledApp,
  isPinned: Boolean,
  onDismiss: () -> Unit,
  onPinWithSize: (TileSize) -> Unit,
  onUnpin: () -> Unit,
  onOpenInfo: () -> Unit,
  onUninstall: () -> Unit,
) {
  Dialog(onDismissRequest = onDismiss) {
    Surface(
      color = MaterialTheme.colorScheme.surface,
      modifier = Modifier
        .fillMaxWidth()
        .border(1.5.dp, MaterialTheme.colorScheme.primary),
    ) {
      Column(modifier = Modifier.padding(20.dp)) {
        Text(
          text = app.label.lowercase(),
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(14.dp))

        Text(
          text = if (isPinned) "pin another tile size" else stringResource(R.string.pin_to_start),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.height(8.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          TileSize.entries.forEach { size ->
            Box(
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .background(MaterialTheme.colorScheme.primary)
                .clickable { onPinWithSize(size) }
                .testTag("pin_size_${size.name.lowercase()}"),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = size.label.lowercase(),
                style = MaterialTheme.typography.labelMedium,
                color = MetroPureWhite,
              )
            }
          }
        }

        if (isPinned) {
          Spacer(modifier = Modifier.height(10.dp))
          ActionSheetRow(
            icon = Icons.Filled.PushPin,
            label = stringResource(R.string.unpin_from_start),
            onClick = onUnpin,
            tag = "dialog_unpin_app",
          )
        }

        Spacer(modifier = Modifier.height(6.dp))
        ActionSheetRow(
          icon = Icons.Filled.Info,
          label = stringResource(R.string.app_info),
          onClick = onOpenInfo,
          tag = "dialog_app_info",
        )
        ActionSheetRow(
          icon = Icons.Filled.DeleteOutline,
          label = stringResource(R.string.uninstall_app),
          onClick = onUninstall,
          tag = "dialog_uninstall_app",
        )
      }
    }
  }
}

@Composable
private fun ActionSheetRow(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  onClick: () -> Unit,
  tag: String,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .height(48.dp)
      .clickable(onClick = onClick)
      .padding(horizontal = 4.dp)
      .testTag(tag),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = label,
      tint = MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.size(20.dp),
    )
    Spacer(modifier = Modifier.width(12.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.bodyLarge,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}
