package com.dssc.test;

import com.dssc.dao.impl.UserDAOImpl;
import com.dssc.model.User;
import com.dssc.util.SessionManager;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.stage.Stage;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;

/**
 * Headless JavaFX smoke test.
 *
 * Starts the JavaFX toolkit through Monocle (no display needed) and loads every
 * FXML screen with its controller, so controller initialization, fx:id
 * injection, CSS loading and the database calls made during initialize() are
 * all exercised for real.
 *
 * Run with:
 *   -Dglass.platform=Monocle -Dmonocle.platform=Headless -Dprism.order=sw
 *   --add-exports javafx.graphics/com.sun.glass.ui=ALL-UNNAMED
 *   com.dssc.test.UiSmokeTest
 */
public class UiSmokeTest extends Application {

    private static int passed;
    private static int failed;
    private static final List<String> failures = new ArrayList<>();

    private static final String STUDENT = "/com.dssc/view/auth/student/";
    private static final String STUDENT_CONTENT = STUDENT + "student-content/";
    private static final String ADMIN = "/com.dssc/view/auth/admin/";

    @Override
    public void start(Stage stage) {

        System.out.println("== JavaFX UI smoke test (headless) ==");

        try {
            User admin = new UserDAOImpl().findByIdentifier("admin@dssc.edu.ph");
            if (admin == null) {
                System.out.println("FATAL: seeded administrator not found; run the SQL scripts first.");
                Platform.exit();
                System.exit(2);
            }
            SessionManager.setCurrentUser(admin);

            load("/com.dssc/view/auth/Login.fxml", "Login screen");
            load("/com.dssc/view/auth/registration.fxml", "Registration screen");

            // Admin shell + every admin content screen.
            load(ADMIN + "AdminDashboard.fxml", "Admin dashboard shell");
            load(ADMIN + "content/AdminDashboardContent.fxml", "Admin dashboard content");
            load(ADMIN + "content/AdminClassroomContent.fxml", "Admin classroom management");
            load(ADMIN + "content/AdminEquipmentContent.fxml", "Admin equipment management");
            load(ADMIN + "content/AdminReservationContent.fxml", "Admin reservation management");
            load(ADMIN + "content/AdminUsersContent.fxml", "Admin user management");

            // Student inventory and history screens (read-only ones).
            load(STUDENT_CONTENT + "ClassroomContent.fxml", "Student classroom list");
            load(STUDENT_CONTENT + "EquipmentContent.fxml", "Student equipment list");
            load(STUDENT_CONTENT + "MyReservationsContent.fxml", "Student my reservations");
            load(STUDENT_CONTENT + "DashboardContent.fxml", "Student dashboard content");
            load(STUDENT_CONTENT + "MakeReservationContent.fxml", "Student reservation form");

            // Student shell: loads its own dashboard content and wires navigation.
            User student = new UserDAOImpl().findAllUsers().stream()
                    .filter(candidate -> candidate.getRoleId() == 1)
                    .findFirst()
                    .orElse(admin);
            SessionManager.setCurrentUser(student);
            load(STUDENT + "StudentDashboard.fxml", "Student dashboard shell");

            System.out.println();
            System.out.println("UI PASSED: " + passed + "   UI FAILED: " + failed);
            if (!failures.isEmpty()) {
                failures.forEach(failure -> System.out.println(" - " + failure));
            }
        } catch (Throwable throwable) {
            failed++;
            failures.add("UI harness: " + throwable);
            throwable.printStackTrace();
        } finally {
            Platform.exit();
            System.exit(failed == 0 ? 0 : 1);
        }
    }

    private void load(String path, String description) {
        URL resource = getClass().getResource(path);
        if (resource == null) {
            failed++;
            failures.add(description + ": FXML not found " + path);
            System.out.println("FAIL  " + description + " (missing resource)");
            return;
        }
        try {
            FXMLLoader loader = new FXMLLoader(resource);
            Parent root = loader.load();
            if (root == null) {
                throw new IllegalStateException("Root node is null");
            }
            // Force CSS application and layout so broken selectors surface.
            root.applyCss();
            root.layout();
            passed++;
            System.out.println("PASS  " + description + " (" + root.getClass().getSimpleName()
                    + ", controller " + loader.getController().getClass().getSimpleName() + ")");
        } catch (Throwable throwable) {
            failed++;
            failures.add(description + ": " + throwable);
            System.out.println("FAIL  " + description + ": " + throwable);
            Throwable cause = throwable;
            while (cause.getCause() != null && cause.getCause() != cause) {
                cause = cause.getCause();
            }
            System.out.println("      root cause: " + cause);
            cause.printStackTrace(System.out);
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
