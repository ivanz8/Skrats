package com.example.skrats.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

    Scaffold(
        containerColor = Color.White,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            // Canvas is the background, fills the whole screen behind toolbars
            // By putting it inside the Scaffold's content Box, it can receive pointer events
            DrawingCanvas(
                viewModel = viewModel,
                modifier = Modifier.fillMaxSize()
            )

            FloatingToolMenu(
                state = state,
                onSetMode = viewModel::setMode,
                onUndo = viewModel::undo,
                onRedo = viewModel::redo,
                onClear = viewModel::clear,
                modifier = Modifier
                    .align(if (isCompact) Alignment.BottomCenter else Alignment.CenterEnd)
                    .padding(16.dp)
                    .then(if (isCompact) Modifier.navigationBarsPadding() else Modifier)
            )
        }
    }
}


@Composable
fun FloatingToolMenu(
    state: DrawingState,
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
                    MenuContent(state, onSetMode, onUndo, onRedo, onClear, isRow = true)
                }
            } else {
                Column(
                    modifier = Modifier.padding(8.dp).width(64.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MenuContent(state, onSetMode, onUndo, onRedo, onClear, isRow = false)
                }
            }
        }
    }
}

@Composable
private fun MenuContent(
    state: DrawingState,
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
            tint = if (state.mode == DrawingMode.Pen) Color(0xFF6200EE) else Color.Black
        )
    }
    IconButton(onClick = { onSetMode(DrawingMode.Eraser) }, modifier = Modifier.size(48.dp)) {
        Icon(
            Icons.Rounded.AutoFixNormal,
            contentDescription = "Eraser",
            modifier = Modifier.size(24.dp),
            tint = if (state.mode == DrawingMode.Eraser) Color(0xFF6200EE) else Color.Black
        )
    }
    if (isRow) {
        VerticalDivider(modifier = Modifier.height(32.dp), color = Color.LightGray)
    } else {
        HorizontalDivider(modifier = Modifier.width(32.dp), color = Color.LightGray)
    }
    IconButton(onClick = onUndo, enabled = state.canUndo, modifier = Modifier.size(48.dp)) {
        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo", modifier = Modifier.size(24.dp), tint = if (state.canUndo) Color.Black else Color.Gray)
    }
    IconButton(onClick = onRedo, enabled = state.canRedo, modifier = Modifier.size(48.dp)) {
        Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo", modifier = Modifier.size(24.dp), tint = if (state.canRedo) Color.Black else Color.Gray)
    }
}

@Composable
fun DrawingCanvas(
    viewModel: DrawingViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val paths = state.paths
    
    // Bitmap cache for completed paths to avoid redrawing everything every frame
    val bitmapState = remember { mutableStateOf<ImageBitmap?>(null) }
    val persistentCanvasState = remember { mutableStateOf<androidx.compose.ui.graphics.Canvas?>(null) }
    val lastProcessedPathsState = remember { mutableStateOf<List<PathData>>(emptyList()) }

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
                    if (bitmapState.value == null ||
                        bitmapState.value!!.width != width ||
                        bitmapState.value!!.height != height
                    ) {
                        if (width > 0 && height > 0) {
                            val newBitmap = ImageBitmap(width, height)
                            bitmapState.value = newBitmap
                            persistentCanvasState.value = androidx.compose.ui.graphics.Canvas(newBitmap)
                            lastProcessedPathsState.value = emptyList() // Force rebuild
                        }
                    }

                    val bitmap = bitmapState.value
                    val pCanvas = persistentCanvasState.value

                    // 2. Update the bitmap cache if the paths list has changed
                    if (bitmap != null && pCanvas != null && lastProcessedPathsState.value !== paths) {
                        val lastPaths = lastProcessedPathsState.value
                        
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
                        lastProcessedPathsState.value = paths
                    }

                    onDrawWithContent {
                        // Read ticker to trigger re-draw without recomposition
                        @Suppress("UNUSED_VARIABLE")
                        val ticker = redrawTicker.intValue
                        
                        // 3. Draw the cached bitmap containing all completed paths
                        bitmap?.let { drawImage(it) }

                        // 4. Draw the local active path being drawn
                        if (isDrawing) {
                            drawPath(
                                path = activePath,
                                color = if (state.mode == DrawingMode.Eraser) Color.White else Color.Black,
                                style = Stroke(
                                    width = if (state.mode == DrawingMode.Eraser) 40f else 5f,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                ),
                                blendMode = if (state.mode == DrawingMode.Eraser) BlendMode.Clear else BlendMode.SrcOver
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
                .padding(16.dp),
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
