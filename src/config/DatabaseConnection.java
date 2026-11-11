package config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

// koneksi jdbc ke database equipmate
public final class DatabaseConnection {

    private static final String URL = "jdbc:mysql://127.0.0.1:3306/equipmate?sslMode=DISABLED";
    private static final String USER = "root";
    private static final String PASSWORD = "";

    private DatabaseConnection() {
        // utility class: mencegah instansiasi.
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}