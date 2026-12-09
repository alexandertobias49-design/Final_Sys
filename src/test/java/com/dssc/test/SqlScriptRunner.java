package com.dssc.test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Minimal SQL script executor used only by the local integration test.
 *
 * The project ships .sql files for MySQL Workbench, so the test needs to apply
 * them without an external CLI. Statements are split on semicolons outside
 * quotes. Regular comments are skipped, but MySQL's executable versioned
 * comments are kept, because mysqldump writes view definitions and session
 * settings inside them.
 */
public final class SqlScriptRunner {

    private SqlScriptRunner() {
    }

    public static void run(Connection connection, Path file) throws IOException, SQLException {
        String script = Files.readString(file, StandardCharsets.UTF_8);
        List<String> statements = split(script, file);
        try (Statement statement = connection.createStatement()) {
            for (String sql : statements) {
                if (!sql.isBlank()) {
                    try {
                        if (System.getenv("DSSC_TRACE_SQL") != null) {
                            String flat = sql.replaceAll("\\s+", " ");
                            System.out.println("[sql] "
                                    + flat.substring(0, Math.min(140, flat.length())));
                        }
                        statement.execute(sql);
                    } catch (SQLException exception) {
                        throw new SQLException(
                                exception.getMessage() + "\n  in " + file.getFileName()
                                        + "\n  statement: "
                                        + sql.substring(0, Math.min(180, sql.length())),
                                exception);
                    }
                }
            }
        }
    }

    private static List<String> split(String script, Path file) throws SQLException {
        List<String> statements = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inSingle = false;
        boolean inDouble = false;
        boolean inBacktick = false;
        boolean inLineComment = false;
        boolean inBlockComment = false;

        for (int index = 0; index < script.length(); index++) {
            char c = script.charAt(index);
            char next = index + 1 < script.length() ? script.charAt(index + 1) : '\0';

            if (inLineComment) {
                if (c == '\n') {
                    inLineComment = false;
                    current.append('\n');
                }
                continue;
            }
            if (inBlockComment) {
                if (c == '*' && next == '/') {
                    inBlockComment = false;
                    index++;
                }
                continue;
            }
            if (!inSingle && !inDouble && !inBacktick) {
                if (c == '-' && next == '-') {
                    inLineComment = true;
                    index++;
                    continue;
                }
                if (c == '#') {
                    inLineComment = true;
                    continue;
                }
                if (c == '/' && next == '*'
                        && index + 2 < script.length()
                        && script.charAt(index + 2) == '!') {
                    // Executable comment: keep the SQL after the version digits.
                    int end = script.indexOf("*/", index + 3);
                    if (end < 0) {
                        throw new SQLException("Unterminated versioned comment in "
                                + file.getFileName());
                    }
                    String inner = script.substring(index + 3, end);
                    int firstSql = 0;
                    while (firstSql < inner.length()
                            && Character.isDigit(inner.charAt(firstSql))) {
                        firstSql++;
                    }
                    current.append(inner.substring(firstSql));
                    index = end + 1;
                    continue;
                }
                if (c == '/' && next == '*') {
                    inBlockComment = true;
                    index++;
                    continue;
                }
            }

            if (c == '\'' && !inDouble && !inBacktick) {
                inSingle = !inSingle;
            } else if (c == '"' && !inSingle && !inBacktick) {
                inDouble = !inDouble;
            } else if (c == '`' && !inSingle && !inDouble) {
                inBacktick = !inBacktick;
            } else if (c == ';' && !inSingle && !inDouble && !inBacktick) {
                statements.add(current.toString().trim());
                current.setLength(0);
                continue;
            }
            current.append(c);
        }

        if (!current.toString().isBlank()) {
            statements.add(current.toString().trim());
        }
        return statements;
    }
}
