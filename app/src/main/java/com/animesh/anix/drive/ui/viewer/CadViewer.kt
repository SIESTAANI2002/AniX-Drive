package com.animesh.anix.drive.ui.viewer

import android.graphics.Bitmap
import android.graphics.Paint as NativePaint
import android.graphics.RectF as NativeRectF
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.animesh.anix.drive.data.repository.DriveRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

enum class CadToolMode(val label: String) {
    PAN_ZOOM("Pan / Zoom"),
    COORDINATES("Coordinates"),
    MEASURE("Measure"),
    DRAW_LINE("Draw")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CadViewer(
    source: ViewerDocumentSource,
    driveRepository: DriveRepository?,
    brandSpec: ViewerBrandCategory = ViewerBrandCategory.CAD,
    onDismiss: () -> Unit,
    onOpenExternal: (File?) -> Unit,
    onDownload: (() -> Unit)? = null,
    onCloneClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var cachedFile by remember(source) { mutableStateOf<File?>(null) }
    var dwgDecodeTarget by remember(source) { mutableStateOf<File?>(null) }
    var decodeStatusMessage by remember(source) { mutableStateOf("Loading CAD drawing...") }
    var cadResult by remember(source) { mutableStateOf<CadLoadResult?>(null) }
    var isLoading by remember(source) { mutableStateOf(true) }
    var loadError by remember(source) { mutableStateOf<String?>(null) }

    var canvasViewRef by remember(source) { mutableStateOf<SikkatuCadCanvasView?>(null) }
    var zoomFactor by remember(source) { mutableFloatStateOf(1f) }
    var isBlueprintDark by remember { mutableStateOf(true) }
    var snapEnabled by remember { mutableStateOf(true) }
    var hiddenLayers by remember(source) { mutableStateOf<Set<String>>(emptySet()) }
    var showLayersSheet by remember { mutableStateOf(false) }

    var activeTool by remember(source) { mutableStateOf(CadToolMode.PAN_ZOOM) }
    var pickedCoord by remember(source) { mutableStateOf<CadSnapResult?>(null) }
    var showCoordCalloutArrow by remember { mutableStateOf(true) }
    var coordCalloutColorArgb by remember { mutableStateOf(0xFF38BDF8.toInt()) }
    var coordCalloutTextScale by remember { mutableFloatStateOf(1.0f) }
    var pinnedCoordCallouts by remember(source) { mutableStateOf<List<CadCoordCallout>>(emptyList()) }
    var measureMode by remember(source) { mutableStateOf(CadMeasureMode.DISTANCE) }
    var measurePoints by remember(source) { mutableStateOf<List<CadPoint>>(emptyList()) }
    var areaClosed by remember(source) { mutableStateOf(false) }

    var drawSession by remember(source) { mutableStateOf(CadDrawSession()) }
    var showAciPickerDialog by remember { mutableStateOf(false) }
    var pendingTextAnchor by remember { mutableStateOf<CadPoint?>(null) }
    var showTextPromptDialog by remember { mutableStateOf(false) }

    var addedEntityUndoStack by remember(source) { mutableStateOf<List<DxfDrawing>>(emptyList()) }
    var showAddLineDialog by remember { mutableStateOf(false) }
    var pendingSavePayload by remember { mutableStateOf<PendingSavePayload?>(null) }
    var hasUnsavedEdits by remember(source) { mutableStateOf(false) }

    fun fallbackToDwgInspector(file: File, reason: String) {
        dwgDecodeTarget = null
        scope.launch {
            val info = withContext(Dispatchers.IO) { CadEngine.inspectDwg(file) }
            cadResult = CadLoadResult.Dwg(info = info, decodeError = reason)
            isLoading = false
        }
    }

    LaunchedEffect(source) {
        isLoading = true
        loadError = null
        dwgDecodeTarget = null
        decodeStatusMessage = if (source.extension.equals("dwg", ignoreCase = true)) {
            "Loading AutoCAD DWG file..."
        } else {
            "Parsing CAD geometry..."
        }
        val fileRes = ViewerSourceLoader.loadToCacheFile(context, source, driveRepository)
        if (fileRes.isFailure) {
            isLoading = false
            loadError = fileRes.exceptionOrNull()?.localizedMessage ?: "Failed to load CAD file."
            return@LaunchedEffect
        }
        val file = fileRes.getOrThrow()
        cachedFile = file
        val ext = source.extension.ifBlank { file.extension }.lowercase(Locale.ROOT)
        if (ext == "dwg") {
            decodeStatusMessage = "Decoding AutoCAD DWG vectors offline..."
            dwgDecodeTarget = file
        } else {
            val parsed = withContext(Dispatchers.IO) {
                runCatching { CadEngine.loadFromFile(file, ext) }
            }
            isLoading = false
            if (parsed.isSuccess) {
                cadResult = parsed.getOrThrow()
            } else {
                loadError = parsed.exceptionOrNull()?.localizedMessage ?: "Could not open CAD drawing."
            }
        }
    }

    LaunchedEffect(dwgDecodeTarget) {
        val target = dwgDecodeTarget ?: return@LaunchedEffect
        delay(60_000L)
        if (dwgDecodeTarget == target && isLoading) {
            fallbackToDwgInspector(
                file = target,
                reason = "Offline DWG vector decode timed out on this large drawing. Tap Open in External CAD App below to view it smoothly in CAD Reader."
            )
        }
    }

    val canvasBg = if (isBlueprintDark) Color(0xFF08111F) else Color(0xFFF8FAFC)
    val activeDrawing = (cadResult as? CadLoadResult.Dxf)?.drawing
    val snapTargets = remember(activeDrawing, hiddenLayers) {
        activeDrawing?.let { CadEngine.collectSnapTargets(it.entities, hiddenLayers) } ?: emptyList()
    }
    val snapVertices = remember(snapTargets) { snapTargets.map { it.point } }

    fun commitDrawnEntity(entity: DxfEntity) {
        val drawing = activeDrawing ?: return
        addedEntityUndoStack = addedEntityUndoStack + drawing
        cadResult = CadLoadResult.Dxf(CadEngine.appendEntity(drawing, entity))
        hasUnsavedEdits = true
        drawSession = drawSession.clearPoints()
    }

    val handlePointTapped by rememberUpdatedState<(CadSnapResult) -> Unit> { snap ->
        when (activeTool) {
            CadToolMode.COORDINATES -> {
                pickedCoord = snap
            }
            CadToolMode.MEASURE -> {
                when (measureMode) {
                    CadMeasureMode.DISTANCE -> {
                        measurePoints = if (measurePoints.size >= 2) {
                            listOf(snap.point)
                        } else {
                            measurePoints + snap.point
                        }
                    }
                    CadMeasureMode.POLYLINE -> {
                        measurePoints = measurePoints + snap.point
                    }
                    CadMeasureMode.AREA -> {
                        measurePoints = measurePoints + snap.point
                    }
                    CadMeasureMode.ANGLE -> {
                        measurePoints = if (measurePoints.size >= 3) {
                            listOf(snap.point)
                        } else {
                            measurePoints + snap.point
                        }
                    }
                }
            }
            CadToolMode.DRAW_LINE -> {
                if (drawSession.kind == CadDrawToolKind.TEXT) {
                    if (drawSession.textValue.isBlank()) {
                        pendingTextAnchor = snap.point
                        showTextPromptDialog = true
                    } else {
                        val ready = drawSession.copy(points = listOf(snap.point))
                        ready.buildEntity()?.let { commitDrawnEntity(it) }
                    }
                } else {
                    val updated = drawSession.withAddedPoint(snap.point)
                    if (!updated.isUnbounded && updated.points.size >= updated.requiredPoints) {
                        val built = updated.buildEntity()
                        if (built != null) {
                            commitDrawnEntity(built)
                        } else {
                            drawSession = updated
                        }
                    } else {
                        drawSession = updated
                    }
                }
            }
            CadToolMode.PAN_ZOOM -> Unit
        }
    }

    fun prepareSaveDxf() {
        val drawing = activeDrawing ?: return
        scope.launch {
            val outFile = withContext(Dispatchers.IO) {
                val dxfContent = CadEngine.exportToDxf(drawing)
                val outName = if (source.displayName.lowercase(Locale.ROOT).endsWith(".dxf")) {
                    source.displayName
                } else {
                    source.displayName.substringBeforeLast('.') + ".dxf"
                }
                val cacheTarget = File(context.cacheDir, "viewer_cache/edited_${System.currentTimeMillis()}_$outName")
                cacheTarget.parentFile?.mkdirs()
                cacheTarget.writeText(dxfContent, Charsets.UTF_8)
                cacheTarget
            }
            pendingSavePayload = PendingSavePayload(
                editedFile = outFile,
                suggestedFileName = if (source.displayName.lowercase(Locale.ROOT).endsWith(".dxf")) {
                    source.displayName
                } else {
                    source.displayName.substringBeforeLast('.') + ".dxf"
                },
                mimeType = "image/vnd.dxf"
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasBg)
            .testTag("cad_viewer_root")
    ) {
        // Top Header Bar
        Surface(
            color = Color(0xFF181C22),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(
                        WindowInsets.statusBars.union(
                            WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
                        )
                    )
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("cad_close_button")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close AniX CAD", tint = Color.White)
                }

                Surface(
                    color = brandSpec.accentColor.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = brandSpec.icon,
                            contentDescription = null,
                            tint = brandSpec.accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = brandSpec.brandTitle,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = brandSpec.accentColor
                        )
                        Text("•", color = Color(0xFF6B7280), style = MaterialTheme.typography.labelSmall)
                        Text(
                            text = source.displayName + if (hasUnsavedEdits) " *" else "",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    val subtitle = when (val res = cadResult) {
                        is CadLoadResult.Dxf -> "${res.drawing.sourceFormat} • ${res.drawing.entities.size} entities • ${res.drawing.layers.size} layers"
                        is CadLoadResult.Dwg -> "DWG • ${res.info.versionLabel}"
                        is CadLoadResult.Unsupported -> "${res.extension} • ${source.formattedSize}"
                        null -> source.formattedSize
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF9AA0A6),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (cadResult is CadLoadResult.Dxf) {
                    if (addedEntityUndoStack.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                val prev = addedEntityUndoStack.lastOrNull()
                                if (prev != null) {
                                    addedEntityUndoStack = addedEntityUndoStack.dropLast(1)
                                    cadResult = CadLoadResult.Dxf(prev)
                                    hasUnsavedEdits = addedEntityUndoStack.isNotEmpty()
                                }
                            },
                            modifier = Modifier.testTag("cad_undo_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo CAD edit", tint = Color.White)
                        }
                    }
                    IconButton(
                        onClick = { prepareSaveDxf() },
                        modifier = Modifier.testTag("cad_save_button")
                    ) {
                        Icon(
                            Icons.Default.Save,
                            contentDescription = "Save CAD DXF",
                            tint = if (hasUnsavedEdits) brandSpec.accentColor else Color.White
                        )
                    }
                    IconButton(
                        onClick = { showLayersSheet = true },
                        modifier = Modifier.testTag("cad_layers_button")
                    ) {
                        Icon(Icons.Default.Layers, contentDescription = "CAD Layers", tint = Color.White)
                    }
                    IconButton(
                        onClick = {
                            val dxf = (cadResult as CadLoadResult.Dxf).drawing
                            val bmp = renderDxfToBitmap(dxf, hiddenLayers, width = 1800, height = 1280)
                            DocumentPrintHelper.printBitmap(context, source.displayName, bmp)
                        },
                        modifier = Modifier.testTag("cad_print_button")
                    ) {
                        Icon(Icons.Default.Print, contentDescription = "Print CAD", tint = Color.White)
                    }
                } else if (cadResult is CadLoadResult.Dwg && (cadResult as CadLoadResult.Dwg).info.previewBitmap != null) {
                    IconButton(
                        onClick = {
                            val bmp = (cadResult as CadLoadResult.Dwg).info.previewBitmap!!
                            DocumentPrintHelper.printBitmap(context, source.displayName, bmp)
                        },
                        modifier = Modifier.testTag("cad_print_button")
                    ) {
                        Icon(Icons.Default.Print, contentDescription = "Print DWG Preview", tint = Color.White)
                    }
                }

                if (onDownload != null && source.canDownload) {
                    IconButton(
                        onClick = onDownload,
                        modifier = Modifier.testTag("viewer_download_button")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = "Download", tint = Color.White)
                    }
                }
                IconButton(
                    onClick = { onOpenExternal(cachedFile) },
                    modifier = Modifier.testTag("viewer_open_external_button")
                ) {
                    Icon(Icons.Default.OpenInNew, contentDescription = "Open external", tint = Color(0xFF8AB4F8))
                }
                if (onCloneClick != null) {
                    IconButton(
                        onClick = onCloneClick,
                        modifier = Modifier.testTag("viewer_clone_button")
                    ) {
                        Icon(Icons.Default.CloudSync, contentDescription = "Clone", tint = Color(0xFF8AB4F8))
                    }
                }
            }
        }

        // Interactive CAD Tool Mode Ribbon (Pan / Coord / Measure / SikkatuCAD Draw Tools)
        if (cadResult is CadLoadResult.Dxf && activeDrawing?.bounds != null && activeDrawing.entities.isNotEmpty()) {
            Surface(
                color = Color(0xFF141820),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item {
                            CadModeChip(
                                selected = activeTool == CadToolMode.PAN_ZOOM,
                                icon = Icons.Default.OpenWith,
                                label = "Pan / Zoom",
                                accentColor = brandSpec.accentColor,
                                tag = "cad_mode_pan",
                                onClick = { activeTool = CadToolMode.PAN_ZOOM }
                            )
                        }
                        item {
                            CadModeChip(
                                selected = activeTool == CadToolMode.COORDINATES,
                                icon = Icons.Default.GpsFixed,
                                label = "Coordinates",
                                accentColor = brandSpec.accentColor,
                                tag = "cad_mode_coord",
                                onClick = { activeTool = CadToolMode.COORDINATES }
                            )
                        }
                        item {
                            CadModeChip(
                                selected = activeTool == CadToolMode.MEASURE,
                                icon = Icons.Default.Straighten,
                                label = "Measure",
                                accentColor = brandSpec.accentColor,
                                tag = "cad_mode_measure",
                                onClick = { activeTool = CadToolMode.MEASURE }
                            )
                        }
                        item {
                            CadModeChip(
                                selected = activeTool == CadToolMode.DRAW_LINE,
                                icon = Icons.Default.Edit,
                                label = "Draw",
                                accentColor = brandSpec.accentColor,
                                tag = "cad_mode_draw_line",
                                onClick = { activeTool = CadToolMode.DRAW_LINE }
                            )
                        }
                        item {
                            FilterChip(
                                selected = false,
                                onClick = { showAddLineDialog = true },
                                leadingIcon = {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text("Exact XY", fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = Color(0xFF1E2430),
                                    labelColor = Color.White,
                                    iconColor = brandSpec.accentColor
                                ),
                                modifier = Modifier.testTag("cad_add_line_coords_btn")
                            )
                        }
                    }

                    // Coordinate Arrow Callout Controls (Arrow Toggle, Color, Text Size, Pin)
                    if (activeTool == CadToolMode.COORDINATES) {
                        val calloutSwatches = remember {
                            listOf(
                                0xFF38BDF8.toInt() to "Sky",
                                0xFFFBBF24.toInt() to "Amber",
                                0xFF34D399.toInt() to "Green",
                                0xFFF87171.toInt() to "Coral",
                                0xFFA78BFA.toInt() to "Violet",
                                0xFFFFFFFF.toInt() to "White"
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(start = 12.dp, end = 12.dp, bottom = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = showCoordCalloutArrow,
                                onClick = { showCoordCalloutArrow = !showCoordCalloutArrow },
                                label = { Text("Arrow Callout", fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Color(coordCalloutColorArgb).copy(alpha = 0.24f),
                                    selectedLabelColor = Color.White,
                                    containerColor = Color(0xFF1C212C),
                                    labelColor = Color(0xFFD1D5DB)
                                ),
                                modifier = Modifier.testTag("cad_coord_callout_toggle")
                            )

                            calloutSwatches.forEach { (swatchInt, swatchName) ->
                                val selected = coordCalloutColorArgb == swatchInt
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(Color(swatchInt))
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) Color.White else Color.White.copy(alpha = 0.35f),
                                            shape = CircleShape
                                        )
                                        .clickable { coordCalloutColorArgb = swatchInt }
                                        .testTag("cad_coord_color_$swatchName")
                                )
                            }

                            Surface(
                                color = Color(0xFF1C212C),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                ) {
                                    TextButton(
                                        onClick = { coordCalloutTextScale = (coordCalloutTextScale - 0.15f).coerceAtLeast(0.70f) },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                        modifier = Modifier.testTag("cad_coord_text_smaller")
                                    ) {
                                        Text("A-", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Text(
                                        text = "${(coordCalloutTextScale * 100f).roundToInt()}%",
                                        color = Color(0xFF9AA0A6),
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    TextButton(
                                        onClick = { coordCalloutTextScale = (coordCalloutTextScale + 0.15f).coerceAtMost(1.80f) },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                        modifier = Modifier.testTag("cad_coord_text_larger")
                                    ) {
                                        Text("A+", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            if (pickedCoord != null) {
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        val snap = pickedCoord ?: return@FilterChip
                                        showCoordCalloutArrow = true
                                        pinnedCoordCallouts = pinnedCoordCallouts + CadCoordCallout(
                                            id = "${snap.point.x}_${snap.point.y}_${pinnedCoordCallouts.size}",
                                            point = snap.point,
                                            colorArgb = coordCalloutColorArgb,
                                            textScale = coordCalloutTextScale
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                                    },
                                    label = { Text("Pin Arrow", fontSize = 11.sp) },
                                    modifier = Modifier.testTag("cad_coord_pin_btn")
                                )
                            }

                            if (pinnedCoordCallouts.isNotEmpty()) {
                                FilterChip(
                                    selected = false,
                                    onClick = { pinnedCoordCallouts = emptyList() },
                                    label = { Text("Clear Pins (${pinnedCoordCallouts.size})", fontSize = 11.sp) },
                                    modifier = Modifier.testTag("cad_coord_clear_pins_btn")
                                )
                            }
                        }
                    }

                    // SikkatuCAD Measure Sub-Mode Selector
                    if (activeTool == CadToolMode.MEASURE) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(start = 12.dp, end = 12.dp, bottom = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CadMeasureMode.entries.forEach { mode ->
                                val tag = when (mode) {
                                    CadMeasureMode.DISTANCE -> "cad_measure_mode_distance"
                                    CadMeasureMode.POLYLINE -> "cad_measure_mode_polyline"
                                    CadMeasureMode.AREA -> "cad_measure_mode_area"
                                    CadMeasureMode.ANGLE -> "cad_measure_mode_angle"
                                }
                                FilterChip(
                                    selected = measureMode == mode,
                                    onClick = {
                                        measureMode = mode
                                        measurePoints = emptyList()
                                        areaClosed = mode == CadMeasureMode.AREA
                                    },
                                    label = { Text(mode.label, fontSize = 11.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Color(0xFFFBBF24).copy(alpha = 0.22f),
                                        selectedLabelColor = Color(0xFFFBBF24),
                                        containerColor = Color(0xFF1C212C),
                                        labelColor = Color(0xFFD1D5DB)
                                    ),
                                    modifier = Modifier.testTag(tag)
                                )
                            }
                        }
                    }

                    // SikkatuCAD Draw Shape Selector & ACI Color Picker
                    if (activeTool == CadToolMode.DRAW_LINE) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(start = 12.dp, end = 12.dp, bottom = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = Color(0xFF1C212C),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { showAciPickerDialog = true }
                                    .testTag("cad_draw_color_btn")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(Color(drawSession.colorArgb))
                                            .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                                    )
                                    Icon(Icons.Default.Palette, contentDescription = "Pick ACI Color", tint = Color.White, modifier = Modifier.size(15.dp))
                                    Text("ACI ${drawSession.aciIndex}", fontSize = 11.sp, color = Color.White)
                                }
                            }

                            CadDrawToolKind.entries.forEach { toolKind ->
                                val tag = "cad_draw_tool_${toolKind.name.lowercase(Locale.ROOT)}"
                                FilterChip(
                                    selected = drawSession.kind == toolKind,
                                    onClick = {
                                        drawSession = drawSession.copy(kind = toolKind, points = emptyList())
                                    },
                                    label = { Text(toolKind.label, fontSize = 11.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Color(0xFF34D399).copy(alpha = 0.22f),
                                        selectedLabelColor = Color(0xFF34D399),
                                        containerColor = Color(0xFF1C212C),
                                        labelColor = Color(0xFFD1D5DB)
                                    ),
                                    modifier = Modifier.testTag(tag)
                                )
                            }

                            if (drawSession.kind == CadDrawToolKind.POLYLINE) {
                                FilterChip(
                                    selected = drawSession.closedPolyline,
                                    onClick = {
                                        drawSession = drawSession.copy(closedPolyline = !drawSession.closedPolyline)
                                    },
                                    label = { Text("Closed", fontSize = 11.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = brandSpec.accentColor.copy(alpha = 0.24f),
                                        selectedLabelColor = Color.White,
                                        containerColor = Color(0xFF1C212C),
                                        labelColor = Color(0xFFD1D5DB)
                                    )
                                )
                            }

                            if (drawSession.kind == CadDrawToolKind.TEXT) {
                                FilterChip(
                                    selected = drawSession.textValue.isNotBlank(),
                                    onClick = { showTextPromptDialog = true },
                                    label = {
                                        Text(
                                            text = drawSession.textValue.ifBlank { "Set Label" },
                                            fontSize = 11.sp,
                                            maxLines = 1
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Body
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .windowInsetsPadding(
                    WindowInsets.navigationBars.union(
                        WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
                    )
                )
        ) {
            dwgDecodeTarget?.let { targetFile ->
                DwgDecoderHostWebView(
                    file = targetFile,
                    modifier = Modifier
                        .size(1.dp)
                        .alpha(0.01f),
                    onProgress = { msg -> decodeStatusMessage = msg },
                    onDecoded = { drawing ->
                        dwgDecodeTarget = null
                        cadResult = CadLoadResult.Dxf(drawing)
                        isLoading = false
                    },
                    onError = { errMsg ->
                        fallbackToDwgInspector(targetFile, errMsg)
                    }
                )
            }

            when {
                isLoading -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = brandSpec.accentColor)
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = decodeStatusMessage,
                            color = if (isBlueprintDark) Color.White else Color(0xFF1E293B),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = { onOpenExternal(cachedFile) },
                            colors = ButtonDefaults.buttonColors(containerColor = brandSpec.accentColor),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("cad_loading_open_external_button")
                        ) {
                            Icon(Icons.Default.OpenInNew, null, tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Open in External CAD App", color = Color.White, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                loadError != null -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(loadError.orEmpty(), color = Color.White, textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(onClick = { onOpenExternal(cachedFile) }) {
                            Icon(Icons.Default.OpenInNew, null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open in External App")
                        }
                    }
                }
                cadResult is CadLoadResult.Dxf -> {
                    val drawing = (cadResult as CadLoadResult.Dxf).drawing
                    val bounds = drawing.bounds
                    if (bounds == null || drawing.entities.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "This CAD drawing contains 0 supported 2D entities.",
                                color = if (isBlueprintDark) Color.White else Color.Black,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(onClick = { onOpenExternal(cachedFile) }) {
                                Text("Open in External CAD App")
                            }
                        }
                    } else {
                        val accentInt = brandSpec.accentColor.toArgb()
                        AndroidView(
                            factory = { ctx ->
                                SikkatuCadCanvasView(ctx).apply {
                                    listener = object : SikkatuCadCanvasView.Listener {
                                        override fun onZoomChanged(zoom: Float) {
                                            zoomFactor = zoom
                                        }

                                        override fun onPointTapped(snapResult: CadSnapResult) {
                                            handlePointTapped(snapResult)
                                        }
                                    }
                                    canvasViewRef = this
                                }
                            },
                            update = { view ->
                                canvasViewRef = view
                                view.setState(
                                    drawing = drawing,
                                    hiddenLayers = hiddenLayers,
                                    snapVertices = snapVertices,
                                    snapTargets = snapTargets,
                                    isDarkBg = isBlueprintDark,
                                    snapEnabled = snapEnabled,
                                    activeToolMode = activeTool,
                                    accentColorInt = accentInt,
                                    pickedCoord = pickedCoord,
                                    showCoordCalloutArrow = showCoordCalloutArrow,
                                    coordCalloutColorArgb = coordCalloutColorArgb,
                                    coordCalloutTextScale = coordCalloutTextScale,
                                    coordCallouts = pinnedCoordCallouts,
                                    measureMode = measureMode,
                                    measurePoints = measurePoints,
                                    areaClosed = areaClosed,
                                    drawSession = if (activeTool == CadToolMode.DRAW_LINE) drawSession else null
                                )
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("cad_dxf_canvas")
                        )

                        // Top-left live HUD for Coordinate, Multi-mode Measure, and Draw guidance
                        Column(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (activeTool == CadToolMode.COORDINATES || pickedCoord != null) {
                                Surface(
                                    color = Color(0xFF141923).copy(alpha = 0.94f),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, brandSpec.accentColor.copy(alpha = 0.55f)),
                                    modifier = Modifier.testTag("cad_coord_hud")
                                ) {
                                    val snap = pickedCoord
                                    if (snap != null) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Column {
                                                Text(
                                                    text = snap.snapKind?.let { "OSNAP: ${it.label}" }
                                                        ?: if (snap.snappedToVertex) "VERTEX SNAP" else "CURSOR COORD",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = brandSpec.accentColor
                                                )
                                                Text(
                                                    text = "X: ${formatCadNum(snap.point.x)}   Y: ${formatCadNum(snap.point.y)}",
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 12.sp,
                                                    color = Color.White
                                                )
                                            }
                                            IconButton(
                                                onClick = { showCoordCalloutArrow = !showCoordCalloutArrow },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.MyLocation,
                                                    contentDescription = "Toggle arrow callout",
                                                    tint = if (showCoordCalloutArrow) Color(coordCalloutColorArgb) else Color(0xFF9AA0A6),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            IconButton(onClick = { pickedCoord = null }) {
                                                Icon(Icons.Default.Close, contentDescription = "Clear coordinate", tint = Color(0xFF9AA0A6), modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    } else {
                                        Text(
                                            text = "Coordinates: Tap or drag with loupe to inspect (X, Y)",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = brandSpec.accentColor,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }

                            if (activeTool == CadToolMode.MEASURE || measurePoints.isNotEmpty()) {
                                CadMeasureHudCard(
                                    measureMode = measureMode,
                                    measurePoints = measurePoints,
                                    areaClosed = areaClosed,
                                    onToggleCloseArea = { areaClosed = !areaClosed },
                                    onUndoPoint = {
                                        if (measurePoints.isNotEmpty()) {
                                            measurePoints = measurePoints.dropLast(1)
                                        }
                                    },
                                    onClear = { measurePoints = emptyList() }
                                )
                            }

                            if (activeTool == CadToolMode.DRAW_LINE) {
                                Surface(
                                    color = Color(0xFF141923).copy(alpha = 0.94f),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, Color(0xFF34D399).copy(alpha = 0.65f)),
                                    modifier = Modifier.testTag("cad_draw_hud")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp)
                                    ) {
                                        Text(
                                            text = drawSession.promptText(),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color(0xFF34D399),
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (drawSession.points.isNotEmpty()) {
                                            IconButton(
                                                onClick = { drawSession = drawSession.undoPoint() },
                                                modifier = Modifier.testTag("cad_draw_undo_point_btn")
                                            ) {
                                                Icon(
                                                    Icons.AutoMirrored.Filled.Undo,
                                                    contentDescription = "Undo vertex",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        if (drawSession.canConfirm) {
                                            Surface(
                                                color = Color(0xFF34D399),
                                                shape = RoundedCornerShape(999.dp),
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .clickable {
                                                        drawSession.buildEntity()?.let { commitDrawnEntity(it) }
                                                    }
                                                    .testTag("cad_draw_confirm_btn")
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                ) {
                                                    Icon(Icons.Default.Check, null, tint = Color(0xFF062018), modifier = Modifier.size(15.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Done", color = Color(0xFF062018), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Floating Bottom Controls (100x zoom ceiling + Fit + Snap + Theme)
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 14.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = Color(0xFF181C22).copy(alpha = 0.92f),
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    IconButton(onClick = { canvasViewRef?.zoomBy(0.75f) }) {
                                        Icon(Icons.Default.ZoomOut, "Zoom out", tint = Color.White)
                                    }
                                    Text(
                                        text = "${(zoomFactor * 100).roundToInt()}%",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 12.sp,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 4.dp)
                                    )
                                    IconButton(onClick = { canvasViewRef?.zoomBy(1.35f) }) {
                                        Icon(Icons.Default.ZoomIn, "Zoom in", tint = Color.White)
                                    }
                                    IconButton(
                                        onClick = {
                                            canvasViewRef?.fitToScreen()
                                            Toast.makeText(context, "Fit to screen", Toast.LENGTH_SHORT).show()
                                        }
                                    ) {
                                        Icon(Icons.Default.CenterFocusStrong, "Fit to screen", tint = brandSpec.accentColor)
                                    }
                                    IconButton(
                                        onClick = { snapEnabled = !snapEnabled },
                                        modifier = Modifier.testTag("cad_snap_toggle_btn")
                                    ) {
                                        Icon(
                                            Icons.Default.MyLocation,
                                            contentDescription = if (snapEnabled) "Vertex snap ON" else "Vertex snap OFF",
                                            tint = if (snapEnabled) Color(0xFF34D399) else Color(0xFF6B7280)
                                        )
                                    }
                                    IconButton(onClick = { isBlueprintDark = !isBlueprintDark }) {
                                        Icon(Icons.Default.Brightness6, "Toggle Blueprint/Light Paper", tint = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }
                cadResult is CadLoadResult.Dwg -> {
                    val dwgRes = cadResult as CadLoadResult.Dwg
                    val info = dwgRes.info
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            color = Color(0xFF181C22),
                            shape = RoundedCornerShape(22.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.09f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 520.dp)
                                .testTag("cad_dwg_inspector_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    color = brandSpec.accentColor.copy(alpha = 0.16f),
                                    shape = CircleShape,
                                    modifier = Modifier.size(64.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = brandSpec.icon,
                                            contentDescription = null,
                                            tint = brandSpec.accentColor,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = source.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "${info.versionLabel} • ${source.formattedSize}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = brandSpec.accentColor,
                                    fontWeight = FontWeight.SemiBold
                                )

                                if (info.previewBitmap != null) {
                                    Image(
                                        bitmap = info.previewBitmap.asImageBitmap(),
                                        contentDescription = "Embedded DWG preview",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(220.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color.White)
                                            .testTag("cad_dwg_thumbnail")
                                    )
                                } else {
                                    Surface(
                                        color = Color.White.copy(alpha = 0.05f),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = dwgRes.decodeError ?: "DWG binary could not be decoded into 2D vectors. Try opening with a dedicated external CAD app.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFFB0BEC5),
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(14.dp)
                                        )
                                    }
                                }

                                Button(
                                    onClick = { onOpenExternal(cachedFile) },
                                    colors = ButtonDefaults.buttonColors(containerColor = brandSpec.accentColor),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("cad_open_external_button")
                                ) {
                                    Icon(Icons.Default.OpenInNew, null, tint = Color.White)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Open in External CAD App", color = Color.White, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
                cadResult is CadLoadResult.Unsupported -> {
                    val u = cadResult as CadLoadResult.Unsupported
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(u.message, color = Color.White, textAlign = TextAlign.Center)
                        Button(onClick = { onOpenExternal(cachedFile) }) {
                            Icon(Icons.Default.OpenInNew, null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Open in External App")
                        }
                    }
                }
            }
        }
    }

    if (showLayersSheet && cadResult is CadLoadResult.Dxf) {
        val drawing = (cadResult as CadLoadResult.Dxf).drawing
        ModalBottomSheet(
            onDismissRequest = { showLayersSheet = false },
            containerColor = Color(0xFF1A1E26)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "CAD Layers (${drawing.layers.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    TextButton(onClick = { hiddenLayers = emptySet() }) {
                        Text("Show All", color = brandSpec.accentColor)
                    }
                }
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp)
                ) {
                    items(drawing.layers, key = { it.name }) { layer ->
                        val isVisible = layer.name !in hiddenLayers
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    hiddenLayers = if (isVisible) hiddenLayers + layer.name else hiddenLayers - layer.name
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isVisible,
                                onCheckedChange = { checked ->
                                    hiddenLayers = if (checked) hiddenLayers - layer.name else hiddenLayers + layer.name
                                }
                            )
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(Color(layer.colorArgb))
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = layer.name,
                                color = Color.White,
                                modifier = Modifier.weight(1f),
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "${layer.entityCount}",
                                color = Color(0xFF9AA0A6),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }

    if (showAciPickerDialog) {
        AciPaletteDialog(
            selectedAci = drawSession.aciIndex,
            onDismiss = { showAciPickerDialog = false },
            onSelectAci = { idx ->
                drawSession = drawSession.copy(aciIndex = idx)
                showAciPickerDialog = false
            }
        )
    }

    if (showTextPromptDialog) {
        CadTextInputDialog(
            initialText = drawSession.textValue,
            onDismiss = {
                pendingTextAnchor = null
                showTextPromptDialog = false
            },
            onConfirm = { entered ->
                val clean = entered.trim()
                val anchor = pendingTextAnchor
                drawSession = drawSession.copy(textValue = clean)
                if (anchor != null && clean.isNotBlank()) {
                    val ready = drawSession.copy(points = listOf(anchor), textValue = clean)
                    ready.buildEntity()?.let { commitDrawnEntity(it) }
                }
                pendingTextAnchor = null
                showTextPromptDialog = false
            }
        )
    }

    if (showAddLineDialog && activeDrawing != null) {
        val defaultStart = pickedCoord?.point ?: activeDrawing.bounds?.let {
            CadPoint(it.centerX, it.centerY)
        } ?: CadPoint(0.0, 0.0)
        AddLineByCoordinatesDialog(
            initialStart = defaultStart,
            onDismiss = { showAddLineDialog = false },
            onAddLine = { startPt, endPt ->
                commitDrawnEntity(
                    DxfEntity.Line(
                        layer = drawSession.layer,
                        colorArgb = drawSession.colorArgb,
                        start = startPt,
                        end = endPt
                    )
                )
                showAddLineDialog = false
            }
        )
    }

    pendingSavePayload?.let { payload ->
        val safeSaveSource = remember(source, payload) {
            when (source) {
                is ViewerDocumentSource.LocalSource -> {
                    if (source.extension.equals("dxf", ignoreCase = true)) source
                    else source.copy(
                        displayName = payload.suggestedFileName,
                        mimeType = "image/vnd.dxf",
                        canOverwriteInPlace = false
                    )
                }
                is ViewerDocumentSource.DriveSource -> {
                    if (source.extension.equals("dxf", ignoreCase = true)) source
                    else source.copy(
                        item = source.item.copy(
                            name = payload.suggestedFileName,
                            mimeType = "image/vnd.dxf"
                        )
                    )
                }
            }
        }
        UnifiedSaveCoordinatorDialog(
            payload = payload,
            source = safeSaveSource,
            driveRepository = driveRepository,
            onDismiss = { pendingSavePayload = null },
            onSaved = { _, _ ->
                hasUnsavedEdits = false
                pendingSavePayload = null
            }
        )
    }
}

@Composable
private fun CadMeasureHudCard(
    measureMode: CadMeasureMode,
    measurePoints: List<CadPoint>,
    areaClosed: Boolean,
    onToggleCloseArea: () -> Unit,
    onUndoPoint: () -> Unit,
    onClear: () -> Unit
) {
    Surface(
        color = Color(0xFF141923).copy(alpha = 0.94f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color(0xFFFBBF24).copy(alpha = 0.65f)),
        modifier = Modifier.testTag("cad_measure_hud")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column {
                when (measureMode) {
                    CadMeasureMode.DISTANCE -> {
                        if (measurePoints.size >= 2) {
                            val r = CadEngine.measureDistance(measurePoints[0], measurePoints[1])
                            Text(
                                text = "DISTANCE L = ${formatCadNum(r.distance)}",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFBBF24)
                            )
                            Text(
                                text = "ΔX: ${formatCadNum(r.deltaX)}  ΔY: ${formatCadNum(r.deltaY)}  ∠ ${String.format(Locale.US, "%.1f°", r.angleDeg)}",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = Color.White
                            )
                        } else if (measurePoints.size == 1) {
                            Text(
                                text = "Tap 2nd point (or drag with loupe)",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFFBBF24)
                            )
                        } else {
                            Text(
                                text = "Distance: Tap 1st point on drawing",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White
                            )
                        }
                    }
                    CadMeasureMode.POLYLINE -> {
                        if (measurePoints.size >= 2) {
                            val res = CadEngine.measurePolylineLength(measurePoints, closed = false)
                            Text(
                                text = "POLYLINE L = ${formatCadNum(res.totalLength)}",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFBBF24)
                            )
                            Text(
                                text = "${measurePoints.size} pts • Last seg ${formatCadNum(res.segmentLengths.lastOrNull() ?: 0.0)}",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = Color.White
                            )
                        } else {
                            Text(
                                text = if (measurePoints.isEmpty()) "Polyline: Tap points along path" else "Tap next vertex...",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFFBBF24)
                            )
                        }
                    }
                    CadMeasureMode.AREA -> {
                        if (measurePoints.size >= 3) {
                            val res = CadEngine.measurePolygonArea(measurePoints)
                            Text(
                                text = "AREA = ${formatCadNum(res.area)}",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFBBF24)
                            )
                            Text(
                                text = "Perimeter ${formatCadNum(res.perimeter)} • ${measurePoints.size} vertices",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = Color.White
                            )
                        } else {
                            Text(
                                text = "Closed Area: Tap ${3 - measurePoints.size} more vertex(es)",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFFBBF24)
                            )
                        }
                    }
                    CadMeasureMode.ANGLE -> {
                        if (measurePoints.size >= 3) {
                            val deg = CadEngine.measureAngleDeg(measurePoints[0], measurePoints[1], measurePoints[2])
                            Text(
                                text = "ANGLE = ${String.format(Locale.US, "%.2f°", deg)}",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFBBF24)
                            )
                            Text(
                                text = "Vertex (${formatCadNum(measurePoints[1].x)}, ${formatCadNum(measurePoints[1].y)})",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = Color.White
                            )
                        } else {
                            val stepHint = when (measurePoints.size) {
                                0 -> "Angle: Tap 1st arm point"
                                1 -> "Tap vertex corner point"
                                else -> "Tap 2nd arm point"
                            }
                            Text(stepHint, style = MaterialTheme.typography.labelMedium, color = Color(0xFFFBBF24))
                        }
                    }
                }
            }

            if (measureMode == CadMeasureMode.AREA && measurePoints.size >= 3) {
                Surface(
                    color = if (areaClosed) Color(0xFFFBBF24).copy(alpha = 0.25f) else Color.White.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onToggleCloseArea)
                        .testTag("cad_measure_close_area_btn")
                ) {
                    Text(
                        text = if (areaClosed) "Closed" else "Close",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFFBBF24),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
            }

            if (measurePoints.isNotEmpty()) {
                IconButton(
                    onClick = onUndoPoint,
                    modifier = Modifier.testTag("cad_measure_undo_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo measure point", tint = Color.White, modifier = Modifier.size(16.dp))
                }
                IconButton(
                    onClick = onClear,
                    modifier = Modifier.testTag("cad_measure_clear_btn")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Clear measure", tint = Color(0xFF9AA0A6), modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun AciPaletteDialog(
    selectedAci: Int,
    onDismiss: () -> Unit,
    onSelectAci: (Int) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("AutoCAD ACI Color ($selectedAci)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Standard Colors (1–7)", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CadDrawSession.QUICK_ACI_SWATCHES.forEach { (aci, name) ->
                        val color = Color(CadEngine.aciToArgb(aci))
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (aci == selectedAci) 2.5.dp else 1.dp,
                                    color = if (aci == selectedAci) Color(0xFF34D399) else Color.Gray,
                                    shape = CircleShape
                                )
                                .clickable { onSelectAci(aci) }
                        )
                    }
                }
                Text("Full 256-Color ACI Grid", style = MaterialTheme.typography.labelMedium)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(8),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                ) {
                    items((1..255).toList()) { aci ->
                        val color = Color(CadEngine.aciToArgb(aci))
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(color)
                                .border(
                                    width = if (aci == selectedAci) 2.dp else 0.5.dp,
                                    color = if (aci == selectedAci) Color.White else Color.Black.copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(4.dp)
                                )
                                .clickable { onSelectAci(aci) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun CadTextInputDialog(
    initialText: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var value by remember(initialText) { mutableStateOf(initialText) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("CAD Text Label") },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                label = { Text("Annotation text") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(value) },
                enabled = value.isNotBlank()
            ) {
                Text("Place Text")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun CadModeChip(
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accentColor: Color,
    tag: String,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        leadingIcon = {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
        },
        label = { Text(label, fontSize = 12.sp) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = accentColor.copy(alpha = 0.24f),
            selectedLabelColor = Color.White,
            selectedLeadingIconColor = accentColor,
            containerColor = Color(0xFF1E2430),
            labelColor = Color(0xFFD1D5DB),
            iconColor = Color(0xFF9CA3AF)
        ),
        modifier = Modifier.testTag(tag)
    )
}

@Composable
private fun AddLineByCoordinatesDialog(
    initialStart: CadPoint,
    onDismiss: () -> Unit,
    onAddLine: (CadPoint, CadPoint) -> Unit
) {
    var x1Text by remember { mutableStateOf(formatCadNum(initialStart.x)) }
    var y1Text by remember { mutableStateOf(formatCadNum(initialStart.y)) }
    var x2Text by remember { mutableStateOf(formatCadNum(initialStart.x + 10.0)) }
    var y2Text by remember { mutableStateOf(formatCadNum(initialStart.y)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Line by Coordinates") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = x1Text,
                        onValueChange = { x1Text = it },
                        label = { Text("Start X") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = y1Text,
                        onValueChange = { y1Text = it },
                        label = { Text("Start Y") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = x2Text,
                        onValueChange = { x2Text = it },
                        label = { Text("End X") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = y2Text,
                        onValueChange = { y2Text = it },
                        label = { Text("End Y") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val x1 = x1Text.toDoubleOrNull()
                    val y1 = y1Text.toDoubleOrNull()
                    val x2 = x2Text.toDoubleOrNull()
                    val y2 = y2Text.toDoubleOrNull()
                    if (x1 != null && y1 != null && x2 != null && y2 != null) {
                        onAddLine(CadPoint(x1, y1), CadPoint(x2, y2))
                    }
                }
            ) {
                Text("Add Line")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

private fun formatCadNum(value: Double): String {
    if (!value.isFinite()) return "0.000"
    return String.format(Locale.US, "%.3f", value)
}

private fun renderDxfToBitmap(
    drawing: DxfDrawing,
    hiddenLayers: Set<String>,
    width: Int,
    height: Int
): Bitmap {
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bmp)
    canvas.drawColor(android.graphics.Color.WHITE)
    val bounds = drawing.bounds ?: return bmp
    val padding = 60f
    val scale = minOf(
        (width - padding * 2) / bounds.width.toFloat(),
        (height - padding * 2) / bounds.height.toFloat()
    )
    val cx = width / 2f
    val cy = height / 2f

    fun sx(x: Double) = cx + ((x - bounds.centerX) * scale).toFloat()
    fun sy(y: Double) = cy - ((y - bounds.centerY) * scale).toFloat()

    val paint = NativePaint(NativePaint.ANTI_ALIAS_FLAG).apply {
        style = NativePaint.Style.STROKE
        strokeWidth = 2.5f
    }

    for (entity in drawing.entities) {
        if (entity.layer in hiddenLayers) continue
        paint.color = CadEngine.adaptColorForBackground(entity.colorArgb, isDarkBg = false)
        paint.style = NativePaint.Style.STROKE
        when (entity) {
            is DxfEntity.Line -> canvas.drawLine(sx(entity.start.x), sy(entity.start.y), sx(entity.end.x), sy(entity.end.y), paint)
            is DxfEntity.Polyline -> if (entity.points.size >= 2) {
                val p = android.graphics.Path()
                p.moveTo(sx(entity.points[0].x), sy(entity.points[0].y))
                for (i in 1 until entity.points.size) {
                    p.lineTo(sx(entity.points[i].x), sy(entity.points[i].y))
                }
                if (entity.closed) p.close()
                canvas.drawPath(p, paint)
            }
            is DxfEntity.Circle -> canvas.drawCircle(sx(entity.center.x), sy(entity.center.y), (entity.radius * scale).toFloat(), paint)
            is DxfEntity.Arc -> {
                val cX = sx(entity.center.x)
                val cY = sy(entity.center.y)
                val r = (entity.radius * scale).toFloat()
                val sweep = ((entity.endAngleDeg - entity.startAngleDeg + 360.0) % 360.0).let { if (it <= 0.001) 360.0 else it }
                canvas.drawArc(NativeRectF(cX - r, cY - r, cX + r, cY + r), -entity.startAngleDeg.toFloat(), -sweep.toFloat(), false, paint)
            }
            is DxfEntity.Ellipse -> {
                val pts = CadEngine.sampleEllipsePoints(entity)
                if (pts.size >= 2) {
                    val p = android.graphics.Path()
                    p.moveTo(sx(pts[0].x), sy(pts[0].y))
                    for (i in 1 until pts.size) p.lineTo(sx(pts[i].x), sy(pts[i].y))
                    p.close()
                    canvas.drawPath(p, paint)
                }
            }
            is DxfEntity.Point -> {
                paint.style = NativePaint.Style.FILL
                canvas.drawCircle(sx(entity.position.x), sy(entity.position.y), 4f, paint)
            }
            is DxfEntity.TextLabel -> {
                paint.style = NativePaint.Style.FILL
                paint.textSize = (entity.height * scale).toFloat().coerceIn(16f, 52f)
                canvas.drawText(entity.text, sx(entity.position.x), sy(entity.position.y), paint)
            }
        }
    }
    return bmp
}
