package com.ronsmart.app.utils;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Provides JDBC connections to the MySQL {@code db_rons_mart} database.
 * Each call returns a fresh open connection so {@code try-with-resources}
 * blocks can safely close connections without affecting concurrent callers.
 */
public class ConnectionSingleton {

    private static final String DB_HOST = "localhost";
    private static final int DB_PORT = 3306;
    private static final String DB_USER = "root";
    private static final String DB_PASSWORD = "@@@Mp11207@@@";
    private static final String DB_NAME = "db_rons_mart";
    private static final String DB_URL =
            "jdbc:mysql://" + DB_HOST + ":" + DB_PORT + "/" + DB_NAME
                    + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";

    private ConnectionSingleton() {}

    public static Connection openConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
    }

    public static Connection getConnection() {
        try {
            return openConnection();
        } catch (SQLException e) {
            System.err.println("Database connection failed: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }
}
