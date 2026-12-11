package com.example.skrats.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.window.core.layout.WindowSizeClass
import com.example.skrats.ui.theme.SkratsTheme

/**
 * Main screen for the drawing application.
 * Adapts its layout based on the window size class.
 */
@Composable
fun DrawingScreen(
    viewModel: DrawingViewModel = viewModel()
) {
    val adaptiveInfo = currentWindowAdaptiveInfoV2()
    val windowSizeClass = adaptiveInfo.windowSizeClass
    
    // Check if the screen is compact (typically phones in portrait)
    val isCompact = !windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Size panel for the selected tool; shown when a tool is pressed, hidden when drawing starts
    var showSizePanel by remember { mutableStateOf(false) }

    // Credit / donation dialogs. No extra buttons on the drawing UI:
    // About opens by tapping the Pen/Eraser label; the thank-you shows once, on the 5th launch.
    var showAbout by rememberSaveable { mutableStateOf(false) }
    var showThanks by rememberSaveable { mutableStateOf(false) }
    var launchCounted by rememberSaveable { mutableStateOf(false) } // survives rotation, resets on a fresh launch
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        if (!launchCounted) {
            launchCounted = true
            if (recordLaunchAndShouldThank(context)) showThanks = true
        }
    }
    if (showThanks) {
        ThankYouDialog(
            onSupport = {
                showThanks = false
                showAbout = true
            },
            onDismiss = { showThanks = false }
        )
    }
    if (showAbout) {
        AboutDialog(onDismiss = { showAbout = false })
    }

    Scaffold(
        containerColor = Color.White,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            // Canvas is the background, fills the whole screen behind toolbars
            // By putting it inside the Scaffold's content Box, it can receive pointer events
            DrawingCanvas(
                viewModel = viewModel,
                modifier = Modifier.fillMaxSize(),
                onDrawStart = { showSizePanel = false },
                onModeLabelClick = { showAbout = true }
            )

            val sizePanel: @Composable () -> Unit = {
                if (showSizePanel) {
                    if (state.mode == DrawingMode.Pen) {
                        BrushSizePanel(
                            label = "Pen size",
                            size = state.penSize,
                            range = PEN_SIZE_RANGE,
                            isEraser = false,
                            onSizeChange = viewModel::setPenSize
                        )
                    } else {
                        BrushSizePanel(
                            label = "Eraser size",
                            size = state.eraserSize,
                            range = ERASER_SIZE_RANGE,
                            isEraser = true,
                            onSizeChange = viewModel::setEraserSize
                        )
                    }
                }
            }
            val toolMenu: @Composable () -> Unit = {
                FloatingToolMenu(
                    mode = state.mode,
                    canUndo = state.canUndo,
                    canRedo = state.canRedo,
                    // Pressing a tool selects it and shows its size; pressing the selected tool again toggles the panel
                    onSetMode = { newMode ->
                        if (state.mode == newMode) {
                            showSizePanel = !showSizePanel
                        } else {
                            viewModel.setMode(newMode)
                            showSizePanel = true
                        }
                    },
                    onUndo = viewModel::undo,
                    onRedo = viewModel::redo,
                    onClear = viewModel::clear
                )
            }

            if (isCompact) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp)
                        .navigationBarsPadding(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    sizePanel()
                    toolMenu()
                }
            } else {
                Row(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    sizePanel()
                    toolMenu()
                }
            }
        }
    }
}


