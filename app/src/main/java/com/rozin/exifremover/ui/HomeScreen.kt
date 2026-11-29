package com.rozin.exifremover.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rozin.exifremover.core.GALLERY_FOLDER
import com.rozin.exifremover.core.SaveMode
import com.rozin.exifremover.core.Settings
import com.rozin.exifremover.core.StripLevel
import com.rozin.exifremover.core.StripOptions
import com.rozin.exifremover.core.ThemeMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    settings: Settings,
    onSettingsChange: (Settings) -> Unit,
    onChoosePhotos: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxSize()
            // Outside the scroll, so the status bar keeps a fixed strip and content clips below it instead of
            // scrolling underneath the (transparent, edge-to-edge) bar.
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Row(Modifier.entrance(0), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Shield, contentDescription = null, tint = colors.onSurface, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("EXIF Remover", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.weight(1f))
            LiquidSegmented(
                segments = listOf(
                    Segment(ThemeMode.SYSTEM, icon = Icons.Outlined.BrightnessAuto, description = "Match device theme"),
                    Segment(ThemeMode.LIGHT, icon = Icons.Outlined.LightMode, description = "Light theme"),
                    Segment(ThemeMode.DARK, icon = Icons.Outlined.DarkMode, description = "Dark theme"),
                ),
                selected = themeMode,
                onSelect = onThemeModeChange,
                modifier = Modifier.width(126.dp),
                height = 40.dp,
                inset = 3.dp,
            )
        }

        Column(Modifier.entrance(1).padding(start = 4.dp, top = 44.dp)) {
            Text("Post the photo,\nnot your location.", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(12.dp))
            Text(
                "Remove GPS, camera details and other hidden data before a photo leaves your phone.",
                style = MaterialTheme.typography.bodyLarge,
                color = colors.onSurfaceVariant,
            )
        }

        Column(Modifier.entrance(2).padding(top = 28.dp)) {
            GlassButton(onClick = onChoosePhotos, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Choose photos")
            }
            Text(
                "One photo to review its details, or several to clean at once.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            )
        }

        Column(Modifier.entrance(3)) {
            SectionHeader("Remove", hint = "switch off to keep")
            RemoveOptions(settings.strip) { onSettingsChange(settings.copy(strip = it)) }
        }

        Column(Modifier.entrance(4)) {
            SectionHeader("Saving")
            LiquidSegmented(
                segments = listOf(
                    Segment(SaveMode.COPY, "Save a copy", Icons.Outlined.ContentCopy),
                    Segment(SaveMode.REPLACE, "Replace", Icons.Outlined.SwapHoriz),
                ),
                selected = settings.saveMode,
                onSelect = { onSettingsChange(settings.copy(saveMode = it)) },
                modifier = Modifier.fillMaxWidth(),
                height = 52.dp,
            )
            AnimatedContent(
                targetState = when {
                    settings.saveMode == SaveMode.COPY -> "The original stays. Clean copies go to Pictures/$GALLERY_FOLDER."
                    settings.trashOriginals -> "Cleaned in place. Android asks before moving originals to Trash."
                    else -> "Cleaned in place. Android asks before each edit."
                },
                transitionSpec = { sequentialFade() using SizeTransform(clip = false) { _, _ -> tween(MOTION_MS) } },
                label = "saveSummary",
            ) { text ->
                Text(
                    text,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp, start = 6.dp, end = 6.dp),
                )
            }
            AnimatedVisibility(
                settings.saveMode == SaveMode.REPLACE,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                GlassCard(Modifier.padding(top = 12.dp).fillMaxWidth()) {
                    SwitchRow(
                        icon = Icons.Outlined.RestoreFromTrash,
                        title = "Keep originals in Trash",
                        subtitle = "Restorable for 30 days. Off overwrites them.",
                        checked = settings.trashOriginals,
                        onChange = { onSettingsChange(settings.copy(trashOriginals = it)) },
                    )
                }
            }
        }

        Column(Modifier.entrance(5)) {
            SectionHeader("Quickest way to post")
            GlassCard(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(start = 8.dp, end = 8.dp, top = 18.dp), verticalAlignment = Alignment.Top) {
                    Step(Icons.Outlined.Image, "Gallery")
                    StepArrow()
                    Step(Icons.Outlined.Share, "Share")
                    StepArrow()
                    Step(Icons.Outlined.Shield, "Strip &\nshare", highlighted = true)
                    StepArrow()
                    Step(Icons.Outlined.Public, "Any app")
                }
                Text(
                    "Share from any gallery app to \"Strip & share\". The share sheet reopens with the clean copy.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 18.dp),
                )
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

/**
 * What cleaning takes out, as switches in one glass card: on means it goes. Location always goes, it's the point of
 * the app. Date and rotation are only separate choices while camera and personal details go too: with those kept,
 * everything but GPS stays anyway.
 */
@Composable
private fun RemoveOptions(options: StripOptions, onChange: (StripOptions) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val everything = options.level == StripLevel.ALL
    // Tapping the locked row explains itself in place of the summary for a moment, instead of a toast.
    var lockedTapped by remember { mutableIntStateOf(0) }
    var showLockedHint by remember { mutableStateOf(false) }
    LaunchedEffect(lockedTapped) {
        if (lockedTapped == 0) return@LaunchedEffect
        showLockedHint = true
        delay(LOCKED_HINT_MS)
        showLockedHint = false
    }
    Column(Modifier.fillMaxWidth()) {
        GlassCard(Modifier.fillMaxWidth()) {
            LockedRow { lockedTapped++ }
            RowDivider()
            SwitchRow(
                icon = Icons.Outlined.PhoneAndroid,
                title = "Camera & personal",
                subtitle = "Device, lens, settings, author",
                checked = everything,
                onChange = { onChange(options.copy(level = if (it) StripLevel.ALL else StripLevel.LOCATION)) },
            )
            // The finer choices unfold from under their parent like a drawer.
            AnimatedVisibility(
                visible = everything,
                enter = expandVertically(tween(MOTION_MS), expandFrom = Alignment.Top) +
                    fadeIn(tween(MOTION_MS / 2, delayMillis = MOTION_MS / 2)),
                exit = fadeOut(tween(MOTION_MS / 2)) +
                    shrinkVertically(tween(MOTION_MS, delayMillis = MOTION_MS / 4), shrinkTowards = Alignment.Top),
            ) {
                Column {
                    RowDivider()
                    SwitchRow(Icons.Outlined.Event, "Date taken", "When the photo was shot", checked = !options.keepDate) {
                        onChange(options.copy(keepDate = !it))
                    }
                    RowDivider()
                    SwitchRow(Icons.Outlined.ScreenRotation, "Rotation", "Which way is up", checked = !options.keepOrientation) {
                        onChange(options.copy(keepOrientation = !it))
                    }
                }
            }
        }
        // Sized to the sentence; when the line count changes the height eases over, and the old text is gone
        // before the new one shows.
        AnimatedContent(
            targetState = if (showLockedHint) "Location is always removed, that's the point of the app." else removeSummary(options),
            transitionSpec = { sequentialFade() using SizeTransform(clip = false) { _, _ -> tween(MOTION_MS) } },
            label = "removeSummary",
        ) { text ->
            Text(
                text,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp, start = 6.dp, end = 6.dp),
            )
        }
    }
}

