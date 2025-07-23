package org.example.util;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.Scanner;

public class DBUtil {
    private static final String URL = "jdbc:sqlite:plantcare.db";

    public static Connection getConn() throws Exception {
        return DriverManager.getConnection(URL);
    }

    public static void initDatabase() throws Exception {
        try (Connection conn = getConn();
             Statement stmt = conn.createStatement();
             InputStream in = DBUtil.class.getResourceAsStream("/schema.sql");
             Scanner scanner = new Scanner(in).useDelimiter(";")) {
            while (scanner.hasNext()) {
                String sql = scanner.next().trim();
                if (!sql.isEmpty()) {
                    stmt.execute(sql);
                }
            }
        }
    }
}

