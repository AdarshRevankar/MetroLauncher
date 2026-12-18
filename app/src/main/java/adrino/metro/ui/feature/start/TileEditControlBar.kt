package adrino.metro.ui.feature.start

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import adrino.metro.domain.model.PinnedTile
import adrino.metro.domain.model.TileSize
import adrino.metro.ui.theme.MetroPureWhite

@Composable
fun TileEditControlBar(
  tile: PinnedTile,
  hasLiveAlbumArt: Boolean,
  isAlbumArtPinned: Boolean,
  onToggleAlbumArtBackdrop: () -> Unit,
  onSelectSize: (TileSize) -> Unit,
  onMoveEarlier: () -> Unit,
  onMoveLater: () -> Unit,
  onCustomize: () -> Unit,
  onUnpin: () -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .background(Color(0xF0111318))
      .border(1.dp, MaterialTheme.colorScheme.primary)
      .navigationBarsPadding()
      .padding(horizontal = 16.dp, vertical = 12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = tile.customLabel.lowercase(),
        style = MaterialTheme.typography.titleMedium,
        color = MetroPureWhite,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
          modifier = Modifier
            .size(48.dp)
            .border(1.dp, MetroPureWhite.copy(alpha = 0.4f))
            .clickable(onClick = onMoveEarlier)
            .testTag("edit_bar_move_earlier"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Move tile earlier",
            tint = MetroPureWhite,
            modifier = Modifier.size(18.dp),
          )
        }
        Box(
          modifier = Modifier
            .size(48.dp)
            .border(1.dp, MetroPureWhite.copy(alpha = 0.4f))
            .clickable(onClick = onMoveLater)
            .testTag("edit_bar_move_later"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = "Move tile later",
            tint = MetroPureWhite,
            modifier = Modifier.size(18.dp),
          )
        }
        Box(
          modifier = Modifier
            .size(48.dp)
            .border(1.dp, MetroPureWhite.copy(alpha = 0.4f))
            .clickable(onClick = onCustomize)
            .testTag("edit_bar_customize"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.Edit,
            contentDescription = "Customize tile",
            tint = MetroPureWhite,
            modifier = Modifier.size(18.dp),
          )
        }
        Box(
          modifier = Modifier
            .size(48.dp)
            .background(Color(0xFFA20025))
            .clickable(onClick = onUnpin)
            .testTag("edit_bar_unpin"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.Close,
            contentDescription = "Unpin tile",
            tint = MetroPureWhite,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }

    if (hasLiveAlbumArt) {
      Spacer(modifier = Modifier.height(10.dp))
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .background(if (isAlbumArtPinned) MaterialTheme.colorScheme.primary else Color(0xFF1D212B))
          .border(1.dp, if (isAlbumArtPinned) MetroPureWhite else MaterialTheme.colorScheme.primary)
          .clickable(onClick = onToggleAlbumArtBackdrop)
          .padding(horizontal = 12.dp)
          .testTag("edit_bar_album_art_wallpaper"),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Filled.Album,
          contentDescription = "Use album art as wallpaper",
          tint = MetroPureWhite,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
          text = if (isAlbumArtPinned) "album art wallpaper active • tap to clear" else "use album art as live wallpaper",
          style = MaterialTheme.typography.labelMedium,
          color = MetroPureWhite,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    Spacer(modifier = Modifier.height(10.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      TileSize.entries.forEach { size ->
        val active = tile.tileSize == size
        Column(
          modifier = Modifier
            .weight(1f)
            .height(50.dp)
            .background(if (active) MaterialTheme.colorScheme.primary else Color(0xFF1D212B))
            .border(
              width = if (active) 2.dp else 1.dp,
              color = if (active) MetroPureWhite else MetroPureWhite.copy(alpha = 0.25f),
            )
            .clickable { onSelectSize(size) }
            .testTag("edit_bar_size_${size.name.lowercase()}"),
          verticalArrangement = Arrangement.Center,
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = size.label.lowercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MetroPureWhite,
            maxLines = 1,
          )
          Text(
            text = "${size.cols}×${size.rows}",
            style = MaterialTheme.typography.labelSmall,
            color = MetroPureWhite.copy(alpha = 0.8f),
            maxLines = 1,
          )
        }
      }
    }
  }
}
