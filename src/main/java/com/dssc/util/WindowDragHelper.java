package com.dssc.util;

import javafx.geometry.Rectangle2D;
import javafx.scene.Cursor;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.ComboBoxBase;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.MouseEvent;
import javafx.stage.Screen;
import javafx.stage.Stage;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Makes the undecorated (custom chrome) windows behave like normal ones.
 *
 * <ul>
 *   <li>Drags the window by its header band (the top 64px).</li>
 *   <li>Resizes it from every edge and corner with the matching cursor,
 *       because an undecorated stage has no OS resize border.</li>
 *   <li>Remembers the maximize / full-screen choice and can re-apply it after
 *       a screen switch, so navigating never restores or iconifies the window
 *       on its own.</li>
 * </ul>
 *
 * A maximized or full-screen window is never dragged or resized.
 */
public class WindowDragHelper {

    /** Height of the draggable header band in the dashboards. */
    private static final double HEADER_HEIGHT = 64;

    /** Thickness of the invisible resize border around the window. */
    private static final double RESIZE_MARGIN = 6;

    private enum Edge {
        NONE, TOP, BOTTOM, LEFT, RIGHT, TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT
    }

    private double dragX;
    private double dragY;
    private boolean dragging;

    private Edge edge = Edge.NONE;
    private boolean resizing;
    private double pressScreenX;
    private double pressScreenY;
    private double pressX;
    private double pressY;
    private double pressWidth;
    private double pressHeight;

    public void makeDraggable(Scene scene, Stage stage) {

        scene.addEventFilter(MouseEvent.MOUSE_MOVED, event -> {

            if (resizing) {
                return;
            }
            scene.setCursor(cursorFor(edgeAt(scene, stage, event)));
        });

        scene.addEventFilter(MouseEvent.MOUSE_EXITED, event -> {

            if (!resizing) {
                scene.setCursor(Cursor.DEFAULT);
            }
        });

        scene.addEventFilter(MouseEvent.MOUSE_PRESSED, event -> {

            // The resize border wins over whatever control sits underneath it.
            edge = edgeAt(scene, stage, event);

            if (edge != Edge.NONE) {
                resizing = true;
                dragging = false;
                pressScreenX = event.getScreenX();
                pressScreenY = event.getScreenY();
                pressX = stage.getX();
                pressY = stage.getY();
                pressWidth = stage.getWidth();
                pressHeight = stage.getHeight();
                return;
            }

            resizing = false;

            if (event.getTarget() instanceof ButtonBase
                    || event.getTarget() instanceof TextInputControl
                    || event.getTarget() instanceof ComboBoxBase<?>) {

                dragging = false;
                return;
            }

            // Only the header band drags the window, and a maximized or
            // full-screen window must not be dragged out of place.
            dragging = event.getSceneY() < HEADER_HEIGHT
                    && !stage.isFullScreen()
                    && !isMaximized(stage);

            dragX = event.getScreenX() - stage.getX();
            dragY = event.getScreenY() - stage.getY();
        });

        scene.addEventFilter(MouseEvent.MOUSE_DRAGGED, event -> {

            if (resizing) {
                resize(stage, event);
                return;
            }

            if (dragging) {
                stage.setX(event.getScreenX() - dragX);
                stage.setY(event.getScreenY() - dragY);
            }
        });

        scene.addEventFilter(MouseEvent.MOUSE_RELEASED, event -> {
            dragging = false;
            resizing = false;
            edge = Edge.NONE;
        });
    }

    // =========================================================
    // RESIZE
    // =========================================================

    private Edge edgeAt(Scene scene, Stage stage, MouseEvent event) {

        if (isMaximized(stage) || stage.isFullScreen() || !stage.isResizable()) {
            return Edge.NONE;
        }

        double width = scene.getWidth();
        double height = scene.getHeight();
        double x = event.getSceneX();
        double y = event.getSceneY();

        boolean left = x <= RESIZE_MARGIN;
        boolean right = x >= width - RESIZE_MARGIN;
        boolean top = y <= RESIZE_MARGIN;
        boolean bottom = y >= height - RESIZE_MARGIN;

        if (top && left) {
            return Edge.TOP_LEFT;
        }
        if (top && right) {
            return Edge.TOP_RIGHT;
        }
        if (bottom && left) {
            return Edge.BOTTOM_LEFT;
        }
        if (bottom && right) {
            return Edge.BOTTOM_RIGHT;
        }
        if (top) {
            return Edge.TOP;
        }
        if (bottom) {
            return Edge.BOTTOM;
        }
        if (left) {
            return Edge.LEFT;
        }
        if (right) {
            return Edge.RIGHT;
        }
        return Edge.NONE;
    }

