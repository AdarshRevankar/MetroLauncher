package adrino.metro.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import adrino.metro.model.GalleryPreset
import adrino.metro.ui.theme.MetroPureWhite
import kotlinx.coroutines.launch

@Composable
fun GalleryViewerScreen(
  presets: List<GalleryPreset>,
  initialIndex: Int,
  onClose: () -> Unit,
) {
  BackHandler(onBack = onClose)

  val pagerState = rememberPagerState(
    initialPage = initialIndex.coerceIn(0, (presets.size - 1).coerceAtLeast(0)),
    pageCount = { presets.size },
  )
  val scope = rememberCoroutineScope()

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color.Black),
  ) {
    HorizontalPager(
      state = pagerState,
      modifier = Modifier.fillMaxSize(),
    ) { page ->
      val preset = presets[page]
      Box(modifier = Modifier.fillMaxSize()) {
        Image(
          painter = painterResource(id = preset.drawableRes),
          contentDescription = preset.title,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                colors = listOf(
                  Color.Black.copy(alpha = 0.55f),
                  Color.Transparent,
                  Color.Black.copy(alpha = 0.78f),
                )
              )
            )
        )
      }
    }

    // Top Metro bar
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .statusBarsPadding()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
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
        text = "scenic gallery",
        style = MaterialTheme.typography.headlineMedium,
        color = MetroPureWhite,
      )
    }

    // Bottom info + Metro thumbnail strip
    val active = presets.getOrNull(pagerState.currentPage)
    Column(
      modifier = Modifier
        .align(Alignment.BottomStart)
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 20.dp, vertical = 18.dp),
    ) {
      if (active != null) {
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
      }
      Spacer(modifier = Modifier.height(14.dp))
      Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        presets.forEachIndexed { idx, preset ->
          val isCurrent = idx == pagerState.currentPage
          Image(
            painter = painterResource(id = preset.drawableRes),
            contentDescription = preset.title,
            contentScale = ContentScale.Crop,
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
          )
        }
      }
    }
  }
}
