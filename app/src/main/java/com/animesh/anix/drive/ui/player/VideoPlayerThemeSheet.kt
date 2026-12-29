package com.animesh.anix.drive.ui.player

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@Composable
fun VideoPlayerThemeSheet(
    config: VideoPlayerThemeConfig,
    onConfigChange: (VideoPlayerThemeConfig) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dynamicPrimaryArgb = (MaterialTheme.colorScheme.primary.toArgb().toLong() and 0xFFFFFFFFL)
    val effective = remember(config, dynamicPrimaryArgb) {
        config.resolvedEffectiveConfig(dynamicPrimaryArgb)
    }
    val isLockedPreset = config.themePreset != PlayerThemePreset.CUSTOM
    val accent = Color(effective.resolvedAccentArgb)
    val selectedChipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = accent.copy(alpha = 0.28f),
        selectedLabelColor = Color.White,
        containerColor = Color.White.copy(alpha = 0.08f),
        labelColor = Color(0xFFD0D7DE)
    )

    var isDraggingSlider by remember { mutableStateOf(false) }
    val backdropAlpha by animateFloatAsState(
        targetValue = if (isDraggingSlider) 0.08f else 0.55f,
        animationSpec = tween(durationMillis = 150),
        label = "themeSheetBackdropAlpha"
    )
    val sheetContainerAlpha by animateFloatAsState(
        targetValue = if (isDraggingSlider) 0.34f else 0.96f,
        animationSpec = tween(durationMillis = 150),
        label = "themeSheetContainerAlpha"
    )
    val sheetBorderAlpha by animateFloatAsState(
        targetValue = if (isDraggingSlider) 0.24f else 0.12f,
        animationSpec = tween(durationMillis = 150),
        label = "themeSheetBorderAlpha"
    )
    val sheetContentAlpha by animateFloatAsState(
        targetValue = if (isDraggingSlider) 0.65f else 1.0f,
        animationSpec = tween(durationMillis = 150),
        label = "themeSheetContentAlpha"
    )
    val backdropInteraction = remember { MutableInteractionSource() }
    val sheetInteraction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .background(Color.Black.copy(alpha = backdropAlpha))
            .clickable(
                interactionSource = backdropInteraction,
                indication = null,
                onClick = onDismiss
            )
            .testTag("theme_sheet_backdrop"),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            color = Color(0xFF0A0C10).copy(alpha = sheetContainerAlpha),
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            modifier = Modifier
                .widthIn(max = 580.dp)
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    color = Color.White.copy(alpha = sheetBorderAlpha),
                    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                )
                .clickable(
                    interactionSource = sheetInteraction,
                    indication = null,
                    enabled = true,
                    onClick = {}
                )
                .windowInsetsPadding(
                    WindowInsets.navigationBars.union(
                        WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
                    )
                )
                .testTag("player_theme_sheet")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .graphicsLayer { alpha = sheetContentAlpha }
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Palette,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Player Theme & HUD",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 10.dp)
                    )
                    if (!isLockedPreset) {
                        TextButton(
                            onClick = onReset,
                            modifier = Modifier.testTag("theme_reset_button")
                        ) {
                            Text("Reset", color = accent)
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close theme customizer",
                            tint = Color.White
                        )
                    }
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
                Spacer(modifier = Modifier.height(12.dp))

                // 0. Theme Preset Mode Selector (Custom | Theme 1..7)
                SectionHeader("Theme Mode")
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PlayerThemePreset.entries.forEach { preset ->
                        val selected = preset == config.themePreset
                        FilterChip(
                            selected = selected,
                            onClick = { onConfigChange(config.copy(themePreset = preset)) },
                            leadingIcon = if (preset != PlayerThemePreset.CUSTOM) {
                                {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = "Locked preset",
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            } else {
                                {
                                    Icon(
                                        imageVector = Icons.Default.Tune,
                                        contentDescription = "Customizable",
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            },
                            label = {
                                Text(
                                    if (preset == PlayerThemePreset.CUSTOM) {
                                        preset.label
                                    } else {
                                        "${preset.label} • ${preset.title}"
                                    }
                                )
                            },
                            colors = selectedChipColors,
                            modifier = Modifier.testTag("theme_preset_${preset.name}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (isLockedPreset) {
                    LockedPresetSummaryCard(
                        preset = config.themePreset,
                        effective = effective,
                        onSwitchToCustom = {
                            onConfigChange(config.copy(themePreset = PlayerThemePreset.CUSTOM))
                        }
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                } else {
                    // 1. Minimal Material & Aesthetic Accent Color
                    SectionHeader("Accent Color")
                    Spacer(modifier = Modifier.height(8.dp))
                    ColorSwatchRow(
                        selectedColor = config.accentColor,
                        onSelect = { onConfigChange(config.copy(accentColor = it)) },
                        tagPrefix = "theme_accent"
                    )

                    // 1b. Distinct Button Icon Pack
                    Spacer(modifier = Modifier.height(14.dp))
                    SectionHeader("Button Icon Pack")
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PlayerIconStyle.entries.forEach { style ->
                            FilterChip(
                                selected = style == config.iconStyle,
                                onClick = { onConfigChange(config.copy(iconStyle = style)) },
                                label = { Text(style.label) },
                                colors = selectedChipColors,
                                modifier = Modifier.testTag("theme_icon_style_${style.name}")
                            )
                        }
                    }

                    // 2. Seekbar Styles
                    Spacer(modifier = Modifier.height(14.dp))
                    SectionHeader("Seekbar Style")
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PlayerSeekbarStyle.entries.forEach { style ->
                            FilterChip(
                                selected = style == config.seekbarStyle,
                                onClick = { onConfigChange(config.copy(seekbarStyle = style)) },
                                label = { Text(style.label) },
                                colors = selectedChipColors,
                                modifier = Modifier.testTag("theme_seekbar_${style.name}")
                            )
                        }
                    }

                    // 3. Transport Button Style & Size
                    Spacer(modifier = Modifier.height(12.dp))
                    SectionHeader("Transport Button Style")
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PlayerButtonStyle.entries.forEach { style ->
                            FilterChip(
                                selected = style == config.buttonStyle,
                                onClick = { onConfigChange(config.copy(buttonStyle = style)) },
                                label = { Text(style.label) },
                                colors = selectedChipColors,
                                modifier = Modifier.testTag("theme_button_style_${style.name}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    SectionHeader("Button Size")
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PlayerButtonSize.entries.forEach { size ->
                            FilterChip(
                                selected = size == config.buttonSize,
                                onClick = { onConfigChange(config.copy(buttonSize = size)) },
                                label = { Text(size.label) },
                                colors = selectedChipColors,
                                modifier = Modifier.testTag("theme_button_size_${size.name}")
                            )
                        }
                    }

                    // 4. Controls Transparency (0%..100%)
                    Spacer(modifier = Modifier.height(12.dp))
                    SliderLabelRow(
                        label = "Controls Opacity",
                        valueText = "${(config.sanitizedOpacity * 100f).roundToInt()}%",
                        accent = accent
                    )
                    Slider(
                        value = config.sanitizedOpacity,
                        onValueChange = { value ->
                            isDraggingSlider = true
                            onConfigChange(config.copy(controlsOpacity = value.coerceIn(0.0f, 1.0f)))
                        },
                        onValueChangeFinished = { isDraggingSlider = false },
                        valueRange = 0.0f..1.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = accent,
                            inactiveTrackColor = Color.White.copy(alpha = 0.24f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("theme_opacity_slider")
                    )

                    // 5. Separated Bar & Pill Style and Bar & Pill Border
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Spacer(modifier = Modifier.height(12.dp))
                    SectionHeader("Bar & Pill Style")
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PlayerTopBarButtonStyle.entries.forEach { style ->
                            FilterChip(
                                selected = style == config.topBarButtonStyle,
                                onClick = { onConfigChange(config.copy(topBarButtonStyle = style)) },
                                label = { Text(style.label) },
                                colors = selectedChipColors,
                                modifier = Modifier.testTag("theme_bar_style_${style.name}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    SectionHeader("Bar & Pill Border")
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PlayerTopBarBorderStyle.entries.forEach { border ->
                            FilterChip(
                                selected = border == config.topBarBorderStyle,
                                onClick = { onConfigChange(config.copy(topBarBorderStyle = border)) },
                                label = { Text(border.label) },
                                colors = selectedChipColors,
                                modifier = Modifier.testTag("theme_bar_border_${border.name}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    SectionHeader("Top & Bar Icons Color")
                    Spacer(modifier = Modifier.height(6.dp))
                    ColorSwatchRow(
                        selectedColor = config.topBarIconColor,
                        onSelect = { onConfigChange(config.copy(topBarIconColor = it)) },
                        tagPrefix = "theme_topbar_color"
                    )

                    // 6. Volume & Brightness Gesture HUD
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f), modifier = Modifier.padding(top = 12.dp))
                    Spacer(modifier = Modifier.height(12.dp))
                    SectionHeader("Volume & Brightness HUD Style")
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PlayerGestureHudStyle.entries.forEach { style ->
                            FilterChip(
                                selected = style == config.gestureHudStyle,
                                onClick = { onConfigChange(config.copy(gestureHudStyle = style)) },
                                label = { Text(style.label) },
                                colors = selectedChipColors
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    SectionHeader("Brightness Bar Color")
                    Spacer(modifier = Modifier.height(6.dp))
                    ColorSwatchRow(
                        selectedColor = config.brightnessHudColor,
                        onSelect = { onConfigChange(config.copy(brightnessHudColor = it)) },
                        tagPrefix = "theme_brightness_color"
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SectionHeader("Volume Bar Color")
                    Spacer(modifier = Modifier.height(6.dp))
                    ColorSwatchRow(
                        selectedColor = config.volumeHudColor,
                        onSelect = { onConfigChange(config.copy(volumeHudColor = it)) },
                        tagPrefix = "theme_volume_color"
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Always Editable Section Across Custom AND Themes 1–7:
                // Show Button Labels + Full Battery & Clock Overlay Controls
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Show Button Labels",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Icon-only when off; shows text inside bar pills when on",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF9AA0A6)
                        )
                    }
                    Switch(
                        checked = config.showButtonLabels,
                        onCheckedChange = { enabled ->
                            onConfigChange(config.copy(showButtonLabels = enabled))
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = accent
                        ),
                        modifier = Modifier.testTag("theme_show_labels_switch")
                    )
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.08f), modifier = Modifier.padding(top = 12.dp))
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Battery & Time Overlay",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Elapsed/Remaining on left, Clock & Battery on right",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF9AA0A6)
                        )
                    }
                    Switch(
                        checked = config.showBatteryTimeOverlay,
                        onCheckedChange = { enabled ->
                            onConfigChange(config.copy(showBatteryTimeOverlay = enabled))
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = accent
                        ),
                        modifier = Modifier.testTag("theme_battery_overlay_switch")
                    )
                }

                if (config.showBatteryTimeOverlay) {
                    Spacer(modifier = Modifier.height(8.dp))
                    SectionHeader("Overlay Placement")
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OverlayPlacement.entries.forEach { place ->
                            FilterChip(
                                selected = place == config.batteryOverlayPlacement,
                                onClick = { onConfigChange(config.copy(batteryOverlayPlacement = place)) },
                                label = { Text(place.label) },
                                colors = selectedChipColors,
                                modifier = Modifier.testTag("theme_battery_place_${place.name}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    SliderLabelRow(
                        label = "Overlay Text Size",
                        valueText = "${config.sanitizedBatteryOverlayTextSizeSp.roundToInt()}sp",
                        accent = accent
                    )
                    Slider(
                        value = config.sanitizedBatteryOverlayTextSizeSp,
                        onValueChange = { value ->
                            isDraggingSlider = true
                            onConfigChange(config.copy(batteryOverlayTextSizeSp = value.coerceIn(10f, 22f)))
                        },
                        onValueChangeFinished = { isDraggingSlider = false },
                        valueRange = 10f..22f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = accent,
                            inactiveTrackColor = Color.White.copy(alpha = 0.24f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("theme_battery_text_size_slider")
                    )

                    SliderLabelRow(
                        label = "Overlay Opacity",
                        valueText = "${(config.sanitizedBatteryOverlayOpacity * 100f).roundToInt()}%",
                        accent = accent
                    )
                    Slider(
                        value = config.sanitizedBatteryOverlayOpacity,
                        onValueChange = { value ->
                            isDraggingSlider = true
                            onConfigChange(config.copy(batteryOverlayOpacity = value.coerceIn(0.0f, 1.0f)))
                        },
                        onValueChangeFinished = { isDraggingSlider = false },
                        valueRange = 0.0f..1.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = accent,
                            inactiveTrackColor = Color.White.copy(alpha = 0.24f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("theme_battery_opacity_slider")
                    )

                    SliderLabelRow(
                        label = "Overlay Vertical Offset",
                        valueText = "${(config.sanitizedBatteryOverlayPosition * 100f).roundToInt()}%",
                        accent = accent
                    )
                    Slider(
                        value = config.sanitizedBatteryOverlayPosition,
                        onValueChange = { value ->
                            isDraggingSlider = true
                            onConfigChange(config.copy(batteryOverlayPosition = value.coerceIn(-0.10f, 0.50f)))
                        },
                        onValueChangeFinished = { isDraggingSlider = false },
                        valueRange = -0.10f..0.50f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = accent,
                            inactiveTrackColor = Color.White.copy(alpha = 0.24f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("theme_battery_position_slider")
                    )

                    SliderLabelRow(
                        label = "Overlay Left/Right Margin",
                        valueText = "${(config.sanitizedBatteryOverlayHorizontalPadding * 100f).roundToInt()}%",
                        accent = accent
                    )
                    Slider(
                        value = config.sanitizedBatteryOverlayHorizontalPadding,
                        onValueChange = { value ->
                            isDraggingSlider = true
                            onConfigChange(config.copy(batteryOverlayHorizontalPadding = value.coerceIn(0.0f, 0.35f)))
                        },
                        onValueChangeFinished = { isDraggingSlider = false },
                        valueRange = 0.0f..0.35f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = accent,
                            inactiveTrackColor = Color.White.copy(alpha = 0.24f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("theme_battery_horiz_slider")
                    )

                    Spacer(modifier = Modifier.height(4.dp))
                    SectionHeader("Overlay Text Color")
                    Spacer(modifier = Modifier.height(6.dp))
                    ColorSwatchRow(
                        selectedColor = config.batteryOverlayTextColor,
                        onSelect = { onConfigChange(config.copy(batteryOverlayTextColor = it)) },
                        tagPrefix = "theme_battery_color"
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun LockedPresetSummaryCard(
    preset: PlayerThemePreset,
    effective: VideoPlayerThemeConfig,
    onSwitchToCustom: () -> Unit
) {
    val accent = Color(effective.resolvedAccentArgb)
    Surface(
        color = Color(0xFF12161E),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("locked_preset_summary_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${preset.label}: ${preset.title}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Curated theme locked (Overlay & Labels editable below)",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                }
                Surface(
                    color = accent.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Locked",
                            tint = accent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Locked",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = preset.description,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFB0BEC5)
            )

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val previewColors = listOf(
                    Color(effective.resolvedAccentArgb),
                    Color(effective.topBarIconColor.colorArgb),
                    Color(effective.brightnessHudColor.colorArgb),
                    Color(effective.volumeHudColor.colorArgb)
                ).distinct()
                previewColors.forEach { swatchColor ->
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(swatchColor)
                            .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "${effective.iconStyle.label} • ${effective.seekbarStyle.label} • ${effective.topBarButtonStyle.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFD0D7DE)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onSwitchToCustom,
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = if (accent.luminance() > 0.55f) Color.Black else Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("switch_to_custom_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Tune,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Switch to Custom to Edit Full Theme",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = Color(0xFFB0BEC5)
    )
}

@Composable
private fun SliderLabelRow(label: String, valueText: String, accent: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Color(0xFFB0BEC5)
        )
        Text(
            text = valueText,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = accent
        )
    }
}

@Composable
private fun ColorSwatchRow(
    selectedColor: PlayerAccentColor,
    onSelect: (PlayerAccentColor) -> Unit,
    tagPrefix: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PlayerAccentColor.entries.forEach { swatch ->
            val isSelected = swatch == selectedColor
            val swatchColor = Color(swatch.colorArgb)
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(swatchColor)
                    .border(
                        width = if (isSelected) 3.dp else 1.dp,
                        color = if (isSelected) Color.White else Color.White.copy(alpha = 0.25f),
                        shape = CircleShape
                    )
                    .clickable { onSelect(swatch) }
                    .testTag("${tagPrefix}_${swatch.name}"),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = swatch.label,
                        tint = if (swatchColor.luminance() > 0.55f) Color.Black else Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
