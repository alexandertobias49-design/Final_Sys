package com.dssc.test;

import com.dssc.dao.impl.UserDAOImpl;
import com.dssc.database.DatabaseConnection;
import com.dssc.model.User;
import com.dssc.service.impl.LoginServiceImpl;
import com.dssc.validation.LoginValidator;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;

/**
 * Verifies the fresh-install path: 01_schema.sql + 03_seed_reference_data.sql
 * on an empty MySQL server, then the seeded administrator can sign in.
 *
 * This is the path a new installation takes; DatabaseIntegrationTest covers the
 * migration path from the legacy database.
 */
public final class FreshInstallTest {

    private static int passed;
    private static int failed;

    private FreshInstallTest() {
    }

    public static void main(String[] args) throws Exception {

        String baseUrl = System.getProperty("dssc.db.url",
                "jdbc:mysql://127.0.0.1:3307/dssc_reservation_db");
        String serverUrl = baseUrl.replaceAll("/[^/?]+(\\?.*)?$", "/");
        String user = System.getProperty("dssc.db.user", "root");
        String password = System.getProperty("dssc.db.password", "");
        Path root = args.length > 0 ? Path.of(args[0]) : Path.of(".");

        System.out.println("== DSSC fresh install test ==");

        try (Connection connection = DriverManager.getConnection(serverUrl, user, password);
             Statement statement = connection.createStatement()) {
            statement.execute("DROP DATABASE IF EXISTS dssc_reservation_db");
        }

        try (Connection connection = DriverManager.getConnection(serverUrl, user, password)) {
            SqlScriptRunner.run(connection, root.resolve("database/01_schema.sql"));
            SqlScriptRunner.run(connection,
                    root.resolve("database/03_seed_reference_data.sql"));
        }

        List<String> tables = List.of(
                "role", "user", "building", "classroomcategory", "classroom",
                "equipmentcategory", "equipment", "reservation",
                "classroom_reservation", "equipment_reservation", "reservationitem");

        for (String table : tables) {
            check("table " + table + " exists", tableExists(table));
        }
        check("read model v_reservation_overview exists",
                "BASE TABLE".equals(objectType("v_reservation_overview"))
                        || "VIEW".equals(objectType("v_reservation_overview")));
        check("12 starter classrooms/equipment records seeded",
                scalarInt("SELECT (SELECT COUNT(*) FROM classroom) + "
                        + "(SELECT COUNT(*) FROM equipment)") == 12);
        check("roles seeded", scalarInt("SELECT COUNT(*) FROM role") == 3);
        check("role names are English",
                "Admin".equals(scalarString("SELECT role_name FROM role WHERE role_id = 3")));
        check("no sample reservations invented", scalarInt("SELECT COUNT(*) FROM reservation") == 0);

        User admin = new UserDAOImpl().findByIdentifier("admin@dssc.edu.ph");
        check("seeded administrator present", admin != null && admin.getRoleId() == 3);
        check("seeded administrator password is hashed",
                admin != null && admin.getPassword().startsWith("pbkdf2$"));
        check("seeded administrator can sign in",
                new LoginServiceImpl(new UserDAOImpl(), new LoginValidator())
                        .login("admin@dssc.edu.ph", "Admin@123") != null);
        check("database connection factory works", DatabaseConnection.testConnection());

        System.out.println();
        System.out.println("FRESH PASSED: " + passed + "   FRESH FAILED: " + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void check(String name, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("PASS  " + name);
        } else {
            failed++;
            System.out.println("FAIL  " + name);
        }
    }

    private static boolean tableExists(String table) throws Exception {
        return scalarInt("SELECT COUNT(*) FROM information_schema.tables "
                + "WHERE table_schema = 'dssc_reservation_db' AND table_name = '"
                + table + "'") > 0;
    }

    private static String objectType(String name) throws Exception {
        return scalarString("SELECT table_type FROM information_schema.tables "
                + "WHERE table_schema = 'dssc_reservation_db' AND table_name = '"
                + name + "'");
    }

    private static int scalarInt(String sql) throws Exception {
        try (Connection connection = DatabaseConnection.getConnection();
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(sql)) {
            return resultSet.next() ? resultSet.getInt(1) : 0;
        }
    }

    private static String scalarString(String sql) throws Exception {
        try (Connection connection = DatabaseConnection.getConnection();
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(sql)) {
            return resultSet.next() ? resultSet.getString(1) : null;
        }
    }
}
