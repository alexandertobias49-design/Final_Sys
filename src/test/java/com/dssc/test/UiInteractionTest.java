package com.dssc.test;

import com.dssc.controller.auth.admin.AdminClassroomController;
import com.dssc.controller.auth.admin.AdminEquipmentController;
import com.dssc.controller.auth.admin.AdminReservationController;
import com.dssc.controller.auth.student.MakeReservationContentController;
import com.dssc.controller.auth.student.StudentDashboardController;
import com.dssc.dao.impl.ClassroomDAOImpl;
import com.dssc.dao.impl.EquipmentDAOImpl;
import com.dssc.dao.impl.ReservationDAOImpl;
import com.dssc.dao.impl.UserDAOImpl;
import com.dssc.database.DatabaseConnection;
import com.dssc.model.Classroom;
import com.dssc.model.Equipment;
import com.dssc.model.Reservation;
import com.dssc.model.User;
import com.dssc.util.PasswordUtil;
import com.dssc.util.SessionManager;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import javax.imageio.ImageIO;

/**
 * Headless JavaFX interaction test (Monocle).
 *
 * Unlike UiSmokeTest, this test drives the real controls: it types into the
 * admin forms, fires the Upload Image / Save / Check Availability / Submit /
 * Approve / Reject buttons, dismisses the modal alerts the application shows,
 * and then reads MySQL directly to confirm what each click persisted.
 *
 * Flows covered:
 *   1. Admin creates a classroom with an uploaded image.
 *   2. Admin creates an equipment item with an uploaded image.
 *   3. Student submits a classroom-only reservation.
 *   4. Student submits an equipment-only reservation.
 *   5. Admin approves one pending request and rejects the other, with remarks.
 *   6. Student cancels a pending equipment request from My Reservations and
 *      verifies the stock is released.
 *   7. Student cancels a pending classroom request from My Reservations and
 *      verifies the time slot is available again.
 *
 * Run with:
 *   -Dglass.platform=Monocle -Dmonocle.platform=Headless -Dprism.order=sw
 *   com.dssc.test.UiInteractionLauncher
 */
public class UiInteractionTest extends Application {

    private static final String ADMIN = "/com.dssc/view/auth/admin/content/";
    private static final String STUDENT = "/com.dssc/view/auth/student/";
    private static final String STUDENT_CONTENT = STUDENT + "student-content/";

    private static final String STUDENT_EMAIL = "ui.student@dssc.edu.ph";
    private static final String CLASSROOM_CODE = "CR-UI-001";
    private static final String EQUIPMENT_CODE = "EQ-UI-001";

    private static int passed;
    private static int failed;
    private static final List<String> failures = new ArrayList<>();

    private static File sampleImage;
    private static Stage testStage;

    private record CreatedReservations(int classroomId, int equipmentId) {
    }

    private record ReservationForm(
            Parent root,
            MakeReservationContentController controller,
            StudentDashboardController dashboard) {
    }

    // =========================================================
    // DATABASE PREPARATION (before the JavaFX toolkit starts)
    // =========================================================

