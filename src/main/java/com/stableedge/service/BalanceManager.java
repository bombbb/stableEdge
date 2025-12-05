package com.stableedge.service;

import com.stableedge.config.ConfigManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.*;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;

/**
 * 余额管理器
 * 
 * 负责管理账户余额，支持模拟和真实两种模式：
 * - 模拟模式：使用固定初始资金（默认3000 USDT），所有交易在内存中模拟
 * - 真实模式：从Binance API获取真实余额（未来实现）
 * 
 * 功能：
 * - 启动时加载余额到内存
 * - 余额查询、更新、扣减、增加
 * - 余额变化记录到数据库
 */
public class BalanceManager {
    private static final Logger logger = LoggerFactory.getLogger(BalanceManager.class);
    
    /** 配置管理器 */
    private final ConfigManager configManager;
    
    /** 内存中的余额缓存（线程安全） */
    private final Map<String, BigDecimal> balanceCache = new ConcurrentHashMap<>();
    
    /** 可用余额缓存（扣除持仓占用） */
    private final Map<String, BigDecimal> availableBalanceCache = new ConcurrentHashMap<>();
    
    /** 数据库配置 */
    private final com.stableedge.config.DatabaseConfig databaseConfig = 
            com.stableedge.config.DatabaseConfig.getInstance();
    
    /** 是否已初始化 */
    private volatile boolean initialized = false;
    
    /** 用户模式 */
    private String userMode;
    
    /**
     * 构造函数
     */
    public BalanceManager() {
        this.configManager = ConfigManager.getInstance();
    }
    
    /**
     * 初始化余额管理器
     * 
     * 1. 从配置获取用户模式
     * 2. 模拟模式：初始化3000 USDT，写入数据库
     * 3. 真实模式：从Binance API获取余额（未来实现）
     * 4. 从数据库加载余额到内存
     * 
     * @throws Exception 如果初始化失败
     */
    public void initialize() throws Exception {
        if (initialized) {
            logger.warn("BalanceManager already initialized, skipping duplicate initialization");
            return;
        }
        
        logger.info("========== Starting BalanceManager Initialization ==========");
        
        // 获取用户模式
        userMode = configManager.getString("user_mode", "SIMULATION");
        logger.info("User Mode: {}", userMode);
        
        try (Connection conn = getConnection()) {
            if ("SIMULATION".equals(userMode)) {
                // 模拟模式：初始化余额
                initializeSimulationBalance(conn);
            } else if ("REAL".equals(userMode)) {
                // 真实模式：从API获取余额（未来实现）
                logger.warn("REAL mode not implemented yet, using SIMULATION mode");
                initializeSimulationBalance(conn);
            } else {
                throw new IllegalStateException("Unknown user mode: " + userMode);
            }
            
            // 从数据库加载余额到内存
            loadBalancesFromDatabase(conn);
            
        } catch (SQLException e) {
            logger.error("Failed to initialize balance", e);
            throw new Exception("BalanceManager initialization failed: " + e.getMessage(), e);
        }
        
        initialized = true;
        logger.info("========== BalanceManager Initialization Complete ==========");
    }
    
    /**
     * 初始化模拟余额
     * 
     * 如果数据库中没有余额记录，则创建初始余额（3000 USDT）
     */
    private void initializeSimulationBalance(Connection conn) throws SQLException {
        double initialBalance = configManager.getDouble("simulation_initial_balance", 3000.0);
        BigDecimal balance = BigDecimal.valueOf(initialBalance).setScale(8, RoundingMode.HALF_UP);
        
        String sql = "INSERT INTO account_balance (asset, balance, available_balance, frozen_balance, updated_at) " +
                    "VALUES (?, ?, ?, 0, NOW()) " +
                    "ON CONFLICT (asset) DO UPDATE SET " +
                    "balance = EXCLUDED.balance, " +
                    "available_balance = EXCLUDED.available_balance, " +
                    "updated_at = NOW() " +
                    "WHERE account_balance.balance = 0";
        
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, "USDT");
            stmt.setBigDecimal(2, balance);
            stmt.setBigDecimal(3, balance);
            
