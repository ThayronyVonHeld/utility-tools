package com.sgr.utilitytools_v1.util;


import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.scene.input.MouseEvent;
import javafx.stage.Stage;

public class WindowResizeHelper {

    private static final double BORDER = 6;

    private final Stage stage;
    private final Scene scene;

    private boolean resizing = false;

    private boolean left, right, top, bottom;

    private double mouseX, mouseY;
    private double initialX, initialY;
    private double initialWidth, initialHeight;

    public WindowResizeHelper(Stage stage, Scene scene) {
        this.stage = stage;
        this.scene = scene;

        stage.setResizable(true);

        scene.addEventFilter(MouseEvent.MOUSE_MOVED, this::handleMouseMoved);
        scene.addEventFilter(MouseEvent.MOUSE_PRESSED, this::handleMousePressed);
        scene.addEventFilter(MouseEvent.MOUSE_DRAGGED, this::handleMouseDragged);
        scene.addEventFilter(MouseEvent.MOUSE_RELEASED, this::handleMouseReleased);
    }

    private void detectEdge(MouseEvent event) {
        double x = event.getSceneX();
        double y = event.getSceneY();

        left = x <= BORDER;
        right = x >= scene.getWidth() - BORDER;
        top = y <= BORDER;
        bottom = y >= scene.getHeight() - BORDER;
    }

    private void handleMouseMoved(MouseEvent event) {
        if (stage.isMaximized() || resizing) {
            scene.setCursor(Cursor.DEFAULT);
            return;
        }

        detectEdge(event);

        if ((left && top) || (right && bottom)) {
            scene.setCursor(Cursor.NW_RESIZE);
        } else if ((right && top) || (left && bottom)) {
            scene.setCursor(Cursor.NE_RESIZE);
        } else if (left || right) {
            scene.setCursor(Cursor.H_RESIZE);
        } else if (top || bottom) {
            scene.setCursor(Cursor.V_RESIZE);
        } else {
            scene.setCursor(Cursor.DEFAULT);
        }
    }

    private void handleMousePressed(MouseEvent event) {
        if (stage.isMaximized()) return;

        detectEdge(event);

        if (!left && !right && !top && !bottom) return;

        resizing = true;

        mouseX = event.getScreenX();
        mouseY = event.getScreenY();

        initialX = stage.getX();
        initialY = stage.getY();

        initialWidth = stage.getWidth();
        initialHeight = stage.getHeight();

        event.consume();
    }

    private void handleMouseDragged(MouseEvent event) {
        if (!resizing) return;

        double dx = event.getScreenX() - mouseX;
        double dy = event.getScreenY() - mouseY;

        double minWidth = stage.getMinWidth();
        double minHeight = stage.getMinHeight();

        double newWidth = initialWidth;
        double newHeight = initialHeight;
        double newX = initialX;
        double newY = initialY;

        if (right) {
            newWidth = Math.max(minWidth, initialWidth + dx);
        }

        if (bottom) {
            newHeight = Math.max(minHeight, initialHeight + dy);
        }

        if (left) {
            newWidth = Math.max(minWidth, initialWidth - dx);
            newX = initialX + initialWidth - newWidth;
        }

        if (top) {
            newHeight = Math.max(minHeight, initialHeight - dy);
            newY = initialY + initialHeight - newHeight;
        }

        stage.setX(newX);
        stage.setY(newY);
        stage.setWidth(newWidth);
        stage.setHeight(newHeight);

        event.consume();
    }

    private void handleMouseReleased(MouseEvent event) {
        resizing = false;
    }


    public static void enableWindowDrag(Stage stage, Scene dragArea) {

        final double[] offsetX = {0};
        final double[] offsetY = {0};

        dragArea.setOnMousePressed(event -> {
            if (stage.isMaximized()) return;

            offsetX[0] = event.getScreenX() - stage.getX();
            offsetY[0] = event.getScreenY() - stage.getY();
        });

        dragArea.setOnMouseDragged(event -> {
            if (stage.isMaximized()) return;

            stage.setX(event.getScreenX() - offsetX[0]);
            stage.setY(event.getScreenY() - offsetY[0]);
        });
    }

}
