package com.rozin.exifremover.ui

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rozin.exifremover.core.LibraryAccess
import com.rozin.exifremover.core.LibraryPhoto
import com.rozin.exifremover.core.SaveMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/** In-app photo grid under a floating glass header: albums, multi-select, then clean the chosen photos. */
@Composable
fun GalleryScreen(
    state: GalleryState,
    saveMode: SaveMode,
    onBack: () -> Unit,
    onAlbum: (String?) -> Unit,
    onToggleLocated: () -> Unit,
    onToggle: (LibraryPhoto) -> Unit,
    onDragSelect: (base: Set<Uri>, range: List<Uri>, select: Boolean) -> Unit,
    onSelectAll: () -> Unit,
    onClear: () -> Unit,
    onAddMore: () -> Unit,
    onClean: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val grid = rememberLazyGridState()
    // The grid scrolls under the header, so its first row starts below wherever the header ends.
    var headerHeight by remember { mutableStateOf(140.dp) }
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(Modifier.fillMaxSize()) {
        when {
            state.loading -> CircularProgressIndicator(
                Modifier.align(Alignment.Center).size(28.dp),
                strokeWidth = 2.dp,
                color = colors.primary,
            )
            state.visible.isEmpty() -> Text(
                when {
                    state.onlyLocated && state.checking -> "Checking photos for a location…"
                    state.onlyLocated -> "No photos with a location here"
                    else -> "No photos here"
                },
                style = MaterialTheme.typography.bodyLarge,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.Center).padding(top = headerHeight / 2),
            )
            else -> LazyVerticalGrid(
                columns = GridCells.Adaptive(104.dp),
                state = grid,
                modifier = Modifier
                    .fillMaxSize()
                    .glassSource()
                    .dragToSelect(grid, state.visible, state.selected, onDragSelect),
                contentPadding = PaddingValues(
                    start = 3.dp, end = 3.dp, top = headerHeight + 6.dp,
                    bottom = bottom + if (state.selected.isNotEmpty()) FloatingBarClearance else 16.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                items(state.visible, key = { it.uri.toString() }) { photo ->
                    PhotoCell(
                        photo,
                        selected = photo.uri in state.selected,
                        enabled = photo.uri in state.selected || !state.atLimit,
                        located = photo.uri in state.located,
                    ) { onToggle(photo) }
                }
            }
        }

        Column(
            Modifier
                .fillMaxWidth()
                .onSizeChanged { headerHeight = with(density) { it.height.toDp() } }
                .glassBar(RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp))
                .statusBarsPadding(),
        ) {
            Row(
                Modifier.padding(start = 14.dp, end = 10.dp, top = 8.dp).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassIconButton(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", onClick = onBack)
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text("Choose photos", style = MaterialTheme.typography.titleLarge)
                    Text(
                        when {
                            state.selected.isEmpty() -> when (saveMode) {
                                SaveMode.COPY -> "Clean copies are saved separately"
                                SaveMode.REPLACE -> "Originals are cleaned in place"
                            }
                            state.atLimit -> "${state.selected.size} selected · limit reached"
                            else -> "${state.selected.size} selected"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
                AnimatedVisibility(state.canSelectMore, enter = fadeIn(), exit = fadeOut()) {
                    // Spell out the cap when it would cut the album short.
                    val everything = state.selectableCount == state.visible.count { it.uri !in state.selected }
                    TextButton(onClick = onSelectAll) {
                        Text(if (everything) "Select all" else "Select ${state.selectableCount}", color = colors.primary)
                    }
                }
                AnimatedVisibility(state.selected.isNotEmpty(), enter = fadeIn(), exit = fadeOut()) {
                    TextButton(onClick = onClear) { Text("Clear", color = colors.onSurfaceVariant) }
                }
            }

            if (state.albums.size > 1 || state.locationAvailable) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (state.locationAvailable) {
                        item(key = "located") {
                            LocationChip(state.locatedInAlbum, state.onlyLocated, state.checking, onToggleLocated)
                        }
                        if (state.albums.size > 1) {
                            item(key = "divider") {
                                Box(Modifier.size(width = 1.dp, height = 20.dp).background(colors.onSurface.copy(alpha = 0.12f)))
                            }
                        }
                    }
                    if (state.albums.size > 1) {
                        item(key = "all") { AlbumChip("All photos", state.photos.size, state.album == null) { onAlbum(null) } }
                        items(state.albums, key = { it.id }) { album ->
                            AlbumChip(album.name, album.count, state.album == album.id) { onAlbum(album.id) }
                        }
                    }
                }
            } else {
                Spacer(Modifier.height(12.dp))
            }

            if (state.access == LibraryAccess.PARTIAL) {
                Row(
                    Modifier
                        .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                        .fillMaxWidth()
                        .glass(MaterialTheme.shapes.small)
                        .padding(start = 14.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.Info, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "Only photos you've allowed are shown",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onAddMore) { Text("Add more", color = colors.primary) }
                }
            }
        }

        AnimatedVisibility(
            state.selected.isNotEmpty(),
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(spring(dampingRatio = 1f, stiffness = 500f)) { it / 2 } + fadeIn(),
            exit = slideOutVertically { it / 2 } + fadeOut(),
        ) {
            GlassButton(
                onClick = onClean,
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 16.dp)
                    .fillMaxWidth(),
            ) {
                val n = state.selected.size
                Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (n == 1) "Clean 1 photo" else "Clean $n photos")
            }
        }
    }
}

