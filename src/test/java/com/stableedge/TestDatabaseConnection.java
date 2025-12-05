package com.stableedge;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

/**
 * 测试数据库连接工具
 * 用于测试不同密码的数据库连接
 */
public class TestDatabaseConnection {
    
    private static final String DB_URL = "jdbc:postgresql://localhost:5432/stableedge_db";
    private static final String DB_USER = "stableedge_user";
    
    // 尝试的密码列表
    private static final String[] PASSWORDS_TO_TRY = {
        "stableedge_db_2025",
        "stableedge_password_2024",
        "password",
        "postgres",
        "admin",
        "stableedge",
        "123456"
    };
    
    public static void main(String[] args) {
        System.out.println("========================================");
        System.out.println("Testing Database Connection");
        System.out.println("========================================");
        System.out.println();
        System.out.println("Database URL: " + DB_URL);
        System.out.println("Username: " + DB_USER);
        System.out.println();
        
        boolean connected = false;
        String workingPassword = null;
        
        for (String password : PASSWORDS_TO_TRY) {
            System.out.println("Trying password: " + password);
            try {
                Class.forName("org.postgresql.Driver");
                Connection conn = DriverManager.getConnection(DB_URL, DB_USER, password);
                
                // 测试查询
                Statement stmt = conn.createStatement();
                ResultSet rs = stmt.executeQuery("SELECT version()");
                if (rs.next()) {
                    System.out.println("✓ Connection successful!");
                    System.out.println("  Database version: " + rs.getString(1).substring(0, 50) + "...");
                    workingPassword = password;
                    connected = true;
                }
                rs.close();
                stmt.close();
                conn.close();
                break;
                
            } catch (Exception e) {
                System.out.println("✗ Connection failed: " + e.getMessage());
            }
            System.out.println();
        }
        
        System.out.println("========================================");
        if (connected) {
            System.out.println("Found correct password: " + workingPassword);
            System.out.println();
            System.out.println("Please update password in the following files:");
            System.out.println("1. src/main/resources/database.properties");
            System.out.println("   db.password=" + workingPassword);
        } else {
            System.out.println("All password attempts failed!");
            System.out.println();
            System.out.println("Possible solutions:");
            System.out.println("1. Check if database is running");
            System.out.println("2. Check if username is correct");
            System.out.println("3. Rebuild database container");
        }
        System.out.println("========================================");
    }
}




