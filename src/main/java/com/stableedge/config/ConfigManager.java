package com.stableedge.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 配置管理器
 * 
 * 负责从数据库加载系统配置到内存，供整个系统使用。
 * 启动时加载所有配置，运行时从内存读取，提高性能。
 * 
 * 配置修改后需要重启系统生效。
 */
public class ConfigManager {
    private static final Logger logger = LoggerFactory.getLogger(ConfigManager.class);
    
    /** 单例实例 */
    private static volatile ConfigManager instance;
    
    /** 内存中的配置缓存（线程安全） */
    private final Map<String, String> configCache = new ConcurrentHashMap<>();
    
    /** 数据库配置 */
    private final DatabaseConfig databaseConfig = DatabaseConfig.getInstance();
    
    /** 是否已初始化 */
    private volatile boolean initialized = false;
    
    /**
     * 私有构造函数（单例模式）
     */
    private ConfigManager() {
    }
    
    /**
     * 获取单例实例
     * 
     * @return ConfigManager实例
     */
    public static ConfigManager getInstance() {
        if (instance == null) {
            synchronized (ConfigManager.class) {
                if (instance == null) {
                    instance = new ConfigManager();
                }
            }
        }
        return instance;
    }
    
    /**
     * 初始化配置管理器
     * 从数据库加载所有配置到内存
     * 
     * @throws Exception 如果初始化失败
     */
    public void initialize() throws Exception {
        if (initialized) {
            logger.warn("Config manager already initialized, skipping duplicate initialization");
            return;
        }
        
        logger.info("========== Initializing Config Manager ==========");
        
        try (Connection conn = getConnection()) {
            String sql = "SELECT config_key, config_value, config_type, category, description " +
                        "FROM system_config ORDER BY category, config_key";
            
            try (PreparedStatement stmt = conn.prepareStatement(sql);
                 ResultSet rs = stmt.executeQuery()) {
                
                int count = 0;
                while (rs.next()) {
                    String key = rs.getString("config_key");
                    String value = rs.getString("config_value");
                    String type = rs.getString("config_type");
                    String category = rs.getString("category");
                    String description = rs.getString("description");
                    
                    // 验证配置值类型
                    validateConfigValue(value, type, key);
                    
                    // 存入缓存
                    configCache.put(key, value);
                    count++;
                    
                    logger.debug("Loading config: {} = {} ({}) - {}", key, value, category, description);
                }
                
                logger.info("Successfully loaded {} config items into memory", count);
                
            }
        } catch (SQLException e) {
            logger.error("Failed to load config", e);
            throw new Exception("Config manager initialization failed: " + e.getMessage(), e);
        }
        
        // 先设置初始化标志，再打印配置
        initialized = true;
        
        // 打印关键配置
        printKeyConfigs();
        
        logger.info("========== Config Manager Initialization Complete ==========");
    }
    
    /**
     * 打印关键配置信息
     */
    private void printKeyConfigs() {
        logger.info("--- Key Configuration Info ---");
        logger.info("Risk Control Parameters:");
        logger.info("  max_exposure_amount = {} USDT", getDouble("max_exposure_amount"));
        logger.info("  max_exposure_time_ms = {} ms ({} sec)", 
                   getLong("max_exposure_time_ms"), 
                   getLong("max_exposure_time_ms") / 1000);
        logger.info("  panic_close_ratio = {} ({})", 
                   getDouble("panic_close_ratio"),
                   String.format("%.4f%%", getDouble("panic_close_ratio") * 100));
        
        logger.info("Trading Parameters:");
        logger.info("  target_spread = {} ({})", 
                   getDouble("target_spread"),
                   String.format("%.4f%%", getDouble("target_spread") * 100));
        logger.info("  max_slippage = {} ({})", 
                   getDouble("max_slippage"),
                   String.format("%.4f%%", getDouble("max_slippage") * 100));
        logger.info("  trade_amount = {} USDT", getDouble("trade_amount"));
        
        logger.info("Data Parameters:");
        logger.info("  max_skew_ms = {} ms", getLong("max_skew_ms"));
        logger.info("  max_ws_gap_ms = {} ms ({} sec)", 
                   getLong("max_ws_gap_ms"),
                   getLong("max_ws_gap_ms") / 1000);
        logger.info("---");
    }
    
