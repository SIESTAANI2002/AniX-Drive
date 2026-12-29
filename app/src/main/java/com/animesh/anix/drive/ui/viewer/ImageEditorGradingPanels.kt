package com.animesh.anix.drive.ui.viewer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

enum class WheelScalarControl(val label: String) {
    LUMA("Zone Luma"),
    TEMPERATURE("Temp"),
    TINT("Tint"),
    VIBRANCE("Vibrance")
}

@Composable
internal fun ImageAdjustTabContent(
    snapshot: ImageEditSnapshot,
    activeSubTab: ImageAdjustSubTab,
    activeMetric: ImageAdjustMetric,
    activeCurveChannel: ToneCurveChannel,
    onSubTabChange: (ImageAdjustSubTab) -> Unit,
    onMetricChange: (ImageAdjustMetric) -> Unit,
    onCurveChannelChange: (ToneCurveChannel) -> Unit,
    onLiveAdjustSnapshot: (ImageEditSnapshot) -> Unit,
    onCommitSnapshot: (ImageEditSnapshot) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Sub-tabs row: Basic | Detail & Vintage | Curve
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SubTabPill(
                label = ImageAdjustSubTab.BASIC.label,
                selected = activeSubTab == ImageAdjustSubTab.BASIC,
                hasDot = ImageAdjustMetric.entries.any { !it.isDetailSection && abs(snapshot.adjustments.get(it)) > 0.015f },
                testTagName = "adjust_subtab_basic",
                onClick = { onSubTabChange(ImageAdjustSubTab.BASIC) }
            )
            SubTabPill(
                label = ImageAdjustSubTab.DETAIL_VINTAGE.label,
                selected = activeSubTab == ImageAdjustSubTab.DETAIL_VINTAGE,
                hasDot = ImageAdjustMetric.entries.any { it.isDetailSection && abs(snapshot.adjustments.get(it)) > 0.015f },
                testTagName = "adjust_subtab_detail",
                onClick = { onSubTabChange(ImageAdjustSubTab.DETAIL_VINTAGE) }
            )
            SubTabPill(
                label = ImageAdjustSubTab.CURVE.label,
                selected = activeSubTab == ImageAdjustSubTab.CURVE,
                hasDot = !snapshot.toneCurve.isDefault,
                testTagName = "adjust_subtab_curve",
                onClick = { onSubTabChange(ImageAdjustSubTab.CURVE) }
            )
        }

        when (activeSubTab) {
            ImageAdjustSubTab.BASIC -> {
                val basicMetrics = remember { ImageAdjustMetric.entries.filter { !it.isDetailSection } }
                val currentMetric = if (activeMetric.isDetailSection) ImageAdjustMetric.BRIGHTNESS else activeMetric
                val currentValue = snapshot.adjustments.get(currentMetric)
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${currentMetric.label} ${(currentValue * 100).roundToInt()}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        Surface(
                            color = Color(0xFF8AB4F8).copy(alpha = 0.18f),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    onCommitSnapshot(
                                        snapshot.copy(
                                            adjustments = snapshot.adjustments.copy(
                                                brightness = 0.08f,
                                                contrast = 0.16f,
                                                saturation = 0.18f,
                                                shadows = 0.14f,
                                                sharpness = 0.25f,
                                                clarity = 0.18f
                                            )
                                        )
                                    )
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.AutoAwesome, null, tint = Color(0xFF8AB4F8), modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Auto Enhance", style = MaterialTheme.typography.labelSmall, color = Color(0xFF8AB4F8))
                            }
                        }
                    }
                    Slider(
                        value = currentValue,
                        onValueChange = { v ->
                            onLiveAdjustSnapshot(snapshot.copy(adjustments = snapshot.adjustments.update(currentMetric, v)))
                        },
                        onValueChangeFinished = { onCommitSnapshot(snapshot) },
                        valueRange = currentMetric.minVal..currentMetric.maxVal,
                        colors = studioSliderColors()
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    basicMetrics.forEach { metric ->
                        val selected = currentMetric == metric
                        val modified = abs(snapshot.adjustments.get(metric)) > 0.01f
                        Surface(
                            color = if (selected) Color(0xFF8AB4F8).copy(alpha = 0.24f) else Color.White.copy(alpha = 0.07f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                when {
                                    selected -> Color(0xFF8AB4F8)
                                    modified -> Color(0xFF81C995).copy(alpha = 0.6f)
                                    else -> Color.Transparent
                                }
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { onMetricChange(metric) }
                        ) {
                            Text(
                                text = metric.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) Color(0xFF8AB4F8) else Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            ImageAdjustSubTab.DETAIL_VINTAGE -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        CompactProSlider(
                            label = "Denoise",
                            value = snapshot.adjustments.denoise,
                            sliderTag = "slider_denoise",
                            modifier = Modifier.weight(1f),
                            onLive = { onLiveAdjustSnapshot(snapshot.copy(adjustments = snapshot.adjustments.copy(denoise = it))) },
                            onFinish = { onCommitSnapshot(snapshot) }
                        )
                        CompactProSlider(
                            label = "Vintage",
                            value = snapshot.adjustments.vintage,
                            sliderTag = "slider_vintage",
                            modifier = Modifier.weight(1f),
                            onLive = { onLiveAdjustSnapshot(snapshot.copy(adjustments = snapshot.adjustments.copy(vintage = it))) },
                            onFinish = { onCommitSnapshot(snapshot) }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        CompactProSlider(
                            label = "Clarity",
                            value = snapshot.adjustments.clarity,
                            sliderTag = "slider_clarity",
                            modifier = Modifier.weight(1f),
                            onLive = { onLiveAdjustSnapshot(snapshot.copy(adjustments = snapshot.adjustments.copy(clarity = it))) },
                            onFinish = { onCommitSnapshot(snapshot) }
                        )
                        CompactProSlider(
                            label = "Grain",
                            value = snapshot.adjustments.grain,
                            sliderTag = "slider_grain",
                            modifier = Modifier.weight(1f),
                            onLive = { onLiveAdjustSnapshot(snapshot.copy(adjustments = snapshot.adjustments.copy(grain = it))) },
                            onFinish = { onCommitSnapshot(snapshot) }
                        )
                    }
                }
            }

            ImageAdjustSubTab.CURVE -> {
                ToneCurvePanel(
                    toneCurve = snapshot.toneCurve,
                    activeChannel = activeCurveChannel,
                    onChannelChange = onCurveChannelChange,
                    onLiveChange = { updated -> onLiveAdjustSnapshot(snapshot.copy(toneCurve = updated)) },
                    onCommitChange = { updated -> onCommitSnapshot(snapshot.copy(toneCurve = updated)) }
                )
            }
        }
    }
}

