package com.sgr.utilitytools_v1.util;

import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.TextInputControl;
import javafx.scene.control.Tooltip;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.stage.Screen;
import javafx.stage.Stage;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Comportamento da janela sem decoração: arrastar só pela barra superior, duplo clique para maximizar e
 * maximizar/restaurar respeitando a barra de tarefas.
 *
 * <p>O {@code Stage.setMaximized(true)} de uma janela UNDECORATED costuma cobrir a barra de tarefas do Windows;
 * por isso a maximização aqui usa a área útil da tela ({@link Screen#getVisualBounds()}).
 */
public final class WindowControls {

    private static final System.Logger LOG = System.getLogger(WindowControls.class.getName());

    /** Tamanho/posição de antes de maximizar; presença na mapa = janela maximizada. */
    private static final Map<Stage, Rectangle2D> RESTORE_BOUNDS = new WeakHashMap<>();

    private WindowControls() {}

    public static boolean isMaximized(Stage stage) {
        return RESTORE_BOUNDS.containsKey(stage) || stage.isMaximized();
    }

    public static void toggleMaximize(Stage stage) {
        if (isMaximized(stage)) {
            restore(stage);
        } else {
            maximize(stage);
        }
    }

    public static void maximize(Stage stage) {
        if (RESTORE_BOUNDS.containsKey(stage)) return;
        RESTORE_BOUNDS.put(stage, new Rectangle2D(stage.getX(), stage.getY(), stage.getWidth(), stage.getHeight()));

        Screen screen = Screen.getScreensForRectangle(stage.getX(), stage.getY(), stage.getWidth(), stage.getHeight())
                .stream().findFirst().orElse(Screen.getPrimary());
        Rectangle2D area = screen.getVisualBounds();
        stage.setX(area.getMinX());
        stage.setY(area.getMinY());
        stage.setWidth(area.getWidth());
        stage.setHeight(area.getHeight());
    }

    public static void restore(Stage stage) {
        if (stage.isMaximized()) {
            stage.setMaximized(false);
        }
        Rectangle2D previous = RESTORE_BOUNDS.remove(stage);
        if (previous != null) {
            stage.setX(previous.getMinX());
            stage.setY(previous.getMinY());
            stage.setWidth(previous.getWidth());
            stage.setHeight(previous.getHeight());
        }
    }

    /**
     * Habilita mover a janela arrastando {@code dragArea} (a barra superior). Botões e campos de texto dentro da
     * barra não iniciam o arraste. Duplo clique maximiza/restaura; arrastar uma janela maximizada a restaura.
     */
    public static void enableDrag(Stage stage, Node dragArea) {
        final double[] offset = new double[2];
        final boolean[] dragging = {false};

        dragArea.addEventHandler(MouseEvent.MOUSE_PRESSED, e -> {
            dragging[0] = false;
            if (e.getButton() != MouseButton.PRIMARY || isInteractive(e.getTarget(), dragArea)) return;

            if (e.getClickCount() == 2) {
                toggleMaximize(stage);
                return;
            }
            dragging[0] = true;
            offset[0] = e.getScreenX() - stage.getX();
            offset[1] = e.getScreenY() - stage.getY();
        });

        dragArea.addEventHandler(MouseEvent.MOUSE_DRAGGED, e -> {
            if (!dragging[0]) return;

            if (isMaximized(stage)) {
                // Restaura mantendo o cursor na mesma proporção horizontal da barra.
                double ratio = e.getScreenX() <= stage.getX() ? 0 : (e.getScreenX() - stage.getX()) / stage.getWidth();
                restore(stage);
                offset[0] = stage.getWidth() * ratio;
                offset[1] = Math.min(offset[1], 20);
            }
            stage.setX(e.getScreenX() - offset[0]);
            stage.setY(e.getScreenY() - offset[1]);
        });

        dragArea.addEventHandler(MouseEvent.MOUSE_RELEASED, e -> dragging[0] = false);
    }

    private static boolean isInteractive(Object target, Node dragArea) {
        Node node = target instanceof Node n ? n : null;
        while (node != null && node != dragArea) {
            if (node instanceof ButtonBase || node instanceof TextInputControl) {
                return true;
            }
            node = node.getParent();
        }
        return false;
    }

    /** Troca o ícone/dica do botão de maximizar conforme o estado atual da janela. */
    public static void refreshMaximizeButton(Stage stage, Button button) {
        if (button == null) return;
        boolean maximized = isMaximized(stage);
        if (button.getTooltip() == null) {
            button.setTooltip(new Tooltip());
        }
        button.getTooltip().setText(maximized ? "Restaurar" : "Maximizar");
        if (button.getGraphic() instanceof FontIcon icon) {
            try {
                icon.setIconLiteral(maximized ? "far-clone" : "far-square");
            } catch (RuntimeException e) {
                LOG.log(System.Logger.Level.DEBUG, "Ícone de restaurar indisponível; mantendo o atual", e);
            }
        }
    }
}