    /**
     * 验证配置值类型
     */
    private void validateConfigValue(String value, String type, String key) {
        try {
            switch (type) {
                case "INTEGER":
                    Integer.parseInt(value);
                    break;
                case "LONG":
                    Long.parseLong(value);
                    break;
                case "DOUBLE":
                    Double.parseDouble(value);
                    break;
                case "BOOLEAN":
                    if (!value.equalsIgnoreCase("true") && !value.equalsIgnoreCase("false")) {
                        throw new IllegalArgumentException("Boolean value must be true or false");
                    }
                    break;
                case "STRING":
                    // 字符串类型无需验证
                    break;
                default:
                    logger.warn("Unknown config type: {} for key: {}", type, key);
            }
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                String.format("Config value type error: key=%s, value=%s, expected_type=%s", key, value, type), e);
        }
    }
    
    /**
     * 获取数据库连接
     */
    private Connection getConnection() throws SQLException {
        return databaseConfig.getConnection();
    }
    
    /**
     * 获取字符串配置
     * 
     * @param key 配置键
     * @return 配置值
     * @throws IllegalStateException 如果配置不存在
     */
    public String getString(String key) {
        checkInitialized();
        String value = configCache.get(key);
        if (value == null) {
            throw new IllegalStateException("Config not found: " + key);
        }
        return value;
    }
    
    /**
     * 获取字符串配置（带默认值）
     * 
     * @param key 配置键
     * @param defaultValue 默认值
     * @return 配置值或默认值
     */
    public String getString(String key, String defaultValue) {
        checkInitialized();
        return configCache.getOrDefault(key, defaultValue);
    }
    
    /**
     * 获取整数配置
     * 
     * @param key 配置键
     * @return 配置值
     * @throws IllegalStateException 如果配置不存在或类型错误
     */
    public int getInt(String key) {
        String value = getString(key);
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new IllegalStateException("Config value is not an integer: " + key + " = " + value, e);
        }
    }
    
    /**
     * 获取整数配置（带默认值）
     * 
     * @param key 配置键
     * @param defaultValue 默认值
     * @return 配置值或默认值
     */
    public int getInt(String key, int defaultValue) {
        String value = configCache.get(key);
        if (value == null) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            logger.warn("Config value is not an integer, using default: {} = {}, default = {}", key, value, defaultValue);
            return defaultValue;
        }
    }
    
    /**
     * 获取长整数配置
     * 
     * @param key 配置键
     * @return 配置值
     * @throws IllegalStateException 如果配置不存在或类型错误
     */
    public long getLong(String key) {
        String value = getString(key);
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            throw new IllegalStateException("Config value is not a long: " + key + " = " + value, e);
        }
    }
    
    /**
     * 获取长整数配置（带默认值）
     * 
     * @param key 配置键
     * @param defaultValue 默认值
     * @return 配置值或默认值
     */
    public long getLong(String key, long defaultValue) {
        String value = configCache.get(key);
        if (value == null) {
            return defaultValue;
        }
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            logger.warn("Config value is not a long, using default: {} = {}, default = {}", key, value, defaultValue);
            return defaultValue;
        }
    }
    
    /**
     * 获取浮点数配置
     * 
     * @param key 配置键
     * @return 配置值
     * @throws IllegalStateException 如果配置不存在或类型错误
     */
    public double getDouble(String key) {
        String value = getString(key);
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            throw new IllegalStateException("Config value is not a double: " + key + " = " + value, e);
        }
    }
    
    /**
     * 获取浮点数配置（带默认值）
     * 
     * @param key 配置键
     * @param defaultValue 默认值
     * @return 配置值或默认值
     */
    public double getDouble(String key, double defaultValue) {
        String value = configCache.get(key);
        if (value == null) {
            return defaultValue;
        }
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            logger.warn("Config value is not a double, using default: {} = {}, default = {}", key, value, defaultValue);
            return defaultValue;
        }
    }
    
    /**
     * 获取布尔配置
     * 
     * @param key 配置键
     * @return 配置值
     * @throws IllegalStateException 如果配置不存在或类型错误
     */
    public boolean getBoolean(String key) {
        String value = getString(key);
        return Boolean.parseBoolean(value);
    }
    
    /**
     * 获取布尔配置（带默认值）
     * 
     * @param key 配置键
     * @param defaultValue 默认值
     * @return 配置值或默认值
     */
    public boolean getBoolean(String key, boolean defaultValue) {
        String value = configCache.get(key);
        if (value == null) {
            return defaultValue;
        }
        return Boolean.parseBoolean(value);
    }
    
    /**
     * 检查是否已初始化
     */
    private void checkInitialized() {
        if (!initialized) {
            throw new IllegalStateException("ConfigManager not initialized, please call initialize() first");
        }
    }
    
    /**
     * 重新加载配置（从数据库）
     * 注意：此方法会清空现有缓存并重新加载
     * 
     * @throws Exception 如果重新加载失败
     */
    public void reload() throws Exception {
        logger.info("Reloading config...");
        configCache.clear();
        initialized = false;
        initialize();
    }
    
    /**
     * 获取所有配置（用于调试）
     * 
     * @return 所有配置的副本
     */
    public Map<String, String> getAllConfigs() {
        checkInitialized();
        return new HashMap<>(configCache);
    }
    
    /**
     * 检查配置是否存在
     * 
     * @param key 配置键
     * @return 是否存在
     */
    public boolean hasConfig(String key) {
        checkInitialized();
        return configCache.containsKey(key);
    }
}

