package adrino.metro.ui.screens

import android.net.Uri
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
import adrino.metro.model.GalleryPreset
import adrino.metro.ui.components.GallerySlideImage
import adrino.metro.ui.theme.MetroPureWhite
import kotlinx.coroutines.launch

@Composable
fun GalleryViewerScreen(
  presets: List<GalleryPreset>,
  initialIndex: Int,
  pinnedSlideId: String?,
  onPinSlide: (String?) -> Unit,
  onAddCustomPhotos: (List<Uri>) -> Unit,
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
    contract = ActivityResultContracts.PickMultipleVisualMedia(6),
  ) { uris ->
    if (uris.isNotEmpty()) {
      onAddCustomPhotos(uris)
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
    }

    // Top Metro bar
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .statusBarsPadding()
        .padding(horizontal = 12.dp, vertical = 10.dp),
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
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "live gallery",
          style = MaterialTheme.typography.headlineMedium,
          color = MetroPureWhite,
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
          text = "add photos",
          style = MaterialTheme.typography.labelMedium,
          color = MetroPureWhite,
        )
      }
    }

    // Bottom info + pin preview toggle + Metro thumbnail strip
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

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
        }
      }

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
