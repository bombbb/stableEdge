package com.stableedge.service;

import com.stableedge.config.ConfigManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.*;
import java.time.Instant;
import java.util.UUID;

/**
 * 默认订单执行器
 * 
 * 统一的订单执行实现，支持模拟和真实两种模式：
 * - 模拟模式：使用模拟资金，记录时标记 is_simulation=true
 * - 真实模式：使用真实API（未来实现），记录时标记 is_simulation=false
 * 
 * 两种模式的处理流程基本一致，只是资金获取方式不同
 */
public class DefaultOrderExecutor implements OrderExecutor {
    private static final Logger logger = LoggerFactory.getLogger(DefaultOrderExecutor.class);
    
    /** 配置管理器 */
    private final ConfigManager configManager;
    
    /** 余额管理器 */
    private final BalanceManager balanceManager;
    
    /** 是否为模拟模式 */
    private final boolean isSimulation;
    
    /** 数据库配置 */
    private final com.stableedge.config.DatabaseConfig databaseConfig = 
            com.stableedge.config.DatabaseConfig.getInstance();
    
    /**
     * 构造函数
     */
    public DefaultOrderExecutor(ConfigManager configManager, BalanceManager balanceManager) {
        this.configManager = configManager;
        this.balanceManager = balanceManager;
        String userMode = configManager.getString("user_mode", "SIMULATION");
        this.isSimulation = "SIMULATION".equals(userMode);
    }
    
    @Override
    public void executeArbitrageOrder(String buySymbol, String buySide,
                                     String sellSymbol, String sellSide,
                                     BigDecimal tradeAmount,
                                     BigDecimal buyPrice, BigDecimal sellPrice) {
        String modeStr = isSimulation ? "SIMULATION" : "REAL";
        logger.info("\n========== [{} MODE] Executing Arbitrage Order ==========", modeStr);
        logger.info("Buy: {} {} USDT @ {}", buySymbol, tradeAmount, buyPrice);
        logger.info("Sell: {} {} USDT @ {}", sellSymbol, tradeAmount, sellPrice);
        
        try {
            // 计算买入数量（基于交易金额和价格）
            BigDecimal buyQuantity = tradeAmount.divide(buyPrice, 8, RoundingMode.HALF_UP);
            
            // 计算手续费
            double makerFeeRate = configManager.getDouble("maker_fee_rate");
            double takerFeeRate = configManager.getDouble("taker_fee_rate");
            BigDecimal buyFee = tradeAmount.multiply(BigDecimal.valueOf(makerFeeRate));
            BigDecimal sellFee = tradeAmount.multiply(BigDecimal.valueOf(takerFeeRate));
            
            // 计算实际成交金额
            BigDecimal buyCost = tradeAmount.add(buyFee);
            BigDecimal sellRevenue = tradeAmount.subtract(sellFee);
            BigDecimal netProfit = sellRevenue.subtract(buyCost);
            
            logger.info("Buy Cost: {} USDT (fee: {})", buyCost, buyFee);
            logger.info("Sell Revenue: {} USDT (fee: {})", sellRevenue, sellFee);
            logger.info("Net Profit: {} USDT", netProfit);
            
            // 创建订单记录
            Long buyOrderId = createOrder(buySymbol, buySide, "LIMIT", buyQuantity, buyPrice, "FILLED");
            Long sellOrderId = createOrder(sellSymbol, sellSide, "LIMIT", buyQuantity, sellPrice, "FILLED");
            
            // 创建成交记录
            Long buyFillId = createFill(buyOrderId, buyPrice, buyQuantity, buyFee, "USDT", true);
            Long sellFillId = createFill(sellOrderId, sellPrice, buyQuantity, sellFee, "USDT", false);
            
            // 创建持仓记录（传递实际净收益）
            Long positionId = createPosition(
                buySymbol, buyQuantity, buyPrice, sellSymbol, 
                sellPrice, buyOrderId, sellOrderId, netProfit
            );
            
            // 更新余额（模拟和真实模式都使用相同的余额管理器）
            // 买入：扣除USDT，增加对应资产
            String buyAsset = extractAsset(buySymbol);
            balanceManager.updateBalance("USDT", buyCost.negate(), "TRADE", 
                                       "Buy " + buySymbol, buyOrderId, buyFillId);
            balanceManager.updateBalance(buyAsset, buyQuantity, "TRADE", 
                                       "Buy " + buySymbol, buyOrderId, buyFillId);
            
            // 卖出：扣除对应资产，增加USDT
            String sellAsset = extractAsset(sellSymbol);
            balanceManager.updateBalance(sellAsset, buyQuantity.negate(), "TRADE", 
                                       "Sell " + sellSymbol, sellOrderId, sellFillId);
            balanceManager.updateBalance("USDT", sellRevenue, "TRADE", 
                                       "Sell " + sellSymbol, sellOrderId, sellFillId);
            
            logger.info("[OK] Order execution completed");
            logger.info("  Buy Order ID: {}, Sell Order ID: {}", buyOrderId, sellOrderId);
            logger.info("  Position ID: {}, Net Profit: {} USDT", positionId, netProfit);
            logger.info("  is_simulation: {}", isSimulation);
            logger.info("=====================================\n");
            
        } catch (Exception e) {
            logger.error("[FAILED] {} order execution failed", modeStr, e);
        }
    }
    
