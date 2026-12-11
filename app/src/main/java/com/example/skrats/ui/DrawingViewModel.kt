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

/**
 * State class for the Drawing screen.
 */
data class DrawingState(
    val paths: List<PathData> = emptyList(),
    val mode: DrawingMode = DrawingMode.Pen,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    // Version increments only when paths list changes (Undo/Redo/Finish/Clear)
    val version: Long = 0L
)

class DrawingViewModel : ViewModel() {
    private val _state = MutableStateFlow(DrawingState())
    val state: StateFlow<DrawingState> = _state.asStateFlow()

    private val redoPaths = mutableListOf<PathData>()

    /**
     * Adds a completed path to the list of paths.
     */
    fun addPath(path: Path) {
        val currentState = _state.value
        val pathData = PathData(
            path = path,
            color = if (currentState.mode == DrawingMode.Eraser) Color.White else Color.Black,
            strokeWidth = if (currentState.mode == DrawingMode.Eraser) 40f else 5f,
            isEraser = currentState.mode == DrawingMode.Eraser
        )
        
        _state.update {
            it.copy(
                paths = it.paths + pathData,
                version = it.version + 1
            )
        }
        redoPaths.clear()
        updateUndoRedoStates()
    }

    /**
     * Undoes the last drawing action.
     */
    fun undo() {
        _state.update {
            if (it.paths.isNotEmpty()) {
                val lastPath = it.paths.last()
                redoPaths.add(lastPath)
                it.copy(
                    paths = it.paths.dropLast(1),
                    version = it.version + 1
                )
            } else {
                it
            }
        }
        updateUndoRedoStates()
    }

    /**
     * Redoes the last undone drawing action.
     */
    fun redo() {
        if (redoPaths.isNotEmpty()) {
            val path = redoPaths.removeAt(redoPaths.size - 1)
            _state.update {
                it.copy(
                    paths = it.paths + path,
                    version = it.version + 1
                )
            }
        }
        updateUndoRedoStates()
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
     * Toggles between Pen and Eraser mode.
     */
    fun toggleMode() {
        _state.update {
            val newMode = if (it.mode == DrawingMode.Pen) DrawingMode.Eraser else DrawingMode.Pen
            it.copy(mode = newMode)
        }
    }

    /**
     * Clears the entire canvas.
     */
    fun clear() {
        _state.update {
            it.copy(
                paths = emptyList(),
                version = it.version + 1
            )
        }
        redoPaths.clear()
        updateUndoRedoStates()
    }

    private fun updateUndoRedoStates() {
        _state.update {
            it.copy(
                canUndo = it.paths.isNotEmpty(),
                canRedo = redoPaths.isNotEmpty()
            )
        }
    }
}