            int rows = stmt.executeUpdate();
            if (rows > 0) {
                logger.info("Initialized simulation balance: {} USDT", balance);
            } else {
                logger.debug("Balance already exists, skipping initialization");
            }
        }
    }
    
    /**
     * 从数据库加载余额到内存
     */
    private void loadBalancesFromDatabase(Connection conn) throws SQLException {
        String sql = "SELECT asset, balance, available_balance FROM account_balance";
        
        try (PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            
            int count = 0;
            while (rs.next()) {
                String asset = rs.getString("asset");
                BigDecimal balance = rs.getBigDecimal("balance");
                BigDecimal availableBalance = rs.getBigDecimal("available_balance");
                
                balanceCache.put(asset, balance);
                availableBalanceCache.put(asset, availableBalance);
                count++;
                
                logger.debug("Loaded balance: {} = {} (available: {})", asset, balance, availableBalance);
            }
            
            logger.info("Successfully loaded {} asset balances into memory", count);
        }
    }
    
    /**
     * 获取余额
     * 
     * @param asset 资产类型（USDT, FDUSD, USDC等）
     * @return 余额，如果不存在返回0
     */
    public BigDecimal getBalance(String asset) {
        checkInitialized();
        return balanceCache.getOrDefault(asset, BigDecimal.ZERO);
    }
    
    /**
     * 获取可用余额
     * 
     * @param asset 资产类型
     * @return 可用余额，如果不存在返回0
     */
    public BigDecimal getAvailableBalance(String asset) {
        checkInitialized();
        return availableBalanceCache.getOrDefault(asset, BigDecimal.ZERO);
    }
    
    /**
     * 更新余额
     * 
     * @param asset 资产类型
     * @param changeAmount 变化金额（正数为增加，负数为减少）
     * @param changeType 变化类型（TRADE, COMMISSION等）
     * @param changeReason 变化原因
     * @param orderId 关联订单ID（可选）
     * @param fillId 关联成交ID（可选）
     * @return 更新后的余额
     */
    public BigDecimal updateBalance(String asset, BigDecimal changeAmount, 
                                    String changeType, String changeReason,
                                    Long orderId, Long fillId) {
        checkInitialized();
        
        BigDecimal balanceBefore = getBalance(asset);
        BigDecimal balanceAfter = balanceBefore.add(changeAmount);
        
        // 更新内存
        balanceCache.put(asset, balanceAfter);
        // 可用余额也同步更新（简化处理，实际应该考虑持仓占用）
        availableBalanceCache.put(asset, balanceAfter);
        
        // 更新数据库
        updateBalanceInDatabase(asset, balanceAfter, balanceAfter);
        
        // 记录余额变化
        recordBalanceChange(asset, changeAmount, balanceBefore, balanceAfter, 
                          changeType, changeReason, orderId, fillId, null);
        
        logger.debug("Balance updated: {} {} {} -> {} (change: {})", 
                    asset, balanceBefore, changeAmount.signum() > 0 ? "+" : "", 
                    balanceAfter, changeAmount);
        
        return balanceAfter;
    }
    
    /**
     * 更新数据库余额
     */
    private void updateBalanceInDatabase(String asset, BigDecimal balance, BigDecimal availableBalance) {
        String sql = "INSERT INTO account_balance (asset, balance, available_balance, frozen_balance, updated_at) " +
                    "VALUES (?, ?, ?, 0, NOW()) " +
                    "ON CONFLICT (asset) DO UPDATE SET " +
                    "balance = EXCLUDED.balance, " +
                    "available_balance = EXCLUDED.available_balance, " +
                    "updated_at = NOW()";
        
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, asset);
            stmt.setBigDecimal(2, balance);
            stmt.setBigDecimal(3, availableBalance);
            stmt.executeUpdate();
        } catch (SQLException e) {
            logger.error("Failed to update database balance: {}", asset, e);
        }
    }
    
    /**
     * 记录余额变化到balance_change表
     */
    private void recordBalanceChange(String asset, BigDecimal changeAmount, 
                                     BigDecimal balanceBefore, BigDecimal balanceAfter,
                                     String changeType, String changeReason,
                                     Long orderId, Long fillId, Long positionId) {
        String sql = "INSERT INTO balance_change " +
                    "(asset, change_amount, balance_before, balance_after, change_type, change_reason, " +
                    "order_id, fill_id, position_id, change_time, created_at) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NOW())";
        
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, asset);
            stmt.setBigDecimal(2, changeAmount);
            stmt.setBigDecimal(3, balanceBefore);
            stmt.setBigDecimal(4, balanceAfter);
            stmt.setString(5, changeType);
            stmt.setString(6, changeReason);
            if (orderId != null) {
                stmt.setLong(7, orderId);
            } else {
                stmt.setNull(7, Types.BIGINT);
            }
            if (fillId != null) {
                stmt.setLong(8, fillId);
            } else {
                stmt.setNull(8, Types.BIGINT);
            }
            if (positionId != null) {
                stmt.setLong(9, positionId);
            } else {
                stmt.setNull(9, Types.BIGINT);
            }
            stmt.setTimestamp(10, Timestamp.from(Instant.now()));
            stmt.executeUpdate();
        } catch (SQLException e) {
            logger.error("Failed to record balance change", e);
        }
    }
    
    /**
     * 打印当前余额
     */
    public void printBalances() {
        checkInitialized();
        
        logger.info("\n========== Current Account Balance ==========");
        logger.info("User Mode: {}", userMode);
        
        if (balanceCache.isEmpty()) {
            logger.info("No balance records");
        } else {
            for (Map.Entry<String, BigDecimal> entry : balanceCache.entrySet()) {
                String asset = entry.getKey();
                BigDecimal balance = entry.getValue();
                BigDecimal available = availableBalanceCache.getOrDefault(asset, BigDecimal.ZERO);
                logger.info("  {}: {} (available: {})", asset, balance, available);
            }
        }
        logger.info("=====================================\n");
    }
    
    /**
     * 获取所有余额（用于调试）
     */
    public Map<String, BigDecimal> getAllBalances() {
        checkInitialized();
        return new ConcurrentHashMap<>(balanceCache);
    }
    
    /**
     * 检查是否已初始化
     */
    private void checkInitialized() {
        if (!initialized) {
            throw new IllegalStateException("BalanceManager not initialized, please call initialize() first");
        }
    }
    
    /**
     * 获取数据库连接
     */
    private Connection getConnection() throws SQLException {
        return databaseConfig.getConnection();
    }
    
    /**
     * 获取用户模式
     */
    public String getUserMode() {
        return userMode;
    }
}

