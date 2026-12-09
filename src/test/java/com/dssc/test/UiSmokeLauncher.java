package com.dssc.test;

import javafx.application.Application;

/**
 * Plain launcher for the headless UI smoke test.
 *
 * A main class that does not extend Application is required when the JavaFX
 * jars are supplied on the classpath (no module path in the test environment).
 */
public final class UiSmokeLauncher {

    private UiSmokeLauncher() {
    }

    public static void main(String[] args) {
        Application.launch(UiSmokeTest.class, args);
    }
}
