package com.rozin.exifremover.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Crop
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rozin.exifremover.core.ExifField
import com.rozin.exifremover.core.ExifGroup
import com.rozin.exifremover.core.StripLevel
import com.rozin.exifremover.core.StripOptions

/** Read-only view of what a photo carries, with the action floating in a glass bar over it. */
@Composable
fun InspectScreen(
    state: CleanState.Inspecting,
    onBack: () -> Unit,
    onRemoveAll: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val inspection = state.inspection
    val fields = inspection.fields
    val location = fields.firstOrNull { it.label == "Coordinates" }
    val options = state.settings.strip
    val removed = remember(fields, options) { fields.count { !options.keeps(it) } }
    val locationOnly = options.level == StripLevel.LOCATION
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().glassSource(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = top + 68.dp, bottom = bottom + FloatingBarClearance + 24.dp),
        ) {
            item {
                // The photo itself, large: this is the one whose details follow.
                Thumbnail(
                    inspection.source,
                    maxPx = 900,
                    modifier = Modifier
                        .entrance(0)
                        .fillMaxWidth()
                        .height(260.dp)
                        .clip(MaterialTheme.shapes.large)
                        .border(1.dp, Color.White.copy(alpha = if (isGlassDark()) 0.12f else 0.7f), MaterialTheme.shapes.large),
                )
            }

            item {
                Column(Modifier.entrance(1).padding(start = 4.dp, top = 22.dp)) {
                    Text("Photo details", style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        when {
                            fields.isEmpty() -> "No EXIF details found"
                            removed == 0 -> "Nothing here will be removed"
                            removed == 1 -> "1 detail will be removed"
                            else -> "$removed details will be removed"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                }
            }

            if (location != null) {
                item { LocationCallout(location.value, Modifier.entrance(2)) }
            }
            if (fields.isEmpty()) {
                item {
                    GlassNotice(
                        Icons.Outlined.Verified,
                        "Nothing to review. Cleaning still clears any other hidden data.",
                        Modifier.entrance(2).padding(top = 16.dp),
                    )
                }
            }

            items(state.groups.entries.toList(), key = { it.key }) { (group, groupFields) ->
                FieldGroup(group, groupFields, kept = options::keeps)
            }
        }

        StatusBarGlass()
        GlassIconButton(
            Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "Back",
            onClick = onBack,
            floating = true,
            modifier = Modifier.statusBarsPadding().padding(start = 16.dp, top = 12.dp),
        )

        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .fillMaxWidth()
                .glassBar(MaterialTheme.shapes.extraLarge)
                .padding(10.dp),
        ) {
            GlassButton(onClick = onRemoveAll, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (locationOnly) "Remove location" else "Remove all metadata")
            }
            Text(
                if (locationOnly) "Camera details and dates stay. Image quality is untouched." else "Image quality and format stay exactly the same.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 2.dp),
            )
        }
    }
}

@Composable
private fun LocationCallout(value: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val hasCoordinates = '°' in value
    GlassCard(
        modifier.padding(top = 18.dp).fillMaxWidth(),
        tint = colors.tertiary.copy(alpha = if (isGlassDark()) 0.14f else 0.10f),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            GlowOrb(Icons.Rounded.LocationOn, colors.tertiary, size = 44.dp)
            Spacer(Modifier.width(14.dp))
            Column {
                Text(
                    if (hasCoordinates) value else "Location is embedded",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "Anyone you share this photo with can see where it was taken",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}

/** Whether cleaning with these options leaves [field] in the photo. */
internal fun StripOptions.keeps(field: ExifField): Boolean = when (level) {
    StripLevel.LOCATION -> field.group != ExifGroup.LOCATION
    StripLevel.ALL -> (keepDate && field.label == "Taken") || (keepOrientation && field.label == "Orientation")
}

@Composable
private fun FieldGroup(group: ExifGroup, fields: List<ExifField>, kept: (ExifField) -> Boolean) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.padding(top = 26.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(start = 6.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                group.icon(), contentDescription = null,
                tint = if (group == ExifGroup.LOCATION) colors.tertiary else colors.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(group.title.uppercase(), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
        }
        FieldCard(fields, kept)
    }
}

/**
 * Label/value rows in one glass card. Fields that [kept] marks are tagged, so it's clear they stay.
 * With [strikeValues], the card is tinted and every value struck through: these are gone from the photo.
 */
@Composable
internal fun FieldCard(fields: List<ExifField>, kept: (ExifField) -> Boolean = { false }, strikeValues: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    val divider = if (strikeValues) colors.tertiary.copy(alpha = 0.16f) else colors.onSurface.copy(alpha = 0.07f)
    GlassCard(
        Modifier.fillMaxWidth(),
        tint = if (strikeValues) colors.tertiary.copy(alpha = if (isGlassDark()) 0.12f else 0.08f) else Color.Unspecified,
    ) {
        fields.forEachIndexed { index, field ->
            if (index > 0) HorizontalDivider(Modifier.padding(start = 16.dp), color = divider)
            FieldRow(field, kept(field), strikeValues)
        }
    }
}

@Composable
private fun FieldRow(field: ExifField, kept: Boolean, struck: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(Modifier.weight(0.4f)) {
            Text(field.label, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            if (kept) {
                Text(
                    "KEPT",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.primary,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            field.value,
            style = MaterialTheme.typography.bodyMedium.let { if (struck) it.copy(textDecoration = TextDecoration.LineThrough) else it },
            color = if (struck) colors.onSurfaceVariant else colors.onSurface,
            textAlign = TextAlign.End,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(0.6f),
        )
    }
}

private fun ExifGroup.icon(): ImageVector = when (this) {
    ExifGroup.LOCATION -> Icons.Outlined.LocationOn
    ExifGroup.PEOPLE -> Icons.Outlined.Person
    ExifGroup.DEVICE -> Icons.Outlined.PhoneAndroid
    ExifGroup.DATES -> Icons.Outlined.Schedule
    ExifGroup.SETTINGS -> Icons.Outlined.CameraAlt
    ExifGroup.IMAGE -> Icons.Outlined.Crop
}