@Composable
fun FloatingToolMenu(
    mode: DrawingMode,
    canUndo: Boolean,
    canRedo: Boolean,
    onSetMode: (DrawingMode) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val adaptiveInfo = currentWindowAdaptiveInfoV2()
    val isCompact = !adaptiveInfo.windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
    Surface(
        modifier = modifier.wrapContentSize(Alignment.Center),
        color = Color(0xFFF5F5F5), // Light Gray
        shape = MaterialTheme.shapes.extraLarge,
        shadowElevation = 8.dp
    ) {
        CompositionLocalProvider(LocalContentColor provides Color.Black) {
            if (isCompact) {
                Row(
                    modifier = Modifier.padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MenuContent(mode, canUndo, canRedo, onSetMode, onUndo, onRedo, onClear, isRow = true)
                }
            } else {
                Column(
                    modifier = Modifier.padding(8.dp).width(64.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MenuContent(mode, canUndo, canRedo, onSetMode, onUndo, onRedo, onClear, isRow = false)
                }
            }
        }
    }
}

@Composable
private fun MenuContent(
    mode: DrawingMode,
    canUndo: Boolean,
    canRedo: Boolean,
    onSetMode: (DrawingMode) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onClear: () -> Unit,
    isRow: Boolean
) {
    IconButton(onClick = onClear, modifier = Modifier.size(48.dp)) {
        Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear All", modifier = Modifier.size(24.dp))
    }
    if (isRow) {
        VerticalDivider(modifier = Modifier.height(32.dp), color = Color.LightGray)
    } else {
        HorizontalDivider(modifier = Modifier.width(32.dp), color = Color.LightGray)
    }
    IconButton(onClick = { onSetMode(DrawingMode.Pen) }, modifier = Modifier.size(48.dp)) {
        Icon(
            Icons.Rounded.Edit,
            contentDescription = "Pen",
            modifier = Modifier.size(24.dp),
            tint = if (mode == DrawingMode.Pen) Color(0xFF6200EE) else Color.Black
        )
    }
    IconButton(onClick = { onSetMode(DrawingMode.Eraser) }, modifier = Modifier.size(48.dp)) {
        Icon(
            Icons.Rounded.AutoFixNormal,
            contentDescription = "Eraser",
            modifier = Modifier.size(24.dp),
            tint = if (mode == DrawingMode.Eraser) Color(0xFF6200EE) else Color.Black
        )
    }
    if (isRow) {
        VerticalDivider(modifier = Modifier.height(32.dp), color = Color.LightGray)
    } else {
        HorizontalDivider(modifier = Modifier.width(32.dp), color = Color.LightGray)
    }
    IconButton(onClick = onUndo, enabled = canUndo, modifier = Modifier.size(48.dp)) {
        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo", modifier = Modifier.size(24.dp), tint = if (canUndo) Color.Black else Color.Gray)
    }
    IconButton(onClick = onRedo, enabled = canRedo, modifier = Modifier.size(48.dp)) {
        Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo", modifier = Modifier.size(24.dp), tint = if (canRedo) Color.Black else Color.Gray)
    }
}

/**
 * Panel with a live preview dot (drawn at the real stroke size) and a slider to adjust it.
 */
@Composable
private fun BrushSizePanel(
    label: String,
    size: Float,
    range: ClosedFloatingPointRange<Float>,
    isEraser: Boolean,
    onSizeChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val previewBox = 64.dp
    val density = LocalDensity.current
    // Stroke widths are in pixels, so convert to dp to show the true on-screen size
    val dotDiameter = maxOf(minOf(with(density) { size.toDp() }, previewBox), 2.dp)

    Surface(
        modifier = modifier.width(280.dp),
        color = Color(0xFFF5F5F5),
        shape = MaterialTheme.shapes.extraLarge,
        shadowElevation = 8.dp
    ) {
        CompositionLocalProvider(LocalContentColor provides Color.Black) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(modifier = Modifier.size(previewBox), contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(dotDiameter)
                            .background(if (isEraser) Color.White else Color.Black, CircleShape)
                            .then(if (isEraser) Modifier.border(1.dp, Color.Gray, CircleShape) else Modifier)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$label: ${size.toInt()}",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Slider(
                        value = size,
                        onValueChange = onSizeChange,
                        valueRange = range
                    )
                }
            }
        }
    }
}

/**
 * Plain (non-Compose-state) holder for the off-screen bitmap that caches completed strokes.
 * Mutated only inside drawWithCache, so it must not trigger recomposition.
 */
private class StrokeCache {
    var bitmap: ImageBitmap? = null
    var canvas: androidx.compose.ui.graphics.Canvas? = null
    var paths: List<PathData> = emptyList()
}