    public static void prepare(String[] args) throws Exception {

        String baseUrl = System.getProperty("dssc.db.url",
                "jdbc:mysql://127.0.0.1:3307/dssc_reservation_db");
        String serverUrl = baseUrl.replaceAll("/[^/?]+(\\?.*)?$", "/");
        String user = System.getProperty("dssc.db.user", "root");
        String password = System.getProperty("dssc.db.password", "");
        Path root = args.length > 0 ? Path.of(args[0]) : Path.of(".");

        try (Connection connection = DriverManager.getConnection(serverUrl, user, password);
             Statement statement = connection.createStatement()) {
            statement.execute("DROP DATABASE IF EXISTS dssc_reservation_db");
        }

        try (Connection connection = DriverManager.getConnection(serverUrl, user, password)) {
            SqlScriptRunner.run(connection, root.resolve("database/01_schema.sql"));
            SqlScriptRunner.run(connection, root.resolve("database/03_seed_reference_data.sql"));
        }

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "INSERT INTO user (full_name, school_id, email, password, role_id, status) "
                             + "VALUES (?, ?, ?, ?, 1, 'Active')")) {
            statement.setString(1, "UI Interaction Student");
            statement.setString(2, "UI-2026-0001");
            statement.setString(3, STUDENT_EMAIL);
            statement.setString(4, PasswordUtil.hash("Student@123"));
            statement.executeUpdate();
        }

        // Remove images from an earlier run so path assertions are unambiguous.
        String imagesDir = System.getProperty("dssc.images.dir");
        if (imagesDir == null || imagesDir.isBlank()) {
            throw new IllegalStateException(
                    "Set -Ddssc.images.dir to a writable folder before running this test.");
        }
        deleteRecursively(new File(imagesDir));

        sampleImage = createSampleImage();
        System.out.println("Prepared database, student account and sample image: "
                + sampleImage.getAbsolutePath());
    }

    private static File createSampleImage() throws Exception {
        BufferedImage image = new BufferedImage(320, 200, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setColor(new Color(0x112A46));
        graphics.fillRect(0, 0, 320, 200);
        graphics.setColor(new Color(0x1677FF));
        graphics.fillRect(24, 24, 272, 80);
        graphics.setColor(Color.WHITE);
        graphics.fillRect(24, 124, 180, 16);
        graphics.dispose();

        File file = Files.createTempFile("dssc-ui-interaction", ".png").toFile();
        ImageIO.write(image, "png", file);
        return file;
    }

    private static void deleteRecursively(File file) {
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) {
                deleteRecursively(child);
            }
        }
        file.delete();
    }

    // =========================================================
    // TEST RUN
    // =========================================================

    @Override
    public void start(Stage stage) {

        System.out.println("== JavaFX interaction test (headless) ==");

        // A shown window initializes the Prism font/graphics services. Without
        // it, constructing the first Alert fails in headless Monocle.
        testStage = stage;
        stage.setScene(new Scene(new StackPane(), 1, 1));
        stage.show();

        try {
            User admin = new UserDAOImpl().findByIdentifier("admin@dssc.edu.ph");
            check("seeded administrator present", admin != null);
            check("seeded student present",
                    new UserDAOImpl().findByIdentifier(STUDENT_EMAIL) != null);

            SessionManager.setCurrentUser(admin);

            Classroom classroom = createClassroomThroughUi();
            Equipment equipment = createEquipmentThroughUi();
            User student = new UserDAOImpl().findByIdentifier(STUDENT_EMAIL);

            CreatedReservations reservations = submitBothReservations(
                    student, classroom, equipment);
            reviewReservations(admin, reservations);
            cancelEquipmentReservation(student, equipment);
            cancelClassroomReservation(student, classroom);

        } catch (Throwable throwable) {
            failed++;
            failures.add("interaction harness: " + throwable);
            throwable.printStackTrace(System.out);
        } finally {
            System.out.println();
            System.out.println("INTERACTION PASSED: " + passed
                    + "   INTERACTION FAILED: " + failed);
            failures.forEach(failure -> System.out.println(" - " + failure));
            Platform.exit();
            System.exit(failed == 0 ? 0 : 1);
        }
    }

    // =========================================================
    // 1. CLASSROOM CREATION WITH IMAGE UPLOAD
    // =========================================================

    private Classroom createClassroomThroughUi() throws Exception {

        FXMLLoader loader = load(ADMIN + "AdminClassroomContent.fxml");
        Parent root = loader.getRoot();
        AdminClassroomController controller = loader.getController();
        controller.setImageFilePicker(owner -> sampleImage);

        click(root, "+ New Classroom");

        text(root, "#nameField").setText("Interaction Test Room");
        text(root, "#codeField").setText(CLASSROOM_CODE);
        text(root, "#capacityField").setText("32");
        ((TextArea) root.lookup("#descriptionArea"))
                .setText("Created by the headless interaction test.");

        click(root, "Upload Image");
        check("classroom form shows the uploaded image preview",
                ((ImageView) root.lookup("#imagePreview")).getImage() != null);

        answerNextDialog();
        click(root, "Save");

        Classroom saved = new ClassroomDAOImpl().findByCode(CLASSROOM_CODE);
        check("classroom row was inserted by the Save button", saved != null);
        check("classroom keeps the typed capacity", saved.getCapacity() == 32);
        check("classroom image path was stored in the database",
                saved.getImagePath() != null
                        && saved.getImagePath().startsWith("images/classrooms/"));
        check("classroom image file exists in the external folder",
                storedImageFile(saved.getImagePath()).isFile());
        check("classroom state is Active", "Active".equals(saved.getClassroomStatus()));

        return saved;
    }

    // =========================================================
    // 2. EQUIPMENT CREATION WITH IMAGE UPLOAD
    // =========================================================

    private Equipment createEquipmentThroughUi() throws Exception {

        FXMLLoader loader = load(ADMIN + "AdminEquipmentContent.fxml");
        Parent root = loader.getRoot();
        AdminEquipmentController controller = loader.getController();
        controller.setImageFilePicker(owner -> sampleImage);

        click(root, "+ New Equipment");

        text(root, "#nameField").setText("Interaction Test Projector");
        text(root, "#codeField").setText(EQUIPMENT_CODE);
        text(root, "#quantityField").setText("4");
        ((TextArea) root.lookup("#descriptionArea"))
                .setText("Created by the headless interaction test.");

        click(root, "Upload Image");
        check("equipment form shows the uploaded image preview",
                ((ImageView) root.lookup("#imagePreview")).getImage() != null);

        answerNextDialog();
        click(root, "Save");

        Equipment saved = new EquipmentDAOImpl().findByCode(EQUIPMENT_CODE);
        check("equipment row was inserted by the Save button", saved != null);
        check("equipment keeps the typed total quantity", saved.getTotalQuantity() == 4);
        check("equipment image path was stored in the database",
                saved.getImagePath() != null
                        && saved.getImagePath().startsWith("images/equipment/"));
        check("equipment image file exists in the external folder",
                storedImageFile(saved.getImagePath()).isFile());
        check("equipment state is Active", "Active".equals(saved.getEquipmentStatus()));

        return saved;
    }

    // =========================================================
    // 3 + 4. BOTH STUDENT RESERVATION TYPES
    // =========================================================

    private CreatedReservations submitBothReservations(
            User student,
            Classroom classroom,
            Equipment equipment) throws Exception {

        SessionManager.setCurrentUser(student);

        StudentDashboardController dashboard = openStudentDashboard();

        int classroomReservationId = submitClassroomReservation(
                dashboard, classroom, student, 7, LocalTime.of(9, 0),
                LocalTime.of(10, 0), "Classroom-only UI interaction booking");

        int equipmentReservationId = submitEquipmentReservation(
                dashboard, equipment, student, 8,
                "Equipment-only UI interaction booking");

        return new CreatedReservations(classroomReservationId, equipmentReservationId);
    }

    private int submitClassroomReservation(
            StudentDashboardController dashboard,
            Classroom classroom,
            User student,
            int dayOffset,
            LocalTime startTime,
            LocalTime endTime,
            String purpose) throws Exception {

        LocalDate date = LocalDate.now().plusDays(dayOffset);
        ReservationForm form = openReservationForm(dashboard);
        form.controller().setSelectedClassroom(classroom);

        ((DatePicker) form.root().lookup("#reservationDatePicker")).setValue(date);
        combo(form.root(), "#startTimeComboBox").setValue(startTime);
        combo(form.root(), "#endTimeComboBox").setValue(endTime);
        text(form.root(), "#purposeTextField").setText(purpose);

        submitThroughUi(form, "classroom");

        int id = queryInt(
                "SELECT r.reservation_id FROM reservation r "
                        + "JOIN classroom_reservation cr ON cr.reservation_id = r.reservation_id "
                        + "WHERE r.user_id = ? AND cr.classroom_id = ? AND cr.reservation_date = ? "
                        + "ORDER BY r.reservation_id DESC LIMIT 1",
                student.getUserId(), classroom.getClassroomId(), date);

        checkPendingReservation(id, "classroom", "Classroom", purpose);
        check("classroom child row stores the chosen date",
                date.toString().equals(queryString(
                        "SELECT reservation_date FROM classroom_reservation WHERE reservation_id = ?", id)));
        check("classroom child row stores the chosen time block",
                (startTime + ":00").equals(queryString(
                        "SELECT start_time FROM classroom_reservation WHERE reservation_id = ?", id))
                        && (endTime + ":00").equals(queryString(
                        "SELECT end_time FROM classroom_reservation WHERE reservation_id = ?", id)));
        check("classroom request has no equipment items",
                queryInt("SELECT COUNT(*) FROM reservationitem WHERE equipment_reservation_id = ?", id) == 0);

        return id;
    }

    private int submitEquipmentReservation(
            StudentDashboardController dashboard,
            Equipment equipment,
            User student,
            int dayOffset,
            String purpose) throws Exception {

        ReservationForm form = openReservationForm(dashboard);
        check("equipment can be added to the reservation cart",
                form.controller().addEquipmentFromNavigation(equipment));

        LocalDate borrowDate = LocalDate.now().plusDays(dayOffset);
        ((DatePicker) form.root().lookup("#equipmentBorrowDatePicker"))
                .setValue(borrowDate);
        combo(form.root(), "#equipmentBorrowTimeComboBox").setValue(LocalTime.of(8, 0));
        ((DatePicker) form.root().lookup("#returnDatePicker")).setValue(borrowDate);
        combo(form.root(), "#returnTimeComboBox").setValue(LocalTime.of(12, 0));
        text(form.root(), "#purposeTextField").setText(purpose);

        submitThroughUi(form, "equipment");

        int id = queryInt(
                "SELECT r.reservation_id FROM reservation r "
                        + "JOIN equipment_reservation er ON er.reservation_id = r.reservation_id "
                        + "WHERE r.user_id = ? AND er.borrow_date = ? "
                        + "ORDER BY r.reservation_id DESC LIMIT 1",
                student.getUserId(), borrowDate);

        checkPendingReservation(id, "equipment", "Equipment", purpose);
        check("equipment child row stores the borrow period",
                "08:00:00".equals(queryString(
                        "SELECT borrow_time FROM equipment_reservation WHERE reservation_id = ?", id))
                        && "12:00:00".equals(queryString(
                        "SELECT return_time FROM equipment_reservation WHERE reservation_id = ?", id)));
        check("reservationitem row links the chosen equipment",
                queryInt("SELECT equipment_id FROM reservationitem "
                        + "WHERE equipment_reservation_id = ?", id) == equipment.getEquipmentId());
        check("reservationitem row stores quantity 1",
                queryInt("SELECT quantity FROM reservationitem "
                        + "WHERE equipment_reservation_id = ?", id) == 1);
        check("equipment request has no classroom child row",
                queryInt("SELECT COUNT(*) FROM classroom_reservation WHERE reservation_id = ?", id) == 0);

        return id;
    }

    private StudentDashboardController openStudentDashboard() throws Exception {
        return load(STUDENT + "StudentDashboard.fxml").getController();
    }

    private ReservationForm openReservationForm(StudentDashboardController dashboard)
            throws Exception {
        FXMLLoader loader = load(STUDENT_CONTENT + "MakeReservationContent.fxml");
        MakeReservationContentController controller = loader.getController();
        controller.setDashboardController(dashboard);
        return new ReservationForm(loader.getRoot(), controller, dashboard);
    }

    /** Check availability, submit, and close the success overlay. */
    private void submitThroughUi(ReservationForm form, String label) {
        click(form.root(), "Check Availability");
        Button submit = (Button) form.root().lookup("#submitReservationButton");
        check(label + " form enables Submit after availability passes", !submit.isDisabled());

        click(form.root(), "Submit Reservation");
        form.dashboard().hideReservationSuccessOverlay();
    }

    /** Header assertions shared by both reservation types. */
    private void checkPendingReservation(
            int reservationId, String label, String type, String purpose) throws Exception {
        check(label + " reservation row exists after Submit", reservationId > 0);
        check(label + " reservation type is " + type,
                type.equals(queryString(
                        "SELECT reservation_type FROM reservation WHERE reservation_id = ?",
                        reservationId)));
        check(label + " reservation is Pending",
                "Pending".equals(queryString(
                        "SELECT reservation_status FROM reservation WHERE reservation_id = ?",
                        reservationId)));
        check(label + " reservation keeps the typed purpose",
                purpose.equals(queryString(
                        "SELECT purpose FROM reservation WHERE reservation_id = ?",
                        reservationId)));
    }

    // =========================================================
    // 5. ADMIN APPROVE / REJECT WITH REMARKS
    // =========================================================

    private void reviewReservations(User admin, CreatedReservations reservations)
            throws Exception {

        int classroomId = reservations.classroomId();
        int equipmentId = reservations.equipmentId();

        SessionManager.setCurrentUser(admin);

        FXMLLoader loader = load(ADMIN + "AdminReservationContent.fxml");
        Parent root = loader.getRoot();
        AdminReservationController controller = loader.getController();
        controller.refreshData();

        @SuppressWarnings("unchecked")
        TableView<Reservation> table = (TableView<Reservation>) root.lookup("#reservationTable");

        Reservation classroomRow = findRow(table, classroomId);
        check("classroom request is listed in the admin table", classroomRow != null);
        table.getSelectionModel().clearSelection();
        table.getSelectionModel().select(classroomRow);

        check("selected classroom request loads its detail panel",
                "Classroom only".equals(
                        ((Label) root.lookup("#detailTypeBadge")).getText()));

        answerApproveCard();
        click(root, "Approve");

        check("Approve button persisted the Approved status",
                "Approved".equals(queryString(
                        "SELECT reservation_status FROM reservation WHERE reservation_id = ?", classroomId)));
        check("Approve button recorded the reviewing administrator",
                queryInt("SELECT reviewed_by FROM reservation WHERE reservation_id = ?",
                        classroomId) == admin.getUserId());
        check("Approve button stamped reviewed_at",
                queryString("SELECT reviewed_at FROM reservation WHERE reservation_id = ?",
                        classroomId) != null);

        Reservation equipmentRow = findRow(table, equipmentId);
        check("equipment request is listed in the admin table", equipmentRow != null);
        table.getSelectionModel().clearSelection();
        table.getSelectionModel().select(equipmentRow);

        check("selected equipment request loads its detail panel",
                "Equipment only".equals(
                        ((Label) root.lookup("#detailTypeBadge")).getText()));

        answerNextDialog();
        click(root, "Reject");

        check("Reject button persisted the Rejected status",
                "Rejected".equals(queryString(
                        "SELECT reservation_status FROM reservation WHERE reservation_id = ?", equipmentId)));
        check("Reject button recorded the reviewing administrator",
                queryInt("SELECT reviewed_by FROM reservation WHERE reservation_id = ?",
                        equipmentId) == admin.getUserId());

        // Rejected equipment releases its committed stock again.
        Equipment equipment = new EquipmentDAOImpl().findByCode(EQUIPMENT_CODE);
        check("rejected equipment releases its committed quantity",
                new EquipmentDAOImpl().getCommittedQuantity(equipment.getEquipmentId()) == 0);
    }

    private Reservation findRow(TableView<Reservation> table, int reservationId) {
        return table.getItems().stream()
                .filter(row -> row.getReservationId() == reservationId)
                .findFirst()
                .orElse(null);
    }

    // =========================================================
    // 6. STUDENT CANCELS A PENDING EQUIPMENT RESERVATION
    // =========================================================

    private void cancelEquipmentReservation(User student, Equipment equipment) throws Exception {

        SessionManager.setCurrentUser(student);

        StudentDashboardController dashboard = openStudentDashboard();

        // A fresh request so an earlier rejected row cannot mask the result.
        int reservationId = submitEquipmentReservation(
                dashboard, equipment, student, 9,
                "Equipment booking to be cancelled");
        String reservationCode = queryString(
                "SELECT reservation_code FROM reservation WHERE reservation_id = ?",
                reservationId);

        check("pending equipment request commits one unit of stock",
                new EquipmentDAOImpl().getCommittedQuantity(
                        equipment.getEquipmentId()) == 1);

        cancelFromMyReservations(student, reservationId, reservationCode, "equipment");

        check("equipment cancellation releases the committed stock",
                new EquipmentDAOImpl().getCommittedQuantity(
                        equipment.getEquipmentId()) == 0);
        check("cancelled reservation keeps its equipment history row",
                queryInt("SELECT COUNT(*) FROM reservationitem "
                        + "WHERE equipment_reservation_id = ?", reservationId) == 1);
        check("cancelled reservation keeps its equipment schedule row",
                queryInt("SELECT COUNT(*) FROM equipment_reservation "
                        + "WHERE reservation_id = ?", reservationId) == 1);
    }

    // =========================================================
    // 7. STUDENT CANCELS A PENDING CLASSROOM RESERVATION
    // =========================================================

    private void cancelClassroomReservation(User student, Classroom classroom) throws Exception {

        SessionManager.setCurrentUser(student);

        StudentDashboardController dashboard = openStudentDashboard();
        LocalDate date = LocalDate.now().plusDays(10);
        LocalTime start = LocalTime.of(13, 0);
        LocalTime end = LocalTime.of(14, 0);

        int reservationId = submitClassroomReservation(
                dashboard, classroom, student, 10,
                start, end, "Classroom booking to be cancelled");
        String reservationCode = queryString(
                "SELECT reservation_code FROM reservation WHERE reservation_id = ?",
                reservationId);

        ReservationDAOImpl reservations = new ReservationDAOImpl();
        check("classroom slot is unavailable while the request is pending",
                !reservations.areResourcesAvailable(
                        classroom.getClassroomId(), date, start, end, List.of()));

        cancelFromMyReservations(student, reservationId, reservationCode, "classroom");

        check("cancelled classroom slot is available again",
                reservations.areResourcesAvailable(
                        classroom.getClassroomId(), date, start, end, List.of()));
        check("cancelled classroom keeps its schedule history row",
                queryInt("SELECT COUNT(*) FROM classroom_reservation "
                        + "WHERE reservation_id = ?", reservationId) == 1);
    }

    /**
     * Opens My Reservations, clicks Cancel on the matching row, confirms the
     * modal, and verifies the persisted status.
     */
    private void cancelFromMyReservations(
            User student, int reservationId, String reservationCode, String label)
            throws Exception {

        Parent root = openMyReservations(student);

        Node row = findReservationRow(root, reservationCode);
        check("pending " + label + " row is shown in My Reservations", row != null);

        Button cancel = findButton(row, "Cancel");
        check("cancel button is present on the " + label + " row", cancel != null);
        check("cancel button is enabled for the pending " + label + " row",
                !cancel.isDisabled());

        answerCancellationDialog();
        cancel.fire();

        check(label + " cancellation stores the Cancelled status",
                "Cancelled".equals(queryString(
                        "SELECT reservation_status FROM reservation WHERE reservation_id = ?",
                        reservationId)));
    }

    /** Opens the student dashboard and clicks the My Reservations sidebar item. */
    private Parent openMyReservations(User student) throws Exception {
        SessionManager.setCurrentUser(student);
        FXMLLoader loader = load(STUDENT + "StudentDashboard.fxml");
        Parent root = loader.getRoot();
        click(root, "My Reservations");
        // Build the skins of the freshly loaded page so its rows are reachable.
        root.applyCss();
        root.layout();
        return root;
    }

    /** Finds the table row that shows the given reservation code. */
    private Node findReservationRow(Parent root, String reservationCode) {
        Label label = findLabel(root, reservationCode);
        Node node = label;
        while (node != null) {
            if (node instanceof GridPane
                    && node.getStyleClass().contains("table-row-box")) {
                return node;
            }
            node = node.getParent();
        }
        return null;
    }

    private Label findLabel(Node node, String text) {
        if (node instanceof Label label && text.equals(label.getText())) {
            return label;
        }
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                Label found = findLabel(child, text);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    /**
     * The cancel confirmation is a custom modal Stage, not an Alert. Press its
     * confirmation button, then answer the success Alert shown afterwards.
     */
    private void answerCancellationDialog() {
        Platform.runLater(new Runnable() {
            private final AtomicInteger attempts = new AtomicInteger();

            @Override
            public void run() {
                Button confirm = findWindowButton("Yes, Cancel It");
                if (confirm == null) {
                    if (attempts.incrementAndGet() < 500) {
                        Platform.runLater(this);
                    } else {
                        System.err.println("Cancellation dialog did not appear.");
                    }
                    return;
                }
                answerNextDialog();
                confirm.fire();
            }
        });
    }

    /**
     * Approval ends on a custom result card (not an Alert). Press its OK button
     * from inside the modal's nested event loop so the click handler returns.
     */
    private void answerApproveCard() {
        Platform.runLater(new Runnable() {
            private final AtomicInteger attempts = new AtomicInteger();

            @Override
            public void run() {
                Node remarksField = findOpenNode("#remarksField");
                if (remarksField == null) {
                    if (attempts.incrementAndGet() < 500) {
                        Platform.runLater(this);
                    } else {
                        System.err.println("Approval result card did not appear.");
                    }
                    return;
                }
                Button ok = findButton(remarksField.getScene().getRoot(), "OK");
                if (ok == null) {
                    System.err.println("Approval result card has no OK button.");
                    return;
                }
                ok.fire();
            }
        });
    }

    /** Looks up a node inside any showing window (the modal cards are stages). */
    private Node findOpenNode(String selector) {
        for (javafx.stage.Window window : javafx.stage.Window.getWindows()) {
            if (!window.isShowing() || window.getScene() == null) {
                continue;
            }
            Node node = window.getScene().lookup(selector);
            if (node != null) {
                return node;
            }
        }
        return null;
    }

    private Button findWindowButton(String text) {
        for (javafx.stage.Window window : javafx.stage.Window.getWindows()) {
            if (!window.isShowing() || window.getScene() == null) {
                continue;
            }
            Button button = findButton(window.getScene().getRoot(), text);
            if (button != null) {
                return button;
            }
        }
        return null;
    }

    // =========================================================
    // UI HELPERS
    // =========================================================

    private FXMLLoader load(String path) throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource(path));
        loader.load();
        Parent root = loader.getRoot();
        // Attach the screen so skins exist; ScrollPane content and table cells
        // are only reachable through lookup once a skin has been created.
        testStage.getScene().setRoot(root);
        root.applyCss();
        root.layout();
        return loader;
    }

    private void click(Parent root, String text) {
        Button button = findButton(root, text);
        check("button \"" + text + "\" exists", button != null);
        button.fire();
    }

    private Button findButton(Node node, String text) {
        if (node instanceof Button button && text.equals(button.getText())) {
            return button;
        }
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                Button found = findButton(child, text);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private TextField text(Parent root, String id) {
        return (TextField) root.lookup(id);
    }

    @SuppressWarnings("unchecked")
    private <T> ComboBox<T> combo(Parent root, String id) {
        return (ComboBox<T>) root.lookup(id);
    }

    /**
     * The application confirms actions with modal alerts. A queued runLater
     * task runs inside the alert's nested event loop, so it can press the
     * default OK button and let the click handler continue.
     */
    private void answerNextDialog() {
        Platform.runLater(new Runnable() {
            private final AtomicInteger attempts = new AtomicInteger();

            @Override
            public void run() {
                DialogPane pane = findOpenDialog();
                if (pane == null) {
                    if (attempts.incrementAndGet() < 500) {
                        Platform.runLater(this);
                    } else {
                        System.err.println("No application dialog appeared to confirm.");
                    }
                    return;
                }
                Node ok = pane.lookupButton(ButtonType.OK);
                if (ok instanceof Button button) {
                    button.fire();
                } else {
                    System.err.println("Dialog has no OK button to press.");
                }
            }
        });
    }

    private DialogPane findOpenDialog() {
        for (javafx.stage.Window window : javafx.stage.Window.getWindows()) {
            if (!window.isShowing() || window.getScene() == null) {
                continue;
            }
            Parent root = window.getScene().getRoot();
            if (root instanceof DialogPane pane) {
                return pane;
            }
            Node pane = root.lookup(".dialog-pane");
            if (pane instanceof DialogPane dialogPane) {
                return dialogPane;
            }
        }
        return null;
    }

    // =========================================================
    // DATABASE HELPERS
    // =========================================================

    private File storedImageFile(String storedPath) {
        String imagesDir = System.getProperty("dssc.images.dir");
        String relative = storedPath.startsWith("images/")
                ? storedPath.substring("images/".length())
                : storedPath;
        return new File(imagesDir, relative);
    }

    private static int queryInt(String sql, Object... parameters) throws Exception {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, parameters);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? resultSet.getInt(1) : 0;
            }
        }
    }

    private static String queryString(String sql, Object... parameters) throws Exception {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, parameters);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? resultSet.getString(1) : null;
            }
        }
    }

    private static void bind(PreparedStatement statement, Object... parameters) throws Exception {
        for (int index = 0; index < parameters.length; index++) {
            statement.setObject(index + 1, parameters[index]);
        }
    }

    // =========================================================
    // ASSERTIONS
    // =========================================================

    private static void check(String name, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("PASS  " + name);
        } else {
            failed++;
            failures.add(name);
            System.out.println("FAIL  " + name);
            throw new IllegalStateException(name);
        }
    }

}