    /**
     * 创建订单记录
     */
    private Long createOrder(String symbol, String side, String type, 
                            BigDecimal quantity, BigDecimal price, String status) throws SQLException {
        String clientOrderId = generateClientOrderId(symbol, side);
        Instant now = Instant.now();
        
        String sql = "INSERT INTO orders " +
                    "(client_order_id, symbol, side, type, quantity, price, status, " +
                    "filled_quantity, filled_price_avg, order_time, " +
                    "is_simulation, created_at) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NOW()) " +
                    "RETURNING order_id";
        
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, clientOrderId);
            stmt.setString(2, symbol);
            stmt.setString(3, side);
            stmt.setString(4, type);
            stmt.setBigDecimal(5, quantity);
            stmt.setBigDecimal(6, price);
            stmt.setString(7, status);
            stmt.setBigDecimal(8, quantity); // 立即成交，成交数量等于订单数量
            stmt.setBigDecimal(9, price); // 成交均价等于订单价格
            stmt.setTimestamp(10, Timestamp.from(now));
            stmt.setBoolean(11, isSimulation); // is_simulation
            
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getLong("order_id");
                }
            }
        }
        
        return null;
    }
    
    /**
     * 创建成交记录
     */
    private Long createFill(Long orderId, BigDecimal price, BigDecimal quantity, 
                           BigDecimal commission, String commissionAsset, boolean isMaker) throws SQLException {
        // 先获取订单信息
        String orderSql = "SELECT client_order_id, symbol, side FROM orders WHERE order_id = ?";
        String clientOrderId = null;
        String symbol = null;
        String side = null;
        
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(orderSql)) {
            stmt.setLong(1, orderId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    clientOrderId = rs.getString("client_order_id");
                    symbol = rs.getString("symbol");
                    side = rs.getString("side");
                }
            }
        }
        
        if (clientOrderId == null) {
            throw new SQLException("Order not found: " + orderId);
        }
        
        BigDecimal quoteQty = price.multiply(quantity);
        BigDecimal expectedPrice = price;
        BigDecimal slippage = BigDecimal.ZERO; // 简化处理，滑点为0
        
        String sql = "INSERT INTO fills " +
                    "(order_id, client_order_id, symbol, side, price, quantity, quote_qty, " +
                    "commission, commission_asset, is_maker, expected_price, actual_price, " +
                    "slippage, slippage_percentage, trade_time, " +
                    "is_simulation, created_at) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NOW()) " +
                    "RETURNING fill_id";
        
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, orderId);
            stmt.setString(2, clientOrderId);
            stmt.setString(3, symbol);
            stmt.setString(4, side);
            stmt.setBigDecimal(5, price);
            stmt.setBigDecimal(6, quantity);
            stmt.setBigDecimal(7, quoteQty);
            stmt.setBigDecimal(8, commission);
            stmt.setString(9, commissionAsset);
            stmt.setBoolean(10, isMaker);
            stmt.setBigDecimal(11, expectedPrice);
            stmt.setBigDecimal(12, price);
            stmt.setBigDecimal(13, slippage);
            stmt.setBigDecimal(14, BigDecimal.ZERO); // 滑点百分比为0
            stmt.setTimestamp(15, Timestamp.from(Instant.now()));
            stmt.setBoolean(16, isSimulation); // is_simulation
            
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getLong("fill_id");
                }
            }
        }
        
        return null;
    }
    
    /**
     * 生成客户端订单ID（幂等性保证）
     */
    private String generateClientOrderId(String symbol, String side) {
        return String.format("%s_%s_%d_%s", symbol, side, 
                           System.currentTimeMillis(), 
                           UUID.randomUUID().toString().substring(0, 8));
    }
    
    /**
     * 从交易对提取资产类型
     * 例如：FDUSDUSDT -> FDUSD, USDCUSDT -> USDC
     */
    private String extractAsset(String symbol) {
        if (symbol.endsWith("USDT")) {
            return symbol.substring(0, symbol.length() - 4);
        }
        return symbol;
    }
    
    /**
     * 创建持仓记录
     */
    private Long createPosition(String buySymbol, BigDecimal quantity, BigDecimal entryPrice,
                                String sellSymbol, BigDecimal exitPrice,
                                Long entryOrderId, Long exitOrderId, BigDecimal netProfit) throws SQLException {
        Instant now = Instant.now();
        
        // 使用实际净收益（已扣除手续费和滑点）
        BigDecimal realizedPnl = netProfit;
        
        String sql = "INSERT INTO position " +
                    "(symbol, side, quantity, entry_price, current_price, " +
                    "unrealized_pnl, realized_pnl, entry_time, exposure_time_ms, status, " +
                    "entry_order_id, exit_order_id, arbitrage_pair_symbol, target_exit_price, " +
                    "max_exposure_time_ms, max_exposure_amount, " +
                    "is_simulation, close_time, created_at) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NOW()) " +
                    "RETURNING position_id";
        
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, buySymbol);
            stmt.setString(2, "LONG");
            stmt.setBigDecimal(3, quantity);
            stmt.setBigDecimal(4, entryPrice);
            stmt.setBigDecimal(5, exitPrice); // 当前价格（已平仓，使用退出价格）
            stmt.setBigDecimal(6, BigDecimal.ZERO); // 未实现盈亏（已平仓）
            stmt.setBigDecimal(7, realizedPnl); // 已实现盈亏
            stmt.setTimestamp(8, Timestamp.from(now));
            stmt.setLong(9, 0L); // 持仓时间（简化处理）
            stmt.setString(10, "CLOSED"); // 状态：已平仓
            stmt.setLong(11, entryOrderId);
            stmt.setLong(12, exitOrderId);
            stmt.setString(13, sellSymbol); // 套利配对交易对
            stmt.setBigDecimal(14, exitPrice); // 目标平仓价格
            stmt.setLong(15, configManager.getLong("max_exposure_time_ms", 20000));
            stmt.setBigDecimal(16, BigDecimal.valueOf(configManager.getDouble("max_exposure_amount", 1000)));
            stmt.setBoolean(17, isSimulation); // is_simulation
            stmt.setTimestamp(18, Timestamp.from(now));
            
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getLong("position_id");
                }
            }
        }
        
        return null;
    }
    
    /**
     * 获取数据库连接
     */
    private Connection getConnection() throws SQLException {
        return databaseConfig.getConnection();
    }
}