@Composable
private fun ToneCurvePanel(
    toneCurve: ToneCurveState,
    activeChannel: ToneCurveChannel,
    onChannelChange: (ToneCurveChannel) -> Unit,
    onLiveChange: (ToneCurveState) -> Unit,
    onCommitChange: (ToneCurveState) -> Unit
) {
    var activePointIndex by remember { mutableIntStateOf(-1) }
    val latestCurve by rememberUpdatedState(toneCurve)
    val latestChannel by rememberUpdatedState(activeChannel)
    val channelColor = Color(activeChannel.lineColorArgb)
    val points = toneCurve.pointsFor(activeChannel)
    val lut = remember(points) { ImageEditorEngine.buildCurveLut(points) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ToneCurveChannel.entries.forEach { ch ->
                    val selected = activeChannel == ch
                    val modified = !toneCurve.isChannelDefault(ch)
                    val chColor = Color(ch.lineColorArgb)
                    Surface(
                        color = if (selected) chColor.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.07f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, if (selected) chColor else if (modified) chColor.copy(alpha = 0.5f) else Color.Transparent),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onChannelChange(ch) }
                            .testTag("curve_channel_${ch.name.lowercase()}")
                    ) {
                        Text(
                            text = ch.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) chColor else Color.White,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            IconButton(
                onClick = { onCommitChange(toneCurve.resetChannel(activeChannel)) },
                enabled = !toneCurve.isChannelDefault(activeChannel),
                modifier = Modifier.testTag("curve_reset_button")
            ) {
                Icon(
                    imageVector = Icons.Default.RestartAlt,
                    contentDescription = "Reset Curve",
                    tint = if (!toneCurve.isChannelDefault(activeChannel)) Color(0xFFFDD663) else Color.Gray
                )
            }
        }

        // Interactive Spline Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(138.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF0C0E12))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                .testTag("tone_curve_canvas")
                .pointerInput(activeChannel) {
                    detectDragGestures(
                        onDragStart = { start ->
                            val w = size.width.coerceAtLeast(1).toFloat()
                            val h = size.height.coerceAtLeast(1).toFloat()
                            val nx = (start.x / w).coerceIn(0f, 1f)
                            val ny = (1f - start.y / h).coerceIn(0f, 1f)
                            val idx = (nx * 4f).roundToInt().coerceIn(0, 4)
                            activePointIndex = idx
                            onLiveChange(latestCurve.updatePoint(latestChannel, idx, ny))
                        },
                        onDrag = { change, _ ->
                            if (activePointIndex !in 0..4) return@detectDragGestures
                            change.consume()
                            val h = size.height.coerceAtLeast(1).toFloat()
                            val ny = (1f - change.position.y / h).coerceIn(0f, 1f)
                            onLiveChange(latestCurve.updatePoint(latestChannel, activePointIndex, ny))
                        },
                        onDragEnd = {
                            if (activePointIndex in 0..4) {
                                onCommitChange(latestCurve)
                            }
                            activePointIndex = -1
                        },
                        onDragCancel = { activePointIndex = -1 }
                    )
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                val w = size.width
                val h = size.height
                val gridColor = Color.White.copy(alpha = 0.10f)
                for (i in 1..3) {
                    val x = w * (i / 4f)
                    val y = h * (i / 4f)
                    drawLine(gridColor, Offset(x, 0f), Offset(x, h), 1.dp.toPx())
                    drawLine(gridColor, Offset(0f, y), Offset(w, y), 1.dp.toPx())
                }
                // Diagonal identity line
                drawLine(
                    color = Color.White.copy(alpha = 0.22f),
                    start = Offset(0f, h),
                    end = Offset(w, 0f),
                    strokeWidth = 1.2.dp.toPx()
                )

                // Spline curve from LUT
                val path = Path()
                for (i in 0..255 step 2) {
                    val px = (i / 255f) * w
                    val py = (1f - lut[i] / 255f) * h
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.lineTo(w, (1f - lut[255] / 255f) * h)

                drawPath(
                    path = path,
                    color = channelColor,
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Control handles
                CURVE_CONTROL_X.forEachIndexed { idx, cx ->
                    val py = (1f - points[idx]) * h
                    val center = Offset(cx * w, py)
                    val isActive = idx == activePointIndex
                    drawCircle(
                        color = if (isActive) Color(0xFF8AB4F8) else Color(0xFF14161B),
                        radius = if (isActive) 8.dp.toPx() else 6.dp.toPx(),
                        center = center
                    )
                    drawCircle(
                        color = channelColor,
                        radius = if (isActive) 8.dp.toPx() else 6.dp.toPx(),
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }
        }
    }
}

@Composable
internal fun ImageColorTabContent(
    snapshot: ImageEditSnapshot,
    activeSubTab: ImageColorSubTab,
    activeHslBand: HslColorBand,
    activeWheelZone: ColorWheelToneZone,
    activeWheelMetric: WheelScalarControl,
    onSubTabChange: (ImageColorSubTab) -> Unit,
    onHslBandChange: (HslColorBand) -> Unit,
    onWheelZoneChange: (ColorWheelToneZone) -> Unit,
    onWheelMetricChange: (WheelScalarControl) -> Unit,
    onLiveAdjustSnapshot: (ImageEditSnapshot) -> Unit,
    onCommitSnapshot: (ImageEditSnapshot) -> Unit
) {
    Column(
        modifier = Modifier.testTag("color_grading_panel"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SubTabPill(
                    label = ImageColorSubTab.HSL.label,
                    selected = activeSubTab == ImageColorSubTab.HSL,
                    hasDot = !snapshot.hsl.isDefault,
                    testTagName = "color_subtab_hsl",
                    onClick = { onSubTabChange(ImageColorSubTab.HSL) }
                )
                SubTabPill(
                    label = ImageColorSubTab.WHEELS.label,
                    selected = activeSubTab == ImageColorSubTab.WHEELS,
                    hasDot = !snapshot.colorWheels.isDefault,
                    testTagName = "color_subtab_wheels",
                    onClick = { onSubTabChange(ImageColorSubTab.WHEELS) }
                )
            }

            val hasColorChanges = if (activeSubTab == ImageColorSubTab.HSL) !snapshot.hsl.isDefault else !snapshot.colorWheels.isDefault
            IconButton(
                onClick = {
                    val resetSnap = if (activeSubTab == ImageColorSubTab.HSL) {
                        snapshot.copy(hsl = HslState())
                    } else {
                        snapshot.copy(colorWheels = ColorWheelsState())
                    }
                    onCommitSnapshot(resetSnap)
                },
                enabled = hasColorChanges,
                modifier = Modifier.testTag("color_reset_button")
            ) {
                Icon(
                    imageVector = Icons.Default.RestartAlt,
                    contentDescription = "Reset Color",
                    tint = if (hasColorChanges) Color(0xFFFDD663) else Color.Gray
                )
            }
        }

        when (activeSubTab) {
            ImageColorSubTab.HSL -> {
                val bandAdj = snapshot.hsl.get(activeHslBand)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HslColorBand.entries.forEach { band ->
                        val selected = band == activeHslBand
                        val modified = !snapshot.hsl.get(band).isDefault
                        val swatchColor = Color(band.swatchArgb)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { onHslBandChange(band) }
                                .testTag("hsl_band_${band.name.lowercase()}")
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .size(if (selected) 30.dp else 24.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .border(
                                            width = if (selected) 2.5.dp else if (modified) 1.5.dp else 1.dp,
                                            color = when {
                                                selected -> Color.White
                                                modified -> Color(0xFF81C995)
                                                else -> Color.White.copy(alpha = 0.28f)
                                            },
                                            shape = CircleShape
                                        )
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = band.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) Color.White else Color(0xFF9AA0A6),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    CompactLabeledRangeSlider(
                        label = "Hue",
                        displayValue = "${bandAdj.hue.roundToInt()}°",
                        value = bandAdj.hue,
                        range = -30f..30f,
                        testTagName = "hsl_slider_hue",
                        onLive = { v ->
                            onLiveAdjustSnapshot(snapshot.copy(hsl = snapshot.hsl.update(activeHslBand, bandAdj.copy(hue = v))))
                        },
                        onFinish = { onCommitSnapshot(snapshot) }
                    )
                    CompactLabeledRangeSlider(
                        label = "Sat",
                        displayValue = "${(bandAdj.saturation * 100).roundToInt()}",
                        value = bandAdj.saturation,
                        range = -1f..1f,
                        testTagName = "hsl_slider_sat",
                        onLive = { v ->
                            onLiveAdjustSnapshot(snapshot.copy(hsl = snapshot.hsl.update(activeHslBand, bandAdj.copy(saturation = v))))
                        },
                        onFinish = { onCommitSnapshot(snapshot) }
                    )
                    CompactLabeledRangeSlider(
                        label = "Lum",
                        displayValue = "${(bandAdj.luminance * 100).roundToInt()}",
                        value = bandAdj.luminance,
                        range = -1f..1f,
                        testTagName = "hsl_slider_lum",
                        onLive = { v ->
                            onLiveAdjustSnapshot(snapshot.copy(hsl = snapshot.hsl.update(activeHslBand, bandAdj.copy(luminance = v))))
                        },
                        onFinish = { onCommitSnapshot(snapshot) }
                    )
                }
            }

            ImageColorSubTab.WHEELS -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ColorWheelToneZone.entries.forEach { zone ->
                            val vector = snapshot.colorWheels.get(zone)
                            ColorWheelControl(
                                label = zone.label,
                                vector = vector,
                                selected = activeWheelZone == zone,
                                testTagName = "color_wheel_${zone.name.lowercase()}",
                                onSelect = { onWheelZoneChange(zone) },
                                onLiveVector = { v ->
                                    onWheelZoneChange(zone)
                                    onLiveAdjustSnapshot(
                                        snapshot.copy(colorWheels = snapshot.colorWheels.update(zone, v))
                                    )
                                },
                                onCommitVector = { v ->
                                    onCommitSnapshot(
                                        snapshot.copy(colorWheels = snapshot.colorWheels.update(zone, v))
                                    )
                                }
                            )
                        }
                    }

                    // Scalar controls for active wheel Luma + Temp / Tint / Vibrance
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        WheelScalarControl.entries.forEach { control ->
                            val selected = activeWheelMetric == control
                            val ctrlVal = when (control) {
                                WheelScalarControl.LUMA -> snapshot.colorWheels.get(activeWheelZone).luma
                                WheelScalarControl.TEMPERATURE -> snapshot.colorWheels.temperature
                                WheelScalarControl.TINT -> snapshot.colorWheels.tint
                                WheelScalarControl.VIBRANCE -> snapshot.colorWheels.vibrance
                            }
                            val modified = abs(ctrlVal) > 0.015f
                            val labelText = if (control == WheelScalarControl.LUMA) {
                                "${activeWheelZone.label} Luma"
                            } else {
                                control.label
                            }
                            Surface(
                                color = if (selected) Color(0xFF8AB4F8).copy(alpha = 0.24f) else Color.White.copy(alpha = 0.07f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    1.dp,
                                    when {
                                        selected -> Color(0xFF8AB4F8)
                                        modified -> Color(0xFF81C995).copy(alpha = 0.6f)
                                        else -> Color.Transparent
                                    }
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { onWheelMetricChange(control) }
                                    .testTag("wheel_metric_${control.name.lowercase()}")
                            ) {
                                Text(
                                    text = "$labelText ${(ctrlVal * 100).roundToInt()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) Color(0xFF8AB4F8) else Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    val activeScalar = when (activeWheelMetric) {
                        WheelScalarControl.LUMA -> snapshot.colorWheels.get(activeWheelZone).luma
                        WheelScalarControl.TEMPERATURE -> snapshot.colorWheels.temperature
                        WheelScalarControl.TINT -> snapshot.colorWheels.tint
                        WheelScalarControl.VIBRANCE -> snapshot.colorWheels.vibrance
                    }
                    Slider(
                        value = activeScalar,
                        onValueChange = { v ->
                            val updated = when (activeWheelMetric) {
                                WheelScalarControl.LUMA -> {
                                    val cur = snapshot.colorWheels.get(activeWheelZone)
                                    snapshot.colorWheels.update(activeWheelZone, cur.copy(luma = v))
                                }
                                WheelScalarControl.TEMPERATURE -> snapshot.colorWheels.copy(temperature = v)
                                WheelScalarControl.TINT -> snapshot.colorWheels.copy(tint = v)
                                WheelScalarControl.VIBRANCE -> snapshot.colorWheels.copy(vibrance = v)
                            }
                            onLiveAdjustSnapshot(snapshot.copy(colorWheels = updated))
                        },
                        onValueChangeFinished = { onCommitSnapshot(snapshot) },
                        valueRange = -1f..1f,
                        colors = studioSliderColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                            .testTag("color_wheel_slider")
                    )
                }
            }
        }
    }
}

@Composable
private fun ColorWheelControl(
    label: String,
    vector: ColorWheelVector,
    selected: Boolean,
    testTagName: String,
    onSelect: () -> Unit,
    onLiveVector: (ColorWheelVector) -> Unit,
    onCommitVector: (ColorWheelVector) -> Unit
) {
    val latestVector by rememberUpdatedState(vector)
    var dragOrigin by remember { mutableStateOf(Offset.Zero) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTagName)
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .border(
                    width = if (selected) 2.2.dp else 1.dp,
                    color = if (selected) Color(0xFF8AB4F8) else Color.White.copy(alpha = 0.22f),
                    shape = CircleShape
                )
                .pointerInput(label) {
                    detectTapGestures(
                        onDoubleTap = {
                            onSelect()
                            onCommitVector(latestVector.copy(dx = 0f, dy = 0f))
                        },
                        onTap = { onSelect() }
                    )
                }
                .pointerInput(label) {
                    detectDragGestures(
                        onDragStart = { start ->
                            onSelect()
                            val r = min(size.width, size.height) / 2f
                            if (r > 1f) {
                                val nx = ((start.x - size.width / 2f) / r).coerceIn(-1f, 1f)
                                val ny = ((start.y - size.height / 2f) / r).coerceIn(-1f, 1f)
                                val next = latestVector.copy(dx = nx, dy = ny).clamped()
                                dragOrigin = Offset(next.dx, next.dy)
                                onLiveVector(next)
                            }
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val r = min(size.width, size.height) / 2f
                            if (r > 1f) {
                                val nx = ((change.position.x - size.width / 2f) / r)
                                val ny = ((change.position.y - size.height / 2f) / r)
                                val next = latestVector.copy(dx = nx, dy = ny).clamped()
                                onLiveVector(next)
                            }
                        },
                        onDragEnd = { onCommitVector(latestVector) },
                        onDragCancel = { onCommitVector(latestVector) }
                    )
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = min(size.width, size.height) / 2f
                val sweepColors = listOf(
                    Color.Red,
                    Color.Yellow,
                    Color.Green,
                    Color.Cyan,
                    Color.Blue,
                    Color.Magenta,
                    Color.Red
                )
                drawCircle(
                    brush = Brush.sweepGradient(sweepColors, center = center),
                    radius = radius
                )
                // Soft neutral center blend so wheel looks balanced
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF2B2F38), Color(0x882B2F38), Color.Transparent),
                        center = center,
                        radius = radius
                    ),
                    radius = radius
                )
                // Crosshair
                drawLine(Color.White.copy(alpha = 0.25f), Offset(center.x - radius, center.y), Offset(center.x + radius, center.y), 1f)
                drawLine(Color.White.copy(alpha = 0.25f), Offset(center.x, center.y - radius), Offset(center.x, center.y + radius), 1f)

                val puckPos = Offset(
                    center.x + vector.dx * (radius - 6.dp.toPx()),
                    center.y + vector.dy * (radius - 6.dp.toPx())
                )
                drawCircle(Color.Black.copy(alpha = 0.55f), radius = 7.dp.toPx(), center = puckPos)
                drawCircle(Color.White, radius = 5.5.dp.toPx(), center = puckPos)
                drawCircle(Color(0xFF8AB4F8), radius = 3.dp.toPx(), center = puckPos)
            }
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) Color(0xFF8AB4F8) else Color(0xFFB0B7C3),
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CompactProSlider(
    label: String,
    value: Float,
    sliderTag: String,
    modifier: Modifier = Modifier,
    onLive: (Float) -> Unit,
    onFinish: () -> Unit
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "${(value * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = if (value > 0.01f) Color(0xFF8AB4F8) else Color(0xFF9AA0A6)
            )
        }
        Slider(
            value = value,
            onValueChange = onLive,
            onValueChangeFinished = onFinish,
            valueRange = 0f..1f,
            colors = studioSliderColors(),
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
                .testTag(sliderTag)
        )
    }
}