/** Fades the old content out, then the new one in, so the two never show on top of each other. */
private fun sequentialFade(): ContentTransform {
    val half = MOTION_MS / 2
    return fadeIn(tween(half, delayMillis = half)) togetherWith fadeOut(tween(half))
}

private fun removeSummary(options: StripOptions): String {
    if (options.level == StripLevel.LOCATION) return "Only GPS goes. Camera details, dates and rotation stay."
    val kept = listOfNotNull("date taken".takeIf { options.keepDate }, "rotation".takeIf { options.keepOrientation })
    return if (kept.isEmpty()) {
        "Everything goes, including the date taken and rotation."
    } else {
        "Location, camera and personal details go. The ${kept.joinToString(" and ")} ${if (kept.size == 1) "stays" else "stay"}."
    }
}

/** Location: always on. Tapping gives a small shake and a reject buzz, then [onTap] lets the screen say why. */
@Composable
private fun LockedRow(onTap: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val shake = remember { Animatable(0f) }
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button) {
                haptics.performHapticFeedback(HapticFeedbackType.Reject)
                scope.launch { for (x in SHAKE_STEPS) shake.animateTo(x, tween(SHAKE_STEP_MS)) }
                onTap()
            }
            .semantics { stateDescription = "Always removed" }
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .graphicsLayer { translationX = shake.value * density },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowIcon(Icons.Rounded.LocationOn, colors.tertiary)
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text("Location", style = MaterialTheme.typography.titleSmall)
            Text("GPS coordinates · always removed", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
        Box(Modifier.width(51.dp), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Lock, contentDescription = null, tint = colors.outline, modifier = Modifier.size(16.dp))
        }
    }
}

/** A setting with a switch; the whole row toggles it, which also gives screen readers one control to announce. */
@Composable
private fun SwitchRow(icon: ImageVector, title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(value = checked, interactionSource = null, indication = ripple(), role = Role.Switch) {
                haptics.performHapticFeedback(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                onChange(it)
            }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowIcon(icon, colors.onSurfaceVariant)
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
        LiquidSwitch(checked)
    }
}

/** A plain leading icon, in a fixed slot so titles line up. */
@Composable
private fun RowIcon(icon: ImageVector, tint: Color) {
    Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun RowDivider() {
    HorizontalDivider(Modifier.padding(start = 54.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
}

private const val MOTION_MS = 260
private const val LOCKED_HINT_MS = 2500L
/** Horizontal offsets in dp for the locked row's "no" shake. */
private val SHAKE_STEPS = floatArrayOf(-6f, 6f, -4f, 4f, 0f)
private const val SHAKE_STEP_MS = 45

@Composable
private fun RowScope.Step(icon: ImageVector, label: String, highlighted: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
        val orb = if (highlighted) Modifier.clip(CircleShape).background(colors.primary) else Modifier.glass(CircleShape)
        Box(Modifier.size(40.dp).then(orb), contentAlignment = Alignment.Center) {
            Icon(
                icon, contentDescription = null,
                tint = if (highlighted) colors.onPrimary else colors.onSurfaceVariant,
                modifier = Modifier.size(19.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center,
            color = if (highlighted) colors.onSurface else colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun StepArrow() {
    Icon(
        Icons.AutoMirrored.Rounded.ArrowForward,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.outline,
        modifier = Modifier.padding(top = 14.dp).size(14.dp),
    )
}
