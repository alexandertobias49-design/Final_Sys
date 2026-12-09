package com.dssc.util;

import javafx.event.ActionEvent;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.effect.ColorAdjust;
import javafx.scene.effect.Effect;
import javafx.scene.effect.GaussianBlur;
import javafx.scene.paint.Color;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;

import java.io.IOException;
import java.net.URL;
import java.util.function.Consumer;

/**
 * Shows the modern dialog cards (cancel success, reject confirmation).
 *
 * Their FXML root is a full-window scrim with a centred card, so the dialog is
 * a transparent modal stage laid exactly over the owner window: the app behind
 * it is dimmed and blurred, the overlay covers the whole window instead of a
 * floating card, and the scrim's own opacity supplies the dimming.
 */
public final class ModalOverlay {

    private static final double DIM_BRIGHTNESS = -0.35;
    private static final double BLUR_RADIUS = 8;

    private ModalOverlay() {
    }

    /**
     * Loads the dialog at {@code resourcePath}, lets {@code prepare} fill it in
     * before it is shown, then waits until the user closes it.
     *
     * @return the dialog's controller, so the caller can read the result
     * @throws IOException when the FXML is missing or cannot be loaded
     */
    public static <C> C show(String resourcePath, Node anchor, Consumer<C> prepare)
            throws IOException {

        URL location = ModalOverlay.class.getResource(resourcePath);

        if (location == null) {
            throw new IOException("Dialog FXML was not found at " + resourcePath);
        }

        FXMLLoader loader = new FXMLLoader(location);
        Parent root = loader.load();

        C controller = loader.getController();

        if (prepare != null) {
            prepare.accept(controller);
        }

        Stage stage = new Stage();
        stage.initStyle(StageStyle.TRANSPARENT);
        stage.initModality(Modality.WINDOW_MODAL);

        Scene scene = new Scene(root);
        scene.setFill(Color.TRANSPARENT);

        stage.setScene(scene);
        stage.setResizable(false);

        Window owner = ownerOf(anchor);
        Node ownerRoot = null;
        Effect previousEffect = null;

        if (owner != null) {
            stage.initOwner(owner);

            ownerRoot = anchor.getScene().getRoot();
            previousEffect = ownerRoot.getEffect();

            ColorAdjust dim = new ColorAdjust();
            dim.setBrightness(DIM_BRIGHTNESS);
            dim.setInput(new GaussianBlur(BLUR_RADIUS));
            ownerRoot.setEffect(dim);

            // The overlay covers the whole window, not just the card.
            stage.setX(owner.getX());
            stage.setY(owner.getY());
            stage.setWidth(owner.getWidth());
            stage.setHeight(owner.getHeight());
        }

        try {
            stage.showAndWait();
        } finally {
            if (ownerRoot != null) {
                ownerRoot.setEffect(previousEffect);
            }
        }

        return controller;
    }

    /** Hides the dialog window the given event came from. */
    public static void close(ActionEvent event) {

        if (event.getSource() instanceof Node node
                && node.getScene() != null
                && node.getScene().getWindow() != null) {

            node.getScene().getWindow().hide();
        }
    }

    private static Window ownerOf(Node anchor) {

        if (anchor == null || anchor.getScene() == null) {
            return null;
        }

        return anchor.getScene().getWindow();
    }
}
