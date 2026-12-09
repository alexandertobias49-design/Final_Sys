package com.dssc.util;

import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.File;

/**
 * Chooses an image file for the classroom and equipment forms.
 *
 * The production implementation opens the native FileChooser. Tests replace it
 * with a picker that returns a prepared file, because a native dialog cannot be
 * driven in a headless environment.
 */
@FunctionalInterface
public interface ImageFilePicker {

    File pick(Window owner);

    /** Default picker: the operating system's file chooser. */
    static ImageFilePicker fileChooser(String title) {
        return owner -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle(title);
            chooser.getExtensionFilters().add(
                    new FileChooser.ExtensionFilter("PNG, JPG, JPEG images",
                            "*.png", "*.jpg", "*.jpeg"));
            return chooser.showOpenDialog(owner);
        };
    }
}
