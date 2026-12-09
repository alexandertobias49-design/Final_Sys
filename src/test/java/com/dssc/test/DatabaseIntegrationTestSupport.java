package com.dssc.test;

/**
 * Shared assertion helper so the FXML validator reports into the same counters
 * as the database integration test.
 */
public final class DatabaseIntegrationTestSupport {

    private DatabaseIntegrationTestSupport() {
    }

    public static void check(String name, boolean condition) {
        if (condition) {
            System.out.println("PASS  " + name);
        } else {
            System.out.println("FAIL  " + name);
            throw new IllegalStateException("Check failed: " + name);
        }
    }
}
