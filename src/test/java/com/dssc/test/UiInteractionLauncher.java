package com.dssc.test;

import javafx.application.Application;

/**
 * Plain launcher for the headless JavaFX interaction test.
 *
 * A main class that does not extend Application is required when the JavaFX
 * jars are supplied on the classpath (no module path in the test environment).
 * The database and sample image are prepared before the toolkit starts.
 */
public final class UiInteractionLauncher {

    private UiInteractionLauncher() {
    }

    public static void main(String[] args) throws Exception {
        UiInteractionTest.prepare(args);
        Application.launch(UiInteractionTest.class, args);
    }
}
