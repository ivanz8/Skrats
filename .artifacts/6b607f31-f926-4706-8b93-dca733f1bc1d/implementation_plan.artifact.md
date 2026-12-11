# Implementation Plan - Refine Adaptive UI for Drawing App

Refine the drawing app's UI to be responsive across different screen sizes using `WindowSizeClass`. The layout will switch between a bottom toolbar for compact screens and a side navigation rail for larger screens.

## Proposed Changes

### UI Components

#### [MODIFY] DrawingScreen.kt(file:///C:/Users/Administrator/AndroidStudioProjects/Skrats/app/src/main/java/com/example/skrats/ui/DrawingScreen.kt)
- Remove `ListDetailPaneScaffold`.
- Implement `DrawingScreen` using `currentWindowSizeClass()`.
- Create `ResponsiveToolbar` that adapts based on the width size class.
- Use `Scaffold` to host the toolbar and the `DrawingCanvas`.
- Add Pen/Eraser modes with active state indicators.
- Add Undo, Redo, and Clear actions.
- Ensure minimalist and clean design.

#### [MODIFY] DrawingViewModel.kt(file:///C:/Users/Administrator/AndroidStudioProjects/Skrats/app/src/main/java/com/example/skrats/ui/DrawingViewModel.kt)
- Add `setMode(DrawingMode)` to explicitly set Pen or Eraser.
- (Optional) Clean up state if necessary.

## Verification Plan

### Automated Tests
- Run existing tests (if any) to ensure no regressions in drawing logic.
- Add a simple UI test to check if the toolbar responds to window size changes (if possible in this environment).

### Manual Verification
- Preview the `DrawingScreen` with different device configurations (Phone, Tablet).
- Verify Pen/Eraser toggle states.
- Verify Undo/Redo/Clear functionality.
