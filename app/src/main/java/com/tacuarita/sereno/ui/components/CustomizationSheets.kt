package com.tacuarita.sereno.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tacuarita.sereno.R
import com.tacuarita.sereno.data.AppItem
import com.tacuarita.sereno.data.IconPackInfo
import com.tacuarita.sereno.data.IconPackManager
import java.util.Locale

@Composable
fun RenameAppDialog(
  app: AppItem,
  onSave: (String) -> Unit,
  onReset: () -> Unit,
  onDismiss: () -> Unit,
) {
  var nameText by remember(app.componentKey) { mutableStateOf(app.label) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    title = {
      Text(
        text = stringResource(R.string.rename_app_title),
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = nameText,
          onValueChange = { nameText = it },
          singleLine = true,
          label = { Text(stringResource(R.string.rename_app_hint)) },
          supportingText = {
            Text(stringResource(R.string.rename_app_default_helper, app.defaultLabel))
          },
          modifier = Modifier
            .fillMaxWidth()
            .testTag("rename_app_input"),
        )
      }
    },
    confirmButton = {
      TextButton(
        onClick = { onSave(nameText.trim()) },
        modifier = Modifier.testTag("rename_app_save"),
      ) {
        Text(
          text = stringResource(R.string.action_save),
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
    },
    dismissButton = {
      Row {
        if (app.hasCustomLabel) {
          TextButton(
            onClick = onReset,
            modifier = Modifier.testTag("rename_app_reset"),
          ) {
            Text(
              text = stringResource(R.string.action_reset),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        TextButton(onClick = onDismiss) {
          Text(
            text = stringResource(R.string.action_cancel),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppIconPickerBottomSheet(
  app: AppItem,
  iconPacks: List<IconPackInfo>,
  iconPackManager: IconPackManager,
  onPickPhoto: () -> Unit,
  onPickPackDrawable: (packPackage: String, drawableName: String) -> Unit,
  onResetIcon: () -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var selectedPackPkg by remember(iconPacks) {
    mutableStateOf(iconPacks.firstOrNull()?.packageName)
  }
  var searchQuery by remember { mutableStateOf("") }
  var drawableNames by remember { mutableStateOf<List<String>>(emptyList()) }
  var isLoadingDrawables by remember { mutableStateOf(false) }

  LaunchedEffect(selectedPackPkg) {
    val pkg = selectedPackPkg ?: run {
      drawableNames = emptyList()
      return@LaunchedEffect
    }
    isLoadingDrawables = true
    drawableNames = iconPackManager.listPackDrawableNames(pkg)
    isLoadingDrawables = false
  }

  val filteredDrawables = remember(drawableNames, searchQuery) {
    val q = searchQuery.trim().lowercase(Locale.getDefault())
    if (q.isEmpty()) drawableNames.take(300)
    else drawableNames.filter { it.lowercase(Locale.getDefault()).contains(q) }.take(300)
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    dragHandle = {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 12.dp, bottom = 10.dp),
        contentAlignment = Alignment.Center,
      ) {
        Box(
          modifier = Modifier
            .size(width = 36.dp, height = 4.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.outline),
        )
      }
    },
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .fillMaxHeight(0.82f)
        .navigationBarsPadding()
        .padding(horizontal = 20.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = stringResource(R.string.app_icon_picker_title),
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )

      Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 54.dp)
              .clickable(onClick = onPickPhoto)
              .padding(horizontal = 16.dp, vertical = 12.dp)
              .testTag("app_icon_pick_photo"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.Image,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = stringResource(R.string.app_icon_choose_photo),
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }

          if (app.hasCustomIcon) {
            HorizontalDivider(
              color = MaterialTheme.colorScheme.outlineVariant,
              modifier = Modifier.padding(horizontal = 16.dp),
            )
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .clickable(onClick = onResetIcon)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag("app_icon_reset_default"),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.Refresh,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
              )
              Text(
                text = stringResource(R.string.app_icon_reset_default),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }
      }

      if (iconPacks.isEmpty()) {
        Text(
          text = stringResource(R.string.app_icon_no_packs),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
        )
      } else {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          iconPacks.forEach { pack ->
            val selected = selectedPackPkg == pack.packageName
            FilterChip(
              selected = selected,
              onClick = { selectedPackPkg = pack.packageName },
              label = { Text(pack.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primary,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
              ),
            )
          }
        }

        // Search inside selected icon pack
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.surfaceContainerHigh,
          modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.Search,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp),
            )
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
              if (searchQuery.isEmpty()) {
                Text(
                  text = stringResource(R.string.app_icon_search_hint),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              BasicTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                  color = MaterialTheme.colorScheme.onSurface,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth(),
              )
            }
            if (searchQuery.isNotEmpty()) {
              IconButton(onClick = { searchQuery = "" }) {
                Icon(
                  imageVector = Icons.Outlined.Close,
                  contentDescription = stringResource(R.string.cd_clear_search),
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }
        }

        if (isLoadingDrawables) {
          Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
              strokeWidth = 2.dp,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.size(28.dp),
            )
          }
        } else {
          val activePkg = selectedPackPkg
          LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 56.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f).fillMaxWidth(),
          ) {
            if (activePkg != null) {
              items(items = filteredDrawables, key = { "$activePkg::$it" }) { drawableName ->
                PackIconPreviewCell(
                  packPackage = activePkg,
                  drawableName = drawableName,
                  iconPackManager = iconPackManager,
                  onClick = { onPickPackDrawable(activePkg, drawableName) },
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PackIconPreviewCell(
  packPackage: String,
  drawableName: String,
  iconPackManager: IconPackManager,
  onClick: () -> Unit,
) {
  var bitmap by remember(packPackage, drawableName) { mutableStateOf<ImageBitmap?>(null) }
  LaunchedEffect(packPackage, drawableName) {
    bitmap = iconPackManager.loadPackDrawable(packPackage, drawableName)
  }

  Box(
    modifier = Modifier
      .size(52.dp)
      .clip(RoundedCornerShape(12.dp))
      .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    val bmp = bitmap
    if (bmp != null) {
      Image(
        bitmap = bmp,
        contentDescription = drawableName,
        contentScale = ContentScale.Fit,
        modifier = Modifier.size(44.dp),
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeAppPickerBottomSheet(
  apps: List<AppItem>,
  iconPackManager: IconPackManager,
  iconCacheVersion: Int,
  onPickApp: (AppItem) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var query by remember { mutableStateOf("") }

  val filtered = remember(apps, query) {
    val q = query.trim().lowercase(Locale.getDefault())
    val visible = apps.filter { !it.isHidden && !it.isSelf }
    if (q.isEmpty()) visible
    else visible.filter {
      it.label.lowercase(Locale.getDefault()).contains(q) ||
        it.defaultLabel.lowercase(Locale.getDefault()).contains(q)
    }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    dragHandle = {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 12.dp, bottom = 10.dp),
        contentAlignment = Alignment.Center,
      ) {
        Box(
          modifier = Modifier
            .size(width = 36.dp, height = 4.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.outline),
        )
      }
    },
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .fillMaxHeight(0.8f)
        .navigationBarsPadding()
        .padding(horizontal = 20.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = stringResource(R.string.home_app_picker_title),
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )

      Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
          .fillMaxWidth()
          .height(56.dp),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Outlined.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
          )
          Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) {
              Text(
                text = stringResource(R.string.search_apps_hint),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            BasicTextField(
              value = query,
              onValueChange = { query = it },
              singleLine = true,
              textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = MaterialTheme.colorScheme.onSurface,
              ),
              cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("home_app_picker_search"),
            )
          }
          if (query.isNotEmpty()) {
            IconButton(onClick = { query = "" }) {
              Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = stringResource(R.string.cd_clear_search),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }
      }

      LazyColumn(
        modifier = Modifier.fillMaxWidth().weight(1f),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        items(items = filtered, key = { it.componentKey }) { app ->
          HomeAppPickerRow(
            app = app,
            iconPackManager = iconPackManager,
            iconCacheVersion = iconCacheVersion,
            onClick = { onPickApp(app) },
          )
        }
      }
    }
  }
}

@Composable
private fun HomeAppPickerRow(
  app: AppItem,
  iconPackManager: IconPackManager,
  iconCacheVersion: Int,
  onClick: () -> Unit,
) {
  var iconBitmap by remember(app.componentKey, iconCacheVersion) {
    mutableStateOf(iconPackManager.getCachedIcon(app.componentName))
  }
  LaunchedEffect(app.componentKey, iconCacheVersion) {
    iconBitmap = iconPackManager.loadIcon(app.componentName)
  }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(min = 56.dp)
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onClick)
      .padding(horizontal = 8.dp, vertical = 8.dp)
      .testTag("home_pick_app_${app.packageName}"),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Box(
      modifier = Modifier.size(40.dp),
      contentAlignment = Alignment.Center,
    ) {
      val bmp = iconBitmap
      if (bmp != null) {
        Image(
          bitmap = bmp,
          contentDescription = app.label,
          contentScale = ContentScale.Fit,
          modifier = Modifier.size(36.dp),
        )
      } else {
        Text(app.sectionKey.toString(), style = MaterialTheme.typography.titleMedium)
      }
    }
    Text(
      text = app.label,
      style = MaterialTheme.typography.bodyLarge,
      color = MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}
