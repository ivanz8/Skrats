package com.example.skrats.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Data class representing a path drawn on the canvas.
 */
data class PathData(
    val path: Path,
    val color: Color = Color.Black,
    val strokeWidth: Float = 5f,
    val isEraser: Boolean = false
)

/**
 * Enum representing the drawing mode.
 */
enum class DrawingMode {
    Pen, Eraser
}

/** Allowed brush sizes in pixels (same unit as PathData.strokeWidth). */
val PEN_SIZE_RANGE = 1f..50f
val ERASER_SIZE_RANGE = 10f..150f

/**
 * State class for the Drawing screen.
 */
data class DrawingState(
    val paths: List<PathData> = emptyList(),
    val mode: DrawingMode = DrawingMode.Pen,
    val penSize: Float = 5f,
    val eraserSize: Float = 40f,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    // Version increments only when paths list changes (Undo/Redo/Finish/Clear)
    val version: Long = 0L
)

class DrawingViewModel : ViewModel() {
    private val _state = MutableStateFlow(DrawingState())
    val state: StateFlow<DrawingState> = _state.asStateFlow()

    /**
     * One undoable step. Storing actions (not full snapshots) keeps memory small:
     * Clear keeps a single reference to the list that was on screen before it.
     */
    private sealed interface HistoryAction {
        data class Add(val stroke: PathData) : HistoryAction
        data class Clear(val previous: List<PathData>) : HistoryAction
    }

    private val undoStack = mutableListOf<HistoryAction>()
    private val redoStack = mutableListOf<HistoryAction>()

    /**
     * Adds a completed path to the list of paths.
     */
    fun addPath(path: Path) {
        val currentState = _state.value
        val pathData = PathData(
            path = path,
            color = if (currentState.mode == DrawingMode.Eraser) Color.White else Color.Black,
            strokeWidth = if (currentState.mode == DrawingMode.Eraser) currentState.eraserSize else currentState.penSize,
            isEraser = currentState.mode == DrawingMode.Eraser
        )
        
        undoStack.add(HistoryAction.Add(pathData))
        redoStack.clear()
        _state.update {
            it.copy(
                paths = it.paths + pathData,
                canUndo = true,
                canRedo = false,
                version = it.version + 1
            )
        }
    }

    /**
     * Undoes the last drawing action.
     */
    fun undo() {
        val action = undoStack.removeLastOrNull() ?: return

        redoStack.add(action)
        _state.update {
            it.copy(
                paths = when (action) {
                    is HistoryAction.Add -> it.paths.dropLast(1)
                    is HistoryAction.Clear -> action.previous
                },
                canUndo = undoStack.isNotEmpty(),
                canRedo = true,
                version = it.version + 1
            )
        }
    }

    /**
     * Redoes the last undone drawing action.
     */
    fun redo() {
        val action = redoStack.removeLastOrNull() ?: return

        undoStack.add(action)
        _state.update {
            it.copy(
                paths = when (action) {
                    is HistoryAction.Add -> it.paths + action.stroke
                    is HistoryAction.Clear -> emptyList()
                },
                canUndo = true,
                canRedo = redoStack.isNotEmpty(),
                version = it.version + 1
            )
        }
    }

    /**
     * Sets the drawing mode (Pen or Eraser).
     */
    fun setMode(mode: DrawingMode) {
        _state.update {
            it.copy(mode = mode)
        }
    }

    /**
     * Sets the pen size. Only affects strokes drawn after the change.
     */
    fun setPenSize(size: Float) {
        _state.update { it.copy(penSize = size.coerceIn(PEN_SIZE_RANGE)) }
    }

    /**
     * Sets the eraser size. Only affects strokes drawn after the change.
     */
    fun setEraserSize(size: Float) {
        _state.update { it.copy(eraserSize = size.coerceIn(ERASER_SIZE_RANGE)) }
    }

    /**
     * Toggles between Pen and Eraser mode.
     */
    fun toggleMode() {
        _state.update {
            val newMode = if (it.mode == DrawingMode.Pen) DrawingMode.Eraser else DrawingMode.Pen
            it.copy(mode = newMode)
        }
    }

    /**
     * Clears the entire canvas. This is an undoable step: Undo restores the cleared drawing.
     */
    fun clear() {
        val previous = _state.value.paths
        if (previous.isEmpty()) return

        undoStack.add(HistoryAction.Clear(previous))
        redoStack.clear()
        _state.update {
            it.copy(
                paths = emptyList(),
                canUndo = true,
                canRedo = false,
                version = it.version + 1
            )
        }
    }
}