@Composable
fun DrawingCanvas(
    viewModel: DrawingViewModel,
    modifier: Modifier = Modifier,
    onDrawStart: () -> Unit = {},
    onModeLabelClick: () -> Unit = {}
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val paths = state.paths
    val penSize = state.penSize
    val eraserSize = state.eraserSize
    
    // Bitmap cache for completed paths to avoid redrawing everything every frame
    val cache = remember { StrokeCache() }

    // Local state for the path currently being drawn to ensure zero-latency
    val activePath = remember { Path() }
    val redrawTicker = remember { mutableIntStateOf(0) }
    var isDrawing by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown().also { it.consume() }
                    activePath.reset()
                    activePath.moveTo(down.position.x, down.position.y)
                    isDrawing = true
                    onDrawStart()
                    redrawTicker.intValue++
                    
                    while (true) {
                        val event = awaitPointerEvent()
                        val anyPressed = event.changes.any { it.pressed }
                        if (anyPressed) {
                            val change = event.changes.first()
                            activePath.lineTo(change.position.x, change.position.y)
                            redrawTicker.intValue++
                            change.consume()
                        } else {
                            break
                        }
                    }
                    
                    // Create a copy of the path to store in the ViewModel
                    val pathCopy = Path().apply {
                        addPath(activePath)
                    }
                    viewModel.addPath(pathCopy)
                    
                    isDrawing = false
                    activePath.reset()
                    redrawTicker.intValue++
                }
            }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .drawWithCache {
                    val width = size.width.toInt()
                    val height = size.height.toInt()

                    // 1. Initialize or resize bitmap cache if canvas size changes
                    if (cache.bitmap == null ||
                        cache.bitmap!!.width != width ||
                        cache.bitmap!!.height != height
                    ) {
                        if (width > 0 && height > 0) {
                            val newBitmap = ImageBitmap(width, height)
                            cache.bitmap = newBitmap
                            cache.canvas = androidx.compose.ui.graphics.Canvas(newBitmap)
                            cache.paths = emptyList() // Force rebuild
                        }
                    }

                    val bitmap = cache.bitmap
                    val pCanvas = cache.canvas

                    // 2. Update the bitmap cache if the paths list has changed
                    if (bitmap != null && pCanvas != null && cache.paths !== paths) {
                        val lastPaths = cache.paths
                        
                        // Optimization: Shared paint for drawing to the off-screen bitmap
                        val paint = Paint().apply {
                            style = PaintingStyle.Stroke
                            strokeCap = StrokeCap.Round
                            strokeJoin = StrokeJoin.Round
                        }

                        fun drawPathToCache(pd: PathData) {
                            paint.color = pd.color
                            paint.strokeWidth = pd.strokeWidth
                            paint.blendMode = if (pd.isEraser) BlendMode.Clear else BlendMode.SrcOver
                            pCanvas.drawPath(pd.path, paint)
                        }

                        if (paths.size == lastPaths.size + 1 &&
                            (lastPaths.isEmpty() || paths.subList(0, lastPaths.size) == lastPaths)) {
                            // Incremental update: A new path was added (normal finish or redo)
                            drawPathToCache(paths.last())
                        } else {
                            // Full rebuild: Required for Undo, Clear, or unexpected history changes
                            pCanvas.drawRect(
                                0f, 0f, size.width, size.height,
                                Paint().apply { blendMode = BlendMode.Clear }
                            )
                            paths.forEach { drawPathToCache(it) }
                        }
                        cache.paths = paths
                    }

                    // Built once per cache pass so the draw lambda does not allocate on every frame
                    val penStroke = Stroke(width = penSize, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    val eraserStroke = Stroke(width = eraserSize, cap = StrokeCap.Round, join = StrokeJoin.Round)

                    onDrawWithContent {
                        // Read ticker to trigger re-draw without recomposition
                        @Suppress("UNUSED_VARIABLE")
                        val ticker = redrawTicker.intValue
                        
                        // 3. Draw the cached bitmap containing all completed paths
                        bitmap?.let { drawImage(it) }

                        // 4. Draw the local active path being drawn
                        if (isDrawing) {
                            val isEraser = state.mode == DrawingMode.Eraser
                            drawPath(
                                path = activePath,
                                color = if (isEraser) Color.White else Color.Black,
                                style = if (isEraser) eraserStroke else penStroke,
                                blendMode = if (isEraser) BlendMode.Clear else BlendMode.SrcOver
                            )
                        }
                    }
                }
        ) {
            // Content is handled by drawWithCache
        }
        
        // Mode indicator in the corner for a minimalist look
        Surface(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(16.dp)
                .clip(MaterialTheme.shapes.medium)
                .clickable(
                    onClickLabel = "About Skrats",
                    onClick = onModeLabelClick
                ),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f),
            shape = MaterialTheme.shapes.medium
        ) {
            Text(
                text = if (state.mode == DrawingMode.Pen) "Pen" else "Eraser",
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@Preview(showBackground = true, showSystemUi = true, device = Devices.PIXEL_7)
@Composable
fun DrawingScreenCompactPreview() {
    SkratsTheme {
        DrawingScreen()
    }
}

@Preview(showBackground = true, showSystemUi = true, device = Devices.TABLET)
@Composable
fun DrawingScreenExpandedPreview() {
    SkratsTheme {
        DrawingScreen()
    }
}

@Preview(showBackground = true, showSystemUi = true, device = "spec:width=1280dp,height=800dp,dpi=240")
@Composable
fun DrawingScreenLargeTabletPreview() {
    SkratsTheme {
        DrawingScreen()
    }
}
