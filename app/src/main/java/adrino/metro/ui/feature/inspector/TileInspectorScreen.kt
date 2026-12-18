package adrino.metro.ui.feature.inspector

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import adrino.metro.R
import adrino.metro.domain.model.MetroAccents
import adrino.metro.domain.model.PinnedTile
import adrino.metro.domain.model.TileKind
import adrino.metro.domain.model.TileSize
import adrino.metro.ui.theme.MetroPureWhite

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TileInspectorScreen(
  tile: PinnedTile,
  globalAccentColor: Color,
  hasLiveAlbumArt: Boolean,
  isAlbumArtPinnedAsBackdrop: Boolean,
  onToggleAlbumArtBackdrop: () -> Unit,
  onSave: (
    customLabel: String,
    tileSize: TileSize,
    accentColorHex: Long?,
    useMonochromeIcon: Boolean,
    enableLiveFlip: Boolean,
  ) -> Unit,
  onOpenGalleryEditor: () -> Unit,
  onDismiss: () -> Unit,
) {
  BackHandler(onBack = onDismiss)

  var label by remember(tile.id) { mutableStateOf(tile.customLabel) }
  var selectedSize by remember(tile.id) { mutableStateOf(tile.tileSize) }
  var selectedAccentHex by remember(tile.id) { mutableStateOf(tile.accentColorHex) }
  var useMono by remember(tile.id) { mutableStateOf(tile.useMonochromeIcon) }
  var enableLive by remember(tile.id) { mutableStateOf(tile.enableLiveFlip) }

  val previewColor = selectedAccentHex?.let { Color(it) } ?: globalAccentColor
  val screenBg = if (MaterialTheme.colorScheme.background == Color.Transparent) {
    Color(0xD60A0C12)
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
      .padding(horizontal = 20.dp, vertical = 14.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = stringResource(R.string.customize_tile_title),
        style = MaterialTheme.typography.headlineLarge,
        color = MaterialTheme.colorScheme.onBackground,
      )
      IconButton(
        onClick = onDismiss,
        modifier = Modifier
          .size(48.dp)
          .testTag("inspector_close_button"),
      ) {
        Icon(
          imageVector = Icons.Filled.Close,
          contentDescription = stringResource(R.string.cancel),
          tint = MaterialTheme.colorScheme.onBackground,
        )
      }
    }

    Spacer(modifier = Modifier.height(16.dp))

    val previewW = when (selectedSize) {
      TileSize.SMALL -> 64.dp
      TileSize.MEDIUM -> 112.dp
      TileSize.WIDE -> 208.dp
      TileSize.FULL -> 288.dp
    }
    val previewH = when (selectedSize) {
      TileSize.SMALL -> 64.dp
      TileSize.MEDIUM -> 112.dp
      TileSize.WIDE -> 112.dp
      TileSize.FULL -> 104.dp
    }

    Box(
      modifier = Modifier
        .size(width = previewW, height = previewH)
        .background(previewColor)
        .padding(10.dp)
        .align(Alignment.CenterHorizontally),
    ) {
      Text(
        text = selectedSize.label.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MetroPureWhite.copy(alpha = 0.8f),
        modifier = Modifier.align(Alignment.TopEnd),
      )
      Text(
        text = label.ifBlank { tile.customLabel },
        style = MaterialTheme.typography.titleMedium,
        color = MetroPureWhite,
        modifier = Modifier.align(Alignment.BottomStart),
      )
    }

    Spacer(modifier = Modifier.height(22.dp))

    Text(
      text = "tile label",
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.primary,
    )
    Spacer(modifier = Modifier.height(6.dp))
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(48.dp)
        .border(1.5.dp, MaterialTheme.colorScheme.outline)
        .background(MaterialTheme.colorScheme.surface)
        .padding(horizontal = 12.dp),
      contentAlignment = Alignment.CenterStart,
    ) {
      BasicTextField(
        value = label,
        onValueChange = { label = it },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("inspector_label_input"),
      )
    }

    Spacer(modifier = Modifier.height(20.dp))

    Text(
      text = "tile dimensions",
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.primary,
    )
    Spacer(modifier = Modifier.height(8.dp))
    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      TileSize.entries.chunked(2).forEach { rowSizes ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          rowSizes.forEach { size ->
            val active = size == selectedSize
            Box(
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
                .border(1.dp, if (active) MetroPureWhite else MaterialTheme.colorScheme.outline)
                .clickable { selectedSize = size }
                .testTag("inspector_size_${size.name.lowercase()}"),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "${size.label} (${size.cols}×${size.rows})",
                style = MaterialTheme.typography.labelMedium,
                color = if (active) MetroPureWhite else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
              )
            }
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(20.dp))

    Text(
      text = "tile color",
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.primary,
    )
    Spacer(modifier = Modifier.height(8.dp))

    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(48.dp)
        .background(if (selectedAccentHex == null) globalAccentColor else MaterialTheme.colorScheme.surface)
        .border(
          width = if (selectedAccentHex == null) 2.dp else 1.dp,
          color = if (selectedAccentHex == null) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outline,
        )
        .clickable { selectedAccentHex = null }
        .padding(horizontal = 14.dp)
        .testTag("inspector_color_inherit"),
      contentAlignment = Alignment.CenterStart,
    ) {
      Text(
        text = "Inherit global Metro accent",
        style = MaterialTheme.typography.bodyLarge,
        color = if (selectedAccentHex == null) MetroPureWhite else MaterialTheme.colorScheme.onSurface,
      )
    }

    Spacer(modifier = Modifier.height(10.dp))

    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      MetroAccents.palette.forEach { accent ->
        val isChosen = selectedAccentHex == accent.hex
        Box(
          modifier = Modifier
            .size(48.dp)
            .background(Color(accent.hex))
            .then(
              if (isChosen) Modifier.border(2.5.dp, MetroPureWhite) else Modifier
            )
            .clickable { selectedAccentHex = accent.hex }
            .testTag("inspector_swatch_${accent.name.lowercase()}"),
          contentAlignment = Alignment.Center,
        ) {
          if (isChosen) {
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

    Spacer(modifier = Modifier.height(20.dp))

    if (tile.tileKind == TileKind.APP) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .clickable { useMono = !useMono },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "monochrome metro icon",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = "Desaturate app icon for classic Metro look",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(
          checked = useMono,
          onCheckedChange = { useMono = it },
          modifier = Modifier.testTag("inspector_mono_switch"),
        )
      }
      Spacer(modifier = Modifier.height(10.dp))
    }

    if (tile.tileKind != TileKind.LAUNCHER_SETTINGS) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .clickable { enableLive = !enableLive },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "live tile animations",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = "Flip or cycle real-time tile updates",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(
          checked = enableLive,
          onCheckedChange = { enableLive = it },
          modifier = Modifier.testTag("inspector_live_switch"),
        )
      }
    }

    if (hasLiveAlbumArt) {
      Spacer(modifier = Modifier.height(14.dp))
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .border(1.5.dp, MaterialTheme.colorScheme.primary)
          .background(
            if (isAlbumArtPinnedAsBackdrop) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
          )
          .clickable(onClick = onToggleAlbumArtBackdrop)
          .testTag("inspector_album_art_backdrop_button"),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = if (isAlbumArtPinnedAsBackdrop) "album art wallpaper active • tap to clear"
          else "use live album art as wallpaper",
          style = MaterialTheme.typography.titleMedium,
          color = if (isAlbumArtPinnedAsBackdrop) MetroPureWhite else MaterialTheme.colorScheme.onBackground,
        )
      }
    }

    if (tile.tileKind == TileKind.LIVE_GALLERY) {
      Spacer(modifier = Modifier.height(14.dp))
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .border(1.5.dp, MaterialTheme.colorScheme.primary)
          .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
          .clickable(onClick = onOpenGalleryEditor)
          .testTag("inspector_open_gallery_button"),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "connect gallery folder & live preview",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
      }
    }

    Spacer(modifier = Modifier.height(24.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier
          .weight(1f)
          .height(48.dp)
          .border(1.5.dp, MaterialTheme.colorScheme.outline)
          .clickable(onClick = onDismiss)
          .testTag("inspector_cancel_button"),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = stringResource(R.string.cancel),
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
      }
      Box(
        modifier = Modifier
          .weight(1f)
          .height(48.dp)
          .background(MaterialTheme.colorScheme.primary)
          .clickable {
            onSave(label, selectedSize, selectedAccentHex, useMono, enableLive)
          }
          .testTag("inspector_save_button"),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "save tile",
          style = MaterialTheme.typography.titleMedium,
          color = MetroPureWhite,
        )
      }
    }
  }
}