    private Cursor cursorFor(Edge edge) {

        return switch (edge) {
            case TOP, BOTTOM -> Cursor.V_RESIZE;
            case LEFT, RIGHT -> Cursor.H_RESIZE;
            case TOP_LEFT, BOTTOM_RIGHT -> Cursor.NW_RESIZE;
            case TOP_RIGHT, BOTTOM_LEFT -> Cursor.NE_RESIZE;
            case NONE -> Cursor.DEFAULT;
        };
    }

    private void resize(Stage stage, MouseEvent event) {

        double deltaX = event.getScreenX() - pressScreenX;
        double deltaY = event.getScreenY() - pressScreenY;

        double minWidth = Math.max(stage.getMinWidth(), 320);
        double minHeight = Math.max(stage.getMinHeight(), 240);

        boolean fromLeft = edge == Edge.LEFT || edge == Edge.TOP_LEFT || edge == Edge.BOTTOM_LEFT;
        boolean fromRight = edge == Edge.RIGHT || edge == Edge.TOP_RIGHT || edge == Edge.BOTTOM_RIGHT;
        boolean fromTop = edge == Edge.TOP || edge == Edge.TOP_LEFT || edge == Edge.TOP_RIGHT;
        boolean fromBottom = edge == Edge.BOTTOM || edge == Edge.BOTTOM_LEFT
                || edge == Edge.BOTTOM_RIGHT;

        double newX = pressX;
        double newY = pressY;
        double newWidth = pressWidth;
        double newHeight = pressHeight;

        if (fromLeft) {
            newWidth = pressWidth - deltaX;
            newX = pressX + deltaX;
        } else if (fromRight) {
            newWidth = pressWidth + deltaX;
        }

        if (fromTop) {
            newHeight = pressHeight - deltaY;
            newY = pressY + deltaY;
        } else if (fromBottom) {
            newHeight = pressHeight + deltaY;
        }

        if (newWidth < minWidth) {
            if (fromLeft) {
                newX = pressX + (pressWidth - minWidth);
            }
            newWidth = minWidth;
        }

        if (newHeight < minHeight) {
            if (fromTop) {
                newY = pressY + (pressHeight - minHeight);
            }
            newHeight = minHeight;
        }

        stage.setX(newX);
        stage.setY(newY);
        stage.setWidth(newWidth);
        stage.setHeight(newHeight);
    }

    // =========================================================
    // MAXIMIZE / FULL SCREEN STATE
    // =========================================================

    /** Window bounds to go back to when a maximized window is restored. */
    private record Bounds(double x, double y, double width, double height) {
    }

    /**
     * The window state the user last asked for, per stage.
     *
     * The sequence is tracked here instead of in the stage, because an
     * undecorated stage reports isMaximized() inconsistently after its scene
     * is replaced: the flag can stay true while the window is visibly
     * restored, and then the maximize button has nothing to toggle.
     */
    private static final Map<Stage, Bounds> NORMAL_BOUNDS = new WeakHashMap<>();
    private static final Map<Stage, Boolean> MAXIMIZED_STATE = new WeakHashMap<>();
    private static final Map<Stage, Boolean> FULL_SCREEN_STATE = new WeakHashMap<>();

    private static final double DEFAULT_WIDTH = 1190;
    private static final double DEFAULT_HEIGHT = 650;
    private static final double MINIMUM_WIDTH = 480;
    private static final double MINIMUM_HEIGHT = 360;

