package adrino.metro.ui.feature.allapps

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import adrino.metro.R
import adrino.metro.domain.model.AppCategory
import adrino.metro.domain.model.InstalledApp
import adrino.metro.domain.model.TileSize
import adrino.metro.ui.theme.MetroPureWhite

@Composable
fun CategoryJumpOverlay(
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
fun AlphabetJumpGridOverlay(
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
fun AppActionDialog(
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
                    text = "${size.label.lowercase()} ${size.cols}×${size.rows}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MetroPureWhite,
                    maxLines = 1,
                  )
                }
              }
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
  icon: ImageVector,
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