@Composable
private fun CompactLabeledRangeSlider(
    label: String,
    displayValue: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    testTagName: String,
    onLive: (Float) -> Unit,
    onFinish: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFD0D5DD),
            modifier = Modifier.width(34.dp)
        )
        Slider(
            value = value,
            onValueChange = onLive,
            onValueChangeFinished = onFinish,
            valueRange = range,
            colors = studioSliderColors(),
            modifier = Modifier
                .weight(1f)
                .height(28.dp)
                .testTag(testTagName)
        )
        Text(
            text = displayValue,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            modifier = Modifier.width(34.dp)
        )
    }
}

@Composable
private fun SubTabPill(
    label: String,
    selected: Boolean,
    hasDot: Boolean,
    testTagName: String,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) Color(0xFF8AB4F8).copy(alpha = 0.24f) else Color.White.copy(alpha = 0.07f),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, if (selected) Color(0xFF8AB4F8) else Color.Transparent),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag(testTagName)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) Color(0xFF8AB4F8) else Color(0xFFD0D5DD),
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
            if (hasDot) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF81C995))
                )
            }
        }
    }
}

@Composable
private fun studioSliderColors() = SliderDefaults.colors(
    thumbColor = Color.White,
    activeTrackColor = Color(0xFF8AB4F8),
    inactiveTrackColor = Color.White.copy(alpha = 0.2f)
)