    /**
     * Swaps the window content without resizing, recentring or un-maximizing
     * the window. Every screen switch (login to registration, login to
     * dashboard, logout) goes through here.
     */
    public static void replaceContent(Stage stage, Parent root) {

        if (stage == null || root == null) {
            return;
        }

        Rectangle2D screen = screenBounds(stage);

        double width = stage.getWidth() > 0
                ? stage.getWidth()
                : DEFAULT_WIDTH;
        double height = stage.getHeight() > 0
                ? stage.getHeight()
                : DEFAULT_HEIGHT;

        // Never grow the window past the screen it sits on.
        width = Math.max(MINIMUM_WIDTH, Math.min(width, screen.getWidth()));
        height = Math.max(MINIMUM_HEIGHT, Math.min(height, screen.getHeight()));

        Scene scene = new Scene(root, width, height);

        new WindowDragHelper().makeDraggable(scene, stage);

        stage.setScene(scene);
        stage.setWidth(width);
        stage.setHeight(height);

        restoreState(stage);
    }

    /** True when the user maximized the window with the title-bar button. */
    public static boolean isMaximized(Stage stage) {
        return stage != null && Boolean.TRUE.equals(MAXIMIZED_STATE.get(stage));
    }

    /** Maximize / restore, remembering the choice for later screen switches. */
    public static void toggleMaximize(Stage stage) {

        if (stage == null) {
            return;
        }

        if (isMaximized(stage)) {
            restoreDown(stage);
        } else {
            maximize(stage);
        }
    }

    private static void maximize(Stage stage) {

        if (stage.isFullScreen()) {
            stage.setFullScreen(false);
        }

        if (!isMaximized(stage)) {
            NORMAL_BOUNDS.put(stage, new Bounds(
                    stage.getX(),
                    stage.getY(),
                    stage.getWidth(),
                    stage.getHeight()
            ));
        }

        MAXIMIZED_STATE.put(stage, true);
        FULL_SCREEN_STATE.put(stage, false);

        applyMaximizedBounds(stage);
    }

    private static void restoreDown(Stage stage) {

        MAXIMIZED_STATE.put(stage, false);

        Bounds saved = NORMAL_BOUNDS.get(stage);

        if (saved == null) {
            stage.centerOnScreen();
            return;
        }

        stage.setX(saved.x());
        stage.setY(saved.y());
        stage.setWidth(saved.width());
        stage.setHeight(saved.height());
    }

    /**
     * Fills the screen the window sits on. The visual bounds keep the taskbar
     * visible, which is what the normal OS maximize button does.
     */
    private static void applyMaximizedBounds(Stage stage) {

        Rectangle2D screen = screenBounds(stage);

        stage.setX(screen.getMinX());
        stage.setY(screen.getMinY());
        stage.setWidth(screen.getWidth());
        stage.setHeight(screen.getHeight());
    }

    private static Rectangle2D screenBounds(Stage stage) {

        double width = Math.max(stage.getWidth(), 1);
        double height = Math.max(stage.getHeight(), 1);

        Rectangle2D window =
                new Rectangle2D(stage.getX(), stage.getY(), width, height);

        List<Screen> screens = Screen.getScreensForRectangle(window);
        Screen screen = screens.isEmpty() ? Screen.getPrimary() : screens.get(0);

        return screen.getVisualBounds();
    }

    /** Enter / leave full screen, remembering the choice as well. */
    public static void toggleFullScreen(Stage stage) {

        if (stage == null) {
            return;
        }

        boolean fullScreen = !stage.isFullScreen();

        FULL_SCREEN_STATE.put(stage, fullScreen);

        if (fullScreen) {
            MAXIMIZED_STATE.put(stage, false);
        }

        stage.setFullScreen(fullScreen);
    }

    /**
     * Re-applies the state the user last chose. Call it after swapping the
     * screen content, so switching frames never leaves the window restored or
     * minimized by the window manager.
     */
    public static void restoreState(Stage stage) {

        if (stage == null || !stage.isShowing()) {
            return;
        }

        if (Boolean.TRUE.equals(FULL_SCREEN_STATE.get(stage))) {
            if (!stage.isFullScreen()) {
                stage.setFullScreen(true);
            }
            return;
        }

        if (isMaximized(stage)) {
            applyMaximizedBounds(stage);
        }
    }
}
