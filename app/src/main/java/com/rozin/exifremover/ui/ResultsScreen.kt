package com.rozin.exifremover.ui

import android.net.Uri
import android.text.format.Formatter
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rozin.exifremover.core.CleanResult
import com.rozin.exifremover.core.GALLERY_FOLDER
import com.rozin.exifremover.core.SaveMode
import com.rozin.exifremover.core.SaveOutcome
import com.rozin.exifremover.core.StripLevel
import kotlinx.coroutines.launch

@Composable
fun ResultsScreen(
    state: CleanState.Done,
    onClose: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onSaveCopies: () -> Unit,
    onRetry: () -> Unit,
    onOpen: (CleanResult) -> Unit,
    onCloseDetail: () -> Unit,
    onView: (Uri) -> Unit,
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val cleaned = state.cleaned
    val single = state.results.size == 1
    val located = remember(cleaned) { cleaned.count { it.hadLocation } }
    val removedBytes = remember(cleaned) { cleaned.sumOf { it.removedBytes } }
    val options = state.settings.strip
    val locationOnly = options.level == StripLevel.LOCATION
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    state.detail?.let { DetailSheet(it, onDismiss = onCloseDetail, onRetry = onRetry.takeIf { state.saved == null }) }

    Box(Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(100.dp),
            modifier = Modifier.fillMaxSize().glassSource(),
            contentPadding = PaddingValues(
                start = 20.dp, end = 20.dp, top = top + 64.dp,
                bottom = bottom + if (cleaned.isNotEmpty()) FloatingBarClearance else 24.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(Modifier.padding(start = 4.dp)) {
                    SuccessOrb(success = cleaned.isNotEmpty())
                    Spacer(Modifier.height(16.dp))
                    Text(
                        when {
                            cleaned.isEmpty() -> "Nothing cleaned"
                            locationOnly -> "Location removed"
                            else -> "All clean"
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.entrance(1),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        when {
                            cleaned.isEmpty() -> "None of the photos could be cleaned."
                            locationOnly && located > 0 -> "GPS data is gone. Camera details and dates were kept."
                            locationOnly -> "No GPS data found. Camera details and dates were kept."
                            located > 0 -> "Location, camera and personal details have been removed."
                            else -> "Camera and personal details have been removed."
                        } + if (!locationOnly && options.keepDate && cleaned.isNotEmpty()) " The date taken was kept." else "",
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.entrance(2),
                    )
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                GlassCard(Modifier.entrance(3).padding(top = 22.dp).fillMaxWidth()) {
                    // IntrinsicSize.Min gives every column the same height, so the dividers and values line up.
                    Row(Modifier.height(IntrinsicSize.Min).padding(vertical = 18.dp)) {
                        Stat("${cleaned.size}", if (cleaned.size == 1) "Photo" else "Photos", colors.onSurface, Modifier.weight(1f))
                        StatDivider()
                        Stat(
                            "$located", if (located == 1) "Location" else "Locations",
                            if (located > 0) colors.tertiary else colors.onSurface, Modifier.weight(1f),
                        )
                        StatDivider()
                        Stat(Formatter.formatShortFileSize(context, removedBytes), "Data removed", colors.onSurface, Modifier.weight(1f))
                    }
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                AnimatedVisibility(state.saved != null) {
                    state.saved?.let { saved ->
                        GlassNotice(
                            if (saved.trashed) Icons.Rounded.DeleteOutline else Icons.Rounded.Done,
                            saved.describe(),
                            Modifier.padding(top = 12.dp),
                            tone = if (saved.failed > 0) Tone.ERROR else Tone.NEUTRAL,
                            action = saved.first?.let { first ->
                                { TextButton(onClick = { onView(first) }) { Text("View", color = colors.primary) } }
                            },
                        )
                    }
                }
            }
            if (state.consentDenied && state.saved == null) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    GlassNotice(
                        Icons.Rounded.ErrorOutline,
                        "Originals weren't changed. Allow the edit to replace them, or keep them and save copies.",
                        Modifier.padding(top = 12.dp),
                        tone = Tone.ERROR,
                        action = {
                            TextButton(onClick = onSaveCopies, enabled = !state.saving) {
                                Text("Save copies instead", color = colors.primary)
                            }
                        },
                    )
                }
            }
            if (state.failed.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    GlassNotice(
                        Icons.Rounded.ErrorOutline,
                        "${state.failed.size} couldn't be cleaned: ${state.failed.first().reason}",
                        Modifier.padding(top = 12.dp),
                        tone = Tone.ERROR,
                        // Once saved, a retry's new copies would never be saved, so it's only offered before.
                        action = if (state.saved == null) {
                            { RetryButton(state.retrying, onRetry) }
                        } else {
                            null
                        },
                    )
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    if (single) "PHOTO" else "PHOTOS",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(start = 6.dp, top = 22.dp, bottom = 2.dp),
                )
            }
            items(state.results) { result ->
                ResultTile(result, onClick = { onOpen(result) })
            }
        }

        StatusBarGlass()
        GlassIconButton(
            Icons.Rounded.Close,
            contentDescription = "Close",
            onClick = onClose,
            floating = true,
            modifier = Modifier.statusBarsPadding().padding(start = 16.dp, top = 12.dp),
        )

        if (cleaned.isNotEmpty()) {
            Row(
                Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .fillMaxWidth()
                    .glassBar(MaterialTheme.shapes.extraLarge)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                GlassButton(onClick = onShare, prominent = false, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Share")
                }
                // Saving doesn't leave the screen by itself, so Share stays one tap away; "Done" closes it.
                GlassButton(
                    onClick = if (state.saved != null) onClose else onSave,
                    enabled = !state.saving && !state.retrying,
                    modifier = Modifier.weight(1.3f),
                ) {
                    when {
                        state.saving -> CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = colors.onPrimary)
                        state.saved != null -> Text("Done")
                        else -> {
                            val replace = state.settings.saveMode == SaveMode.REPLACE
                            Text(
                                when {
                                    replace && single -> "Replace original"
                                    replace -> "Replace originals"
                                    single -> "Save copy"
                                    else -> "Save copies"
                                },
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** The result's headline mark; settles in softly. */
@Composable
private fun SuccessOrb(success: Boolean) {
    val colors = MaterialTheme.colorScheme
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, spring(dampingRatio = 1f, stiffness = 300f)) }
    GlowOrb(
        if (success) Icons.Rounded.TaskAlt else Icons.Rounded.ErrorOutline,
        if (success) colors.primary else colors.error,
        size = 52.dp,
        modifier = Modifier.graphicsLayer {
            val scale = 0.9f + 0.1f * appear.value
            scaleX = scale
            scaleY = scale
            alpha = appear.value
        },
    )
}

private fun SaveOutcome.describe(): String = buildList {
    if (replaced > 0) {
        add("$replaced original${if (replaced == 1) "" else "s"} replaced" + if (trashed) " (old ones in Trash for 30 days)" else "")
    }
    if (copied > 0) add("$copied saved to Pictures/$GALLERY_FOLDER")
    if (failed > 0) add("$failed failed")
}.joinToString(" · ").ifEmpty { "Nothing was saved" }

@Composable
private fun Stat(value: String, label: String, valueColor: Color, modifier: Modifier = Modifier) {
    Column(modifier.padding(horizontal = 16.dp)) {
        Text(value, style = MaterialTheme.typography.headlineSmall, color = valueColor, maxLines = 1)
        Spacer(Modifier.height(2.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun StatDivider() {
    Box(Modifier.fillMaxHeight().width(1.dp).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)))
}

@Composable
private fun RetryButton(retrying: Boolean, onRetry: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    TextButton(onClick = onRetry, enabled = !retrying) {
        if (retrying) {
            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.primary)
        } else {
            Text("Retry", color = colors.primary)
        }
    }
}

/** What one photo lost and kept, or why it couldn't be cleaned. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DetailSheet(detail: Detail, onDismiss: () -> Unit, onRetry: (() -> Unit)?) {
    val colors = MaterialTheme.colorScheme
    val result = detail.result
    val comparison = detail.comparison
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
    ) {
        LazyColumn(state = list, contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp)) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Same key as the grid tile, so this comes straight from the thumbnail cache.
                    Thumbnail(
                        if (result is CleanResult.Cleaned) result.file else result.source,
                        maxPx = 320,
                        modifier = Modifier
                            .size(68.dp)
                            .clip(MaterialTheme.shapes.small)
                            .border(1.dp, colors.onSurface.copy(alpha = 0.08f), MaterialTheme.shapes.small),
                    )
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(
                            when {
                                result is CleanResult.Failed -> "Couldn't clean this photo"
                                comparison == null -> "Reading details…"
                                comparison.removed.isEmpty() -> "No EXIF details found"
                                comparison.removed.size == 1 -> "1 detail removed"
                                else -> "${comparison.removed.size} details removed"
                            },
                            style = MaterialTheme.typography.titleLarge,
                        )
                        if (result is CleanResult.Cleaned) {
                            Text(
                                Formatter.formatShortFileSize(LocalContext.current, result.removedBytes) + " of metadata removed",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            when {
                result is CleanResult.Failed -> item {
                    GlassNotice(
                        Icons.Rounded.ErrorOutline, result.reason, Modifier.padding(top = 16.dp), tone = Tone.ERROR,
                        action = onRetry?.let { retry -> { RetryButton(retrying = false) { retry(); onDismiss() } } },
                    )
                }
                comparison == null -> item {
                    Box(Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                    }
                }
                else -> {
                    val removed = comparison.removed
                    val kept = comparison.kept
                    // Header, tiles, then each section is a title item followed by its card.
                    val removedAt = 2
                    val keptAt = if (removed.isEmpty()) 2 else 4
                    if (removed.isNotEmpty() || kept.isNotEmpty()) item {
                        Row(Modifier.padding(top = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CountTile(
                                removed.size, "Removed", Icons.Rounded.RemoveCircleOutline,
                                accent = colors.tertiary,
                                modifier = Modifier.weight(1f),
                                onClick = { scope.launch { list.animateScrollToItem(removedAt) }; Unit }.takeIf { removed.isNotEmpty() },
                            )
                            CountTile(
                                kept.size, "Kept", Icons.Rounded.CheckCircleOutline,
                                accent = colors.primary,
                                modifier = Modifier.weight(1f),
                                onClick = { scope.launch { list.animateScrollToItem(keptAt) }; Unit }.takeIf { kept.isNotEmpty() },
                            )
                        }
                    }
                    if (removed.isNotEmpty()) {
                        item {
                            SheetSection(
                                "Removed", removed.size, "Gone from the cleaned copy",
                                Icons.Rounded.RemoveCircleOutline, colors.tertiary,
                            )
                        }
                        item { FieldCard(removed, strikeValues = true) }
                    }
                    if (kept.isNotEmpty()) {
                        item {
                            SheetSection(
                                "Kept", kept.size, "Still in the cleaned copy",
                                Icons.Rounded.CheckCircleOutline, colors.primary,
                            )
                        }
                        item { FieldCard(kept) }
                    }
                    if (comparison.removed.isEmpty() && comparison.kept.isEmpty()) {
                        item {
                            GlassNotice(
                                Icons.Rounded.Done,
                                "Any other hidden blocks (XMP, vendor data) were still cleared.",
                                Modifier.padding(top = 16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Section title with its own icon, colour and count, so Removed and Kept can't be mistaken for each other. */
@Composable
private fun SheetSection(title: String, count: Int, subtitle: String, icon: ImageVector, accent: Color) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(start = 4.dp, top = 28.dp, bottom = 10.dp).semantics(mergeDescendants = true) { heading() },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
        Text(
            "$count",
            style = MaterialTheme.typography.labelLarge,
            color = accent,
            modifier = Modifier.clip(CircleShape).background(accent.copy(alpha = 0.12f)).padding(horizontal = 10.dp, vertical = 2.dp),
        )
    }
}

/** At-a-glance count at the top of the sheet; tapping jumps to that section. */
@Composable
private fun CountTile(
    count: Int,
    label: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)?,
) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier
            .pressScale(interaction)
            .glass(MaterialTheme.shapes.medium, accent.copy(alpha = 0.10f))
            .then(
                if (onClick != null) {
                    Modifier.clickable(interactionSource = interaction, indication = ripple(), role = Role.Button, onClick = onClick)
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(12.dp))
        Column {
            Text("$count", style = MaterialTheme.typography.headlineSmall, color = colors.onSurface)
            Text(label, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun ResultTile(result: CleanResult, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val shape = MaterialTheme.shapes.small
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .pressScale(interaction, pressed = 0.93f)
            .clip(shape)
            .border(1.dp, Color.White.copy(alpha = if (isGlassDark()) 0.10f else 0.6f), shape)
            .clickable(interactionSource = interaction, indication = ripple(), onClick = onClick),
    ) {
        when (result) {
            is CleanResult.Cleaned -> {
                Thumbnail(result.file, maxPx = 320, modifier = Modifier.fillMaxSize())
                Row(
                    Modifier.align(Alignment.TopEnd).padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val scrim = Color.Black.copy(alpha = 0.42f)
                    if (result.reencoded) Pill("JPEG", null, scrim, Color.White)
                    if (result.hadLocation) Pill("", Icons.Rounded.LocationOff, scrim, Color.White)
                }
            }
            is CleanResult.Failed -> Column(
                Modifier.fillMaxSize().glass(shape, colors.error.copy(alpha = 0.10f)).padding(8.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = colors.error, modifier = Modifier.size(22.dp))
                Spacer(Modifier.height(4.dp))
                Text("Failed", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
fun WorkingScreen(done: Int, total: Int, onCancel: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(112.dp), contentAlignment = Alignment.Center) {
            LiquidRing(
                if (total == 0) 0f else done / total.toFloat(),
                Modifier.fillMaxSize(),
                indeterminate = total <= 1,
            )
            if (total > 1) {
                Text("$done/$total", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
            } else {
                Icon(Icons.Rounded.LocationOff, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(26.dp))
            }
        }
        Spacer(Modifier.height(28.dp))
        Text("Removing hidden data…", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            "Location, camera and personal details are being stripped.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(28.dp))
        // Nothing is saved until the results screen, so stopping here leaves every original untouched.
        TextButton(onClick = onCancel) { Text("Cancel", color = colors.onSurface) }
    }
}
