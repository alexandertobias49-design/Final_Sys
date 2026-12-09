package com.dssc.test;

import com.dssc.dao.impl.UserDAOImpl;
import com.dssc.database.DatabaseConnection;
import com.dssc.model.User;
import com.dssc.service.impl.LoginServiceImpl;
import com.dssc.validation.LoginValidator;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;

/**
 * Verifies the import-only dump at database/dumps/dssc_reservation_db.sql.
 *
 * Drops the database, imports only that file through SqlScriptRunner, then
 * checks the tables, the view, the seeded row counts and the administrator
 * sign-in. This is the path a new installation takes when the dump is imported
 * through MySQL Workbench, phpMyAdmin or the mysql client.
 */
public final class DumpImportTest {

    private static int passed;
    private static int failed;

    private DumpImportTest() {
    }

    public static void main(String[] args) throws Exception {

        String baseUrl = System.getProperty("dssc.db.url",
                "jdbc:mysql://127.0.0.1:3307/dssc_reservation_db");
        String serverUrl = baseUrl.replaceAll("/[^/?]+(\\?.*)?$", "/");
        String user = System.getProperty("dssc.db.user", "root");
        String password = System.getProperty("dssc.db.password", "");
        Path root = args.length > 0 ? Path.of(args[0]) : Path.of(".");
        Path dump = root.resolve("database/dumps/dssc_reservation_db.sql");

        System.out.println("== DSSC dump import test ==");

        if (!Files.isRegularFile(dump)) {
            System.out.println("FAIL  dump file not found: " + dump);
            System.out.println();
            System.out.println("DUMP PASSED: 0   DUMP FAILED: 1");
            System.exit(1);
        }

        try (Connection connection = DriverManager.getConnection(serverUrl, user, password);
             Statement statement = connection.createStatement()) {
            statement.execute("DROP DATABASE IF EXISTS dssc_reservation_db");
        }

        try (Connection connection = DriverManager.getConnection(serverUrl, user, password)) {
            SqlScriptRunner.run(connection, dump);
        }

        List<String> tables = List.of(
                "role", "user", "building", "classroomcategory", "classroom",
                "equipmentcategory", "equipment", "reservation",
                "classroom_reservation", "equipment_reservation", "reservationitem");

        for (String table : tables) {
            check("table " + table + " imported", tableExists(table));
        }
        check("view v_reservation_overview imported",
                "VIEW".equals(objectType("v_reservation_overview")));

        check("roles seeded", scalarInt("SELECT COUNT(*) FROM role") == 3);
        check("buildings seeded", scalarInt("SELECT COUNT(*) FROM building") == 3);
        check("classroom categories seeded",
                scalarInt("SELECT COUNT(*) FROM classroomcategory") == 5);
        check("equipment categories seeded",
                scalarInt("SELECT COUNT(*) FROM equipmentcategory") == 5);
        check("6 classrooms seeded", scalarInt("SELECT COUNT(*) FROM classroom") == 6);
        check("6 equipment items seeded", scalarInt("SELECT COUNT(*) FROM equipment") == 6);
        check("no fake reservations in the dump",
                scalarInt("SELECT COUNT(*) FROM reservation") == 0);
        check("view is queryable",
                scalarInt("SELECT COUNT(*) FROM v_reservation_overview") == 0);

        User admin = new UserDAOImpl().findByIdentifier("admin@dssc.edu.ph");
        check("seeded administrator imported", admin != null && admin.getRoleId() == 3);
        check("seeded administrator is Active",
                admin != null && "Active".equals(admin.getAccountStatus()));
        check("seeded administrator password is hashed",
                admin != null && admin.getPassword().startsWith("pbkdf2$"));
        check("seeded administrator can sign in",
                new LoginServiceImpl(new UserDAOImpl(), new LoginValidator())
                        .login("admin@dssc.edu.ph", "Admin@123") != null);

        System.out.println();
        System.out.println("DUMP PASSED: " + passed + "   DUMP FAILED: " + failed);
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
        return objectType(table) != null;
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
