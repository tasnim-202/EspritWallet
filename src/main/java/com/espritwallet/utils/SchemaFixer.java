package com.espritwallet.utils;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.Statement;
import java.util.stream.Collectors;

public class SchemaFixer {
    public static void main(String[] args) {
        System.out.println("Applying database migration...");
        String filePath = "database/complaints_schema.sql";
        
        try {
            String sql = new String(Files.readAllBytes(Paths.get(filePath)));
            // Split by semicolon if multiple statements, but usually executescript works if driver supports it.
            // MySQL JDBC might need allowMultiQueries=true.
            // Or split manually.
            
            String[] statements = sql.split(";");
            
            try (Connection conn = DatabaseConnection.getInstance().getConnection();
                 Statement st = conn.createStatement()) {
                
                for (String s : statements) {
                    if (s.trim().isEmpty()) continue;
                    System.out.println("Executing: " + s.substring(0, Math.min(s.length(), 50)) + "...");
                    st.execute(s);
                }
                System.out.println("Migration successful!");
            }
            
        } catch (Exception e) {
            e.printStackTrace();
            System.err.println("Migration failed: " + e.getMessage());
        }
    }
}