@Composable
private fun AlbumChip(name: String, count: Int, active: Boolean, onClick: () -> Unit) {
    Chip(active, onClick) { content ->
        Text(name, style = MaterialTheme.typography.labelLarge, color = content, maxLines = 1)
        Spacer(Modifier.width(6.dp))
        Text("$count", style = MaterialTheme.typography.labelMedium, color = content.copy(alpha = 0.6f))
    }
}

/** Filters the album down to photos that would give away where they were taken. Counts up while photos are checked. */
@Composable
private fun LocationChip(count: Int, active: Boolean, checking: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Chip(active, onClick) { content ->
        Icon(
            Icons.Outlined.LocationOn, contentDescription = null,
            tint = if (active) content else colors.tertiary,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text("With location", style = MaterialTheme.typography.labelLarge, color = content, maxLines = 1)
        Spacer(Modifier.width(6.dp))
        if (checking) {
            CircularProgressIndicator(Modifier.size(12.dp), strokeWidth = 1.5.dp, color = content.copy(alpha = 0.6f))
            Spacer(Modifier.width(4.dp))
        }
        Text("$count", style = MaterialTheme.typography.labelMedium, color = content.copy(alpha = 0.6f))
    }
}

/** Glass capsule; the active one fills with the accent colour. */
@Composable
private fun Chip(active: Boolean, onClick: () -> Unit, content: @Composable RowScope.(Color) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val fill by animateColorAsState(if (active) colors.primary else Color.Transparent, label = "chip")
    val text by animateColorAsState(if (active) colors.onPrimary else colors.onSurface, label = "chipText")
    Row(
        Modifier
            .pressScale(interaction, pressed = 0.92f)
            .glass(CircleShape)
            .background(fill, CircleShape)
            .selectable(selected = active, interactionSource = interaction, indication = ripple(), role = Role.Tab, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        content(text)
    }
}

@Composable
private fun PhotoCell(photo: LibraryPhoto, selected: Boolean, enabled: Boolean, located: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    // Selected photos sink into a rounded tile with a little bounce, letting the backdrop show around them.
    val scale by animateFloatAsState(
        if (selected) 0.86f else 1f,
        spring(dampingRatio = 0.9f, stiffness = 500f),
        label = "scale",
    )
    Box(
        Modifier
            .aspectRatio(1f)
            .clip(MaterialTheme.shapes.extraSmall)
            .background(if (selected) colors.primary.copy(alpha = 0.12f) else Color.Transparent)
            // The long press itself belongs to the grid's drag-select; claiming it here keeps it from also
            // registering as a tap when the finger lifts.
            .combinedClickable(enabled = enabled, onClick = onClick, onLongClick = {}),
    ) {
        Thumbnail(
            photo.uri,
            maxPx = 256,
            modifier = Modifier
                .fillMaxSize()
                .scale(scale)
                .clip(if (selected) MaterialTheme.shapes.small else MaterialTheme.shapes.extraSmall),
        )
        SelectMark(selected, Modifier.align(Alignment.TopEnd).padding(6.dp))
        if (located) LocatedMark(Modifier.align(Alignment.BottomStart).padding(6.dp))
    }
}

@Composable
private fun LocatedMark(modifier: Modifier = Modifier) {
    Box(
        modifier.size(20.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.45f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.LocationOn, contentDescription = "Has location", tint = Color.White, modifier = Modifier.size(12.dp))
    }
}

@Composable
private fun SelectMark(selected: Boolean, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(if (selected) colors.primary else Color.Black.copy(alpha = 0.25f))
            // A surface-coloured ring keeps the check readable on both light and dark photos, in either theme.
            .border(1.5.dp, if (selected) colors.surface else Color.White, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = colors.onPrimary, modifier = Modifier.size(14.dp))
    }
}

/**
 * Long-press a photo, then drag to select every photo between it and the finger, like the system gallery.
 * Starting on a selected photo deselects instead. Dragging near the top or bottom edge scrolls the grid.
 */
@Composable
private fun Modifier.dragToSelect(
    grid: LazyGridState,
    photos: List<LibraryPhoto>,
    selected: Set<Uri>,
    onRange: (base: Set<Uri>, range: List<Uri>, select: Boolean) -> Unit,
): Modifier {
    // The gesture outlives recompositions, so it reads the latest values through these.
    val currentPhotos by rememberUpdatedState(photos)
    val currentSelected by rememberUpdatedState(selected)
    val currentOnRange by rememberUpdatedState(onRange)
    val drag = remember { DragSelection() }
    val edge = with(LocalDensity.current) { AUTO_SCROLL_EDGE.toPx() }

    fun update(position: Offset) {
        drag.position = position
        val index = grid.photoIndexAt(position) ?: return
        if (index == drag.current || drag.anchor !in currentPhotos.indices || index !in currentPhotos.indices) return
        drag.current = index
        val range = currentPhotos.subList(minOf(drag.anchor, index), maxOf(drag.anchor, index) + 1).map { it.uri }
        currentOnRange(drag.base, range, drag.select)
    }

    LaunchedEffect(drag.scrollSpeed) {
        if (drag.scrollSpeed == 0f) return@LaunchedEffect
        while (isActive) {
            grid.scrollBy(drag.scrollSpeed)
            // New photos slide under a finger that isn't moving; pick them up too.
            update(drag.position)
            delay(AUTO_SCROLL_FRAME_MS)
        }
    }

    return pointerInput(grid) {
        detectDragGesturesAfterLongPress(
            onDragStart = { offset ->
                val index = grid.photoIndexAt(offset) ?: return@detectDragGesturesAfterLongPress
                val photo = currentPhotos.getOrNull(index) ?: return@detectDragGesturesAfterLongPress
                drag.anchor = index
                drag.current = -1
                drag.base = currentSelected
                drag.select = photo.uri !in currentSelected
                update(offset)
            },
            onDrag = { change, _ ->
                change.consume()
                val y = change.position.y
                drag.scrollSpeed = when {
                    y > size.height - edge -> (y - (size.height - edge)) / AUTO_SCROLL_DIVISOR
                    y < edge -> -(edge - y) / AUTO_SCROLL_DIVISOR
                    else -> 0f
                }
                update(change.position)
            },
            onDragEnd = { drag.reset() },
            onDragCancel = { drag.reset() },
        )
    }
}

private class DragSelection {
    var anchor = -1
    var current = -1
    var base: Set<Uri> = emptySet()
    var select = true
    var position = Offset.Zero
    var scrollSpeed by mutableFloatStateOf(0f)

    fun reset() {
        anchor = -1
        scrollSpeed = 0f
    }
}

private fun LazyGridState.photoIndexAt(position: Offset): Int? = layoutInfo.visibleItemsInfo.firstOrNull { item ->
    position.x.toInt() in item.offset.x until item.offset.x + item.size.width &&
        position.y.toInt() in item.offset.y until item.offset.y + item.size.height
}?.index

private val AUTO_SCROLL_EDGE = 72.dp
/** Pixels of finger depth into the edge zone per pixel scrolled each frame; larger is gentler. */
private const val AUTO_SCROLL_DIVISOR = 4f
private const val AUTO_SCROLL_FRAME_MS = 16L
