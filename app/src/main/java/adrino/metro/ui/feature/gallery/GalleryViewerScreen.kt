package adrino.metro.ui.feature.gallery

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import adrino.metro.domain.model.GalleryPreset
import adrino.metro.ui.components.GallerySlideImage
import adrino.metro.ui.theme.MetroPureWhite
import kotlinx.coroutines.launch

@Composable
fun GalleryViewerScreen(
  presets: List<GalleryPreset>,
  initialIndex: Int,
  pinnedSlideId: String?,
  linkedFolderUri: String?,
  onPinSlide: (String?) -> Unit,
  onLinkGalleryFolder: (String) -> Unit,
  onUnlinkGalleryFolder: () -> Unit,
  onOpenGalleryApp: () -> Unit,
  onAddCustomPhotos: (List<String>) -> Unit,
  onRemoveCustomPhoto: (String) -> Unit,
  onClose: () -> Unit,
) {
  BackHandler(onBack = onClose)

  val pagerState = rememberPagerState(
    initialPage = initialIndex.coerceIn(0, (presets.size - 1).coerceAtLeast(0)),
    pageCount = { presets.size.coerceAtLeast(1) },
  )
  val scope = rememberCoroutineScope()

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickMultipleVisualMedia(12),
  ) { uris ->
    if (uris.isNotEmpty()) {
      onAddCustomPhotos(uris.map { it.toString() })
    }
  }

  val folderPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocumentTree(),
  ) { treeUri ->
    if (treeUri != null) {
      onLinkGalleryFolder(treeUri.toString())
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color.Black),
  ) {
    if (presets.isNotEmpty()) {
      HorizontalPager(
        state = pagerState,
        modifier = Modifier.fillMaxSize(),
      ) { page ->
        val preset = presets[page.coerceIn(0, presets.lastIndex)]
        Box(modifier = Modifier.fillMaxSize()) {
          GallerySlideImage(
            preset = preset,
            contentDescription = preset.title,
            modifier = Modifier.fillMaxSize(),
          )
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(
                Brush.verticalGradient(
                  colors = listOf(
                    Color.Black.copy(alpha = 0.62f),
                    Color.Transparent,
                    Color.Black.copy(alpha = 0.84f),
                  )
                )
              )
          )
        }
      }
    } else {
      // Clean empty state when no real gallery folder or photos are connected
      Column(
        modifier = Modifier
          .align(Alignment.Center)
          .fillMaxWidth()
          .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Icon(
          imageVector = Icons.Filled.PhotoLibrary,
          contentDescription = "No photos connected",
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(64.dp),
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
          text = "no gallery photos yet",
          style = MaterialTheme.typography.headlineLarge,
          color = MetroPureWhite,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = "Connect your DCIM or Pictures folder so your Start tile updates live with real photos — or pick favorites directly.",
          style = MaterialTheme.typography.bodyLarge,
          color = MetroPureWhite.copy(alpha = 0.78f),
        )
        Spacer(modifier = Modifier.height(24.dp))
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .background(MaterialTheme.colorScheme.primary)
            .clickable { folderPickerLauncher.launch(null) }
            .padding(horizontal = 16.dp)
            .testTag("gallery_empty_link_folder_button"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.FolderOpen,
            contentDescription = "Link gallery folder",
            tint = MetroPureWhite,
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(10.dp))
          Text(
            text = "connect gallery folder (live)",
            style = MaterialTheme.typography.titleMedium,
            color = MetroPureWhite,
          )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .border(1.5.dp, MetroPureWhite.copy(alpha = 0.55f))
              .clickable {
                photoPickerLauncher.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
              }
              .padding(horizontal = 10.dp)
              .testTag("gallery_empty_pick_photos_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.AddPhotoAlternate,
              contentDescription = "Pick photos",
              tint = MetroPureWhite,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "pick photos",
              style = MaterialTheme.typography.labelMedium,
              color = MetroPureWhite,
            )
          }
          Row(
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .border(1.5.dp, MetroPureWhite.copy(alpha = 0.55f))
              .clickable(onClick = onOpenGalleryApp)
              .padding(horizontal = 10.dp)
              .testTag("gallery_empty_open_app_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.OpenInNew,
              contentDescription = "Open gallery app",
              tint = MetroPureWhite,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "open gallery",
              style = MaterialTheme.typography.labelMedium,
              color = MetroPureWhite,
            )
          }
        }
      }
    }

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .statusBarsPadding()
        .padding(horizontal = 12.dp, vertical = 14.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
          onClick = onClose,
          modifier = Modifier
            .size(48.dp)
            .testTag("gallery_close_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back",
            tint = MetroPureWhite,
          )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = "live gallery",
          style = MaterialTheme.typography.headlineMedium,
          color = MetroPureWhite,
        )
      }

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
          modifier = Modifier
            .size(48.dp)
            .background(Color.Black.copy(alpha = 0.55f))
            .border(1.dp, MetroPureWhite.copy(alpha = 0.45f))
            .clickable { folderPickerLauncher.launch(null) }
            .testTag("gallery_link_folder_button"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.FolderOpen,
            contentDescription = "Connect live gallery folder",
            tint = MetroPureWhite,
            modifier = Modifier.size(20.dp),
          )
        }
        Row(
          modifier = Modifier
            .height(48.dp)
            .background(MaterialTheme.colorScheme.primary)
            .clickable {
              photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
              )
            }
            .padding(horizontal = 12.dp)
            .testTag("gallery_add_photos_button"),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Filled.AddPhotoAlternate,
            contentDescription = "Add photos",
            tint = MetroPureWhite,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "add",
            style = MaterialTheme.typography.labelMedium,
            color = MetroPureWhite,
          )
        }
      }
    }

    val active = presets.getOrNull(pagerState.currentPage)
    Column(
      modifier = Modifier
        .align(Alignment.BottomStart)
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 20.dp, vertical = 18.dp),
    ) {
      if (active != null) {
        val isPinned = pinnedSlideId == active.id
        Text(
          text = active.title,
          style = MaterialTheme.typography.displayMedium,
          color = MetroPureWhite,
        )
        Text(
          text = "${active.location} • ${pagerState.currentPage + 1} of ${presets.size}",
          style = MaterialTheme.typography.bodyLarge,
          color = MetroPureWhite.copy(alpha = 0.85f),
        )
        Spacer(modifier = Modifier.height(10.dp))

        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier
              .height(48.dp)
              .background(if (isPinned) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.6f))
              .border(1.dp, if (isPinned) MetroPureWhite else MetroPureWhite.copy(alpha = 0.45f))
              .clickable {
                onPinSlide(if (isPinned) null else active.id)
              }
              .padding(horizontal = 14.dp)
              .testTag("gallery_pin_preview_button"),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Filled.PushPin,
              contentDescription = if (isPinned) "Unpin photo from live tile" else "Pin photo to live tile",
              tint = MetroPureWhite,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = if (isPinned) "pinned to live tile" else "set as live preview",
              style = MaterialTheme.typography.labelMedium,
              color = MetroPureWhite,
            )
          }

          if (pinnedSlideId != null && !isPinned) {
            Box(
              modifier = Modifier
                .height(48.dp)
                .border(1.dp, MetroPureWhite.copy(alpha = 0.45f))
                .clickable { onPinSlide(null) }
                .padding(horizontal = 12.dp)
                .testTag("gallery_auto_cycle_button"),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "auto-cycle",
                style = MaterialTheme.typography.labelMedium,
                color = MetroPureWhite,
              )
            }
          }

          Box(
            modifier = Modifier
              .height(48.dp)
              .border(1.dp, MetroPureWhite.copy(alpha = 0.45f))
              .clickable(onClick = onOpenGalleryApp)
              .padding(horizontal = 12.dp)
              .testTag("gallery_open_default_app_button"),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "open gallery",
              style = MaterialTheme.typography.labelMedium,
              color = MetroPureWhite,
            )
          }

          if (!linkedFolderUri.isNullOrBlank()) {
            Box(
              modifier = Modifier
                .height(48.dp)
                .border(1.dp, MetroPureWhite.copy(alpha = 0.45f))
                .clickable(onClick = onUnlinkGalleryFolder)
                .padding(horizontal = 12.dp)
                .testTag("gallery_unlink_folder_button"),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "unlink folder",
                style = MaterialTheme.typography.labelMedium,
                color = MetroPureWhite,
              )
            }
          }
        }
      }

      if (presets.isNotEmpty()) {
        Spacer(modifier = Modifier.height(14.dp))
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          presets.forEachIndexed { idx, preset ->
            val isCurrent = idx == pagerState.currentPage
            Box(
              modifier = Modifier
                .size(64.dp)
                .border(
                  width = if (isCurrent) 2.5.dp else 1.dp,
                  color = if (isCurrent) MaterialTheme.colorScheme.primary else MetroPureWhite.copy(alpha = 0.45f),
                )
                .clickable {
                  scope.launch { pagerState.animateScrollToPage(idx) }
                }
                .testTag("gallery_thumb_$idx"),
            ) {
              GallerySlideImage(
                preset = preset,
                contentDescription = preset.title,
                modifier = Modifier.fillMaxSize(),
              )
              val path = preset.customFilePath
              if (path != null) {
                Box(
                  modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(22.dp)
                    .background(Color.Black.copy(alpha = 0.78f))
                    .clickable { onRemoveCustomPhoto(path) }
                    .testTag("gallery_remove_thumb_$idx"),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Remove custom photo",
                    tint = MetroPureWhite,
                    modifier = Modifier.size(13.dp),
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}
