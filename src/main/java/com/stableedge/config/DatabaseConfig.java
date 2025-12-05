package com.stableedge.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * 数据库配置管理
 * 
 * 负责读取和管理数据库连接配置信息。
 * 配置优先级：
 * 1. 环境变量（DB_PASSWORD）
 * 2. database.properties 配置文件
 */
public class DatabaseConfig {
    private static final Logger logger = LoggerFactory.getLogger(DatabaseConfig.class);
    
    /** 单例实例 */
    private static volatile DatabaseConfig instance;
    
    /** 配置属性 */
    private final Properties properties;
    
    /** 数据库连接URL */
    private final String dbUrl;
    
    /** 数据库用户名 */
    private final String dbUsername;
    
    /** 数据库密码 */
    private final String dbPassword;
    
    /**
     * 私有构造函数（单例模式）
     */
    private DatabaseConfig() {
        properties = new Properties();
        loadProperties();
        
        // 读取配置，优先使用环境变量
        dbUrl = properties.getProperty("db.url", "jdbc:postgresql://localhost:5432/stableedge_db");
        dbUsername = properties.getProperty("db.username", "stableedge_user");
        
        // 密码优先从环境变量读取
        String envPassword = System.getenv("DB_PASSWORD");
        if (envPassword != null && !envPassword.isEmpty()) {
            dbPassword = envPassword;
            logger.info("Using environment variable DB_PASSWORD for database password");
        } else {
            dbPassword = properties.getProperty("db.password", "stableedge_password_2024");
            logger.info("Using database password from config file");
        }
        
        logger.info("Database config loaded: URL={}, Username={}", dbUrl, dbUsername);
    }
    
    /**
     * 加载配置文件
     */
    private void loadProperties() {
        try (InputStream input = getClass().getClassLoader()
                .getResourceAsStream("database.properties")) {
            if (input == null) {
                logger.warn("database.properties file not found, using default config");
                return;
            }
            properties.load(input);
            logger.debug("Successfully loaded database.properties config file");
        } catch (IOException e) {
            logger.error("Failed to load database.properties, using default config", e);
        }
    }
    
    /**
     * 获取单例实例
     * 
     * @return DatabaseConfig实例
     */
    public static DatabaseConfig getInstance() {
        if (instance == null) {
            synchronized (DatabaseConfig.class) {
                if (instance == null) {
                    instance = new DatabaseConfig();
                }
            }
        }
        return instance;
    }
    
    /**
     * 获取数据库连接URL
     * 
     * @return 数据库连接URL
     */
    public String getDbUrl() {
        return dbUrl;
    }
    
    /**
     * 获取数据库用户名
     * 
     * @return 数据库用户名
     */
    public String getDbUsername() {
        return dbUsername;
    }
    
    /**
     * 获取数据库密码
     * 
     * @return 数据库密码
     */
    public String getDbPassword() {
        return dbPassword;
    }
    
    /**
     * 获取数据库连接
     * 
     * @return 数据库连接
     * @throws SQLException 如果连接失败
     */
    public Connection getConnection() throws SQLException {
        try {
            // 显式加载 PostgreSQL 驱动
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException e) {
            logger.error("PostgreSQL driver not found", e);
            throw new SQLException("PostgreSQL driver not found", e);
        }
        
        return DriverManager.getConnection(dbUrl, dbUsername, dbPassword);
    }
    
    /**
     * 测试数据库连接
     * 
     * @return 连接是否成功
     */
    public boolean testConnection() {
        try (Connection conn = getConnection()) {
            logger.info("Database connection test successful");
            return true;
        } catch (SQLException e) {
            logger.error("Database connection test failed: {}", e.getMessage());
            return false;
        }
    }
    
    /**
     * 打印数据库配置信息（不显示密码）
     */
    public void printConfig() {
        logger.info("========== Database Configuration ==========");
        logger.info("URL: {}", dbUrl);
        logger.info("Username: {}", dbUsername);
        logger.info("Password: {}****", dbPassword.substring(0, Math.min(4, dbPassword.length())));
        logger.info("=============================================");
    }
}




