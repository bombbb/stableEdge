package com.stableedge.service;

import com.stableedge.config.ConfigManager;
import com.stableedge.model.DepthData;
import com.stableedge.model.TickerData;
import com.stableedge.websocket.MarketDataHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 套利机会检测器
 * 
 * 负责实时监控两个交易对的价格差，检测套利机会
 * 功能：
 * - 每100ms检测一次套利机会（可配置）
 * - 计算价差、滑点、净收益
 * - 风控检查
 * - 调用订单执行器下单
 */
public class ArbitrageDetector {
    private static final Logger logger = LoggerFactory.getLogger(ArbitrageDetector.class);
    
    /** 配置管理器 */
    private final ConfigManager configManager;
    
    /** 市场数据处理器 */
    private final MarketDataHandler marketDataHandler;
    
    /** 策略日志记录器 */
    private final StrategyLogger strategyLogger;
    
    /** 订单执行器 */
    private final OrderExecutor orderExecutor;
    
    /** 定时任务调度器 */
    private ScheduledExecutorService scheduler;
    
    /** 是否正在运行 */
    private final AtomicBoolean isRunning = new AtomicBoolean(false);
    
    /** 上次交易时间（用于冷却机制） */
    private volatile long lastTradeTime = 0;
    
    /** 系统启动时间（用于预热期） */
    private final long systemStartTime = System.currentTimeMillis();
    
    /**
     * 构造函数
     */
    public ArbitrageDetector(ConfigManager configManager, MarketDataHandler marketDataHandler,
                            StrategyLogger strategyLogger, OrderExecutor orderExecutor) {
        this.configManager = configManager;
        this.marketDataHandler = marketDataHandler;
        this.strategyLogger = strategyLogger;
        this.orderExecutor = orderExecutor;
    }
    
    /**
     * 启动套利检测
     */
    public void start() {
        if (isRunning.getAndSet(true)) {
            logger.warn("Arbitrage detector already running");
            return;
        }
        
        logger.info("========== Starting Arbitrage Detector ==========");
        
        long interval = configManager.getLong("arbitrage_check_interval_ms", 100);
        logger.info("Detection interval: {} ms", interval);
        
        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "ArbitrageDetector");
            t.setDaemon(true);
            return t;
        });
        
        // 启动定时检测任务
        scheduler.scheduleAtFixedRate(this::detectOpportunity, 0, interval, TimeUnit.MILLISECONDS);
        
        logger.info("Arbitrage detector started");
    }
    
    /**
     * 检测套利机会
     * 
     * 这是核心检测逻辑，每100ms执行一次
     */
    private void detectOpportunity() {
        try {
            // 检查系统预热期
            long warmupPeriod = configManager.getLong("warmup_period_ms", 30000);
            long elapsed = System.currentTimeMillis() - systemStartTime;
            if (elapsed < warmupPeriod) {
                logger.debug("System warming up, {}ms remaining", warmupPeriod - elapsed);
                return;
            }
            
            // 检查交易冷却时间
            long cooldown = configManager.getLong("trade_cooldown_ms", 5000);
            long timeSinceLastTrade = System.currentTimeMillis() - lastTradeTime;
            if (timeSinceLastTrade < cooldown) {
                logger.debug("Trade cooldown active, {}ms remaining", cooldown - timeSinceLastTrade);
                return;
            }
            
            // 获取最新数据
            TickerData tickerFDUSD = marketDataHandler.getLatestTickerFDUSD();
            TickerData tickerUSDC = marketDataHandler.getLatestTickerUSDC();
            DepthData depthFDUSD = marketDataHandler.getLatestDepthFDUSD();
            DepthData depthUSDC = marketDataHandler.getLatestDepthUSDC();
            
            // 检查数据是否完整
            if (tickerFDUSD == null || tickerUSDC == null || 
                depthFDUSD == null || depthUSDC == null) {
                // 数据不完整，跳过本次检测（DEBUG级别，避免日志过多）
                logger.debug("Incomplete data, skipping detection");
                return;
            }
            
            // 数据对齐检查（如果失败，checkDataAlignment内部会记录日志）
            if (!checkDataAlignment(tickerFDUSD, tickerUSDC)) {
                return;
            }
            
            // 计算价差
            BigDecimal fdusdPrice = tickerFDUSD.getBestAskPrice();
            BigDecimal usdcPrice = tickerUSDC.getBestBidPrice();
            
            // 场景1：买入FDUSDUSDT，卖出USDCUSDT
            BigDecimal spread1 = usdcPrice.subtract(fdusdPrice);
            double spreadRatio1 = spread1.divide(fdusdPrice, 8, RoundingMode.HALF_UP).doubleValue();
            
            // 场景2：买入USDCUSDT，卖出FDUSDUSDT
            BigDecimal fdusdBid = tickerFDUSD.getBestBidPrice();
            BigDecimal usdcAsk = tickerUSDC.getBestAskPrice();
            BigDecimal spread2 = fdusdBid.subtract(usdcAsk);
            double spreadRatio2 = spread2.divide(usdcAsk, 8, RoundingMode.HALF_UP).doubleValue();
            
            // 选择价差更大的方向
            boolean direction1 = spreadRatio1 > spreadRatio2;
            double bestSpread = direction1 ? spreadRatio1 : spreadRatio2;
            
            // 检查价差阈值
            double targetSpread = configManager.getDouble("target_spread");
            
            // 价差不足时，DEBUG级别记录（避免日志过多）
            if (bestSpread < targetSpread) {
                logger.debug("Spread insufficient: {:.6f}% < {:.6f}%", bestSpread * 100, targetSpread * 100);
                return; // 价差不足，不下单
            }
            
            // 价差足够，开始记录详细策略日志
            logger.info("\n[Arbitrage Detection] Potential opportunity found");
            logger.info("  - FDUSD Price: {}", tickerFDUSD.getLastPrice());
            logger.info("  - USDC Price: {}", tickerUSDC.getLastPrice());
            logger.info("  - Direction: {}", direction1 ? "Buy FDUSD/Sell USDC" : "Buy USDC/Sell FDUSD");
            
            strategyLogger.logSpreadCheck(bestSpread, targetSpread, true);
            
            // 计算滑点（基于订单簿深度）
            double tradeAmount = configManager.getDouble("trade_amount");
            SlippageResult slippageResult = calculateSlippage(
                direction1 ? depthFDUSD : depthUSDC,
                direction1 ? depthUSDC : depthFDUSD,
                BigDecimal.valueOf(tradeAmount),
                direction1
            );
            
            if (slippageResult == null) {
                logger.warn("✗ Slippage calculation failed, skipping detection");
                return;
            }
            
            // 检查滑点限制
            double maxSlippage = configManager.getDouble("max_slippage");
            double totalSlippage = slippageResult.buySlippage + slippageResult.sellSlippage;
            strategyLogger.logSlippageCheck(
                slippageResult.buySlippage, 
                slippageResult.sellSlippage,
                totalSlippage,
                maxSlippage,
                totalSlippage <= maxSlippage
            );
            
            if (totalSlippage > maxSlippage) {
                return; // 滑点过大，不下单
            }
            
            // 计算手续费（实际金额，USDT）
            double makerFeeRate = configManager.getDouble("maker_fee_rate", 0.0);
            double takerFeeRate = configManager.getDouble("taker_fee_rate", 0.0);
            double feeAmount = (makerFeeRate + takerFeeRate) * tradeAmount;
            
            // 计算净收益（实际金额，USDT）
            // 价差金额 = 价差比例 × 交易金额
            double spreadAmount = bestSpread * tradeAmount;
            // 滑点金额 = 滑点比例 × 交易金额
            double slippageAmount = totalSlippage * tradeAmount;
            // 净收益 = 价差金额 - 滑点金额 - 手续费金额
            double netProfitAmount = spreadAmount - slippageAmount - feeAmount;
            
            // 检查最低盈利要求
            double minProfitAmount = configManager.getDouble("min_profit_amount", 0.5);
            
            strategyLogger.logNetProfitCheck(
                bestSpread, totalSlippage, (makerFeeRate + takerFeeRate), 
                netProfitAmount / tradeAmount, netProfitAmount >= minProfitAmount
            );
            
            if (netProfitAmount < minProfitAmount) {
                logger.debug("Net profit {} USDT < min profit {} USDT, skipping", 
                           netProfitAmount, minProfitAmount);
                return; // 净收益不足，不下单
            }
            
            // 风控检查：查询当前持仓
            double currentExposure = getCurrentExposure();
            double maxExposure = configManager.getDouble("max_exposure_amount");
            boolean riskPassed = (currentExposure + tradeAmount) <= maxExposure;
            strategyLogger.logRiskCheck(currentExposure, tradeAmount, maxExposure, riskPassed);
            
            if (!riskPassed) {
                return; // 风控不通过，不下单
            }
            
            // 所有检查通过，执行下单
            strategyLogger.logOrderDecision(true, "All checks passed, executing arbitrage trade");
            
            // 更新最后交易时间
            lastTradeTime = System.currentTimeMillis();
            
            if (direction1) {
                // 买入FDUSDUSDT，卖出USDCUSDT
                orderExecutor.executeArbitrageOrder(
                    "FDUSDUSDT", "BUY", 
                    "USDCUSDT", "SELL",
                    BigDecimal.valueOf(tradeAmount),
                    slippageResult.buyPrice,
                    slippageResult.sellPrice
                );
            } else {
                // 买入USDCUSDT，卖出FDUSDUSDT
                orderExecutor.executeArbitrageOrder(
                    "USDCUSDT", "BUY",
                    "FDUSDUSDT", "SELL",
                    BigDecimal.valueOf(tradeAmount),
                    slippageResult.buyPrice,
                    slippageResult.sellPrice
                );
            }
            
        } catch (Exception e) {
            logger.error("Arbitrage detection error", e);
        }
    }
    
    /**
     * 数据对齐检查
     */
    private boolean checkDataAlignment(TickerData ticker1, TickerData ticker2) {
        long time1 = ticker1.getReceiveTime().toEpochSecond(java.time.ZoneOffset.UTC) * 1000;
        long time2 = ticker2.getReceiveTime().toEpochSecond(java.time.ZoneOffset.UTC) * 1000;
        long timeSkew = Math.abs(time1 - time2);
        
        long maxSkew = configManager.getLong("max_skew_ms");
        boolean passed = timeSkew <= maxSkew;
        
        // 只有不通过时才记录（DEBUG级别）
        if (!passed) {
            logger.debug("Data alignment check failed: time skew {}ms > max tolerance {}ms", timeSkew, maxSkew);
        }
        
        return passed;
    }
    
    /**
     * 计算滑点
     */
    private SlippageResult calculateSlippage(DepthData buyDepth, DepthData sellDepth, 
                                            BigDecimal tradeAmount, boolean direction1) {
        try {
            // 计算买入加权平均价
            BigDecimal buyWeightedPrice = buyDepth.calculateAskWeightedPrice(tradeAmount);
            if (buyWeightedPrice == null) {
                return null;
            }
            
            // 计算卖出加权平均价
            BigDecimal sellWeightedPrice = sellDepth.calculateBidWeightedPrice(tradeAmount);
            if (sellWeightedPrice == null) {
                return null;
            }
            
            // 计算滑点
            BigDecimal buyBestPrice = buyDepth.getBestAskPrice();
            BigDecimal sellBestPrice = sellDepth.getBestBidPrice();
            
            double buySlippage = buyWeightedPrice.subtract(buyBestPrice)
                                .divide(buyBestPrice, 8, RoundingMode.HALF_UP)
                                .doubleValue();
            
            double sellSlippage = sellBestPrice.subtract(sellWeightedPrice)
                                 .divide(sellBestPrice, 8, RoundingMode.HALF_UP)
                                 .doubleValue();
            
            return new SlippageResult(buyWeightedPrice, sellWeightedPrice, 
                                     buySlippage, sellSlippage);
        } catch (Exception e) {
            logger.error("Failed to calculate slippage", e);
            return null;
        }
    }
    
    /**
     * 滑点计算结果
     */
    private static class SlippageResult {
        final BigDecimal buyPrice;
        final BigDecimal sellPrice;
        final double buySlippage;
        final double sellSlippage;
        
        SlippageResult(BigDecimal buyPrice, BigDecimal sellPrice, 
                      double buySlippage, double sellSlippage) {
            this.buyPrice = buyPrice;
            this.sellPrice = sellPrice;
            this.buySlippage = buySlippage;
            this.sellSlippage = sellSlippage;
        }
    }
    
    /**
     * 获取当前持仓金额（用于风控检查）
     */
    private double getCurrentExposure() {
        try {
            String sql = "SELECT COALESCE(SUM(quantity * entry_price), 0) as total_exposure " +
                        "FROM position WHERE status = 'OPEN'";
            
            com.stableedge.config.DatabaseConfig dbConfig = 
                com.stableedge.config.DatabaseConfig.getInstance();
            
            try (java.sql.Connection conn = dbConfig.getConnection();
                 java.sql.PreparedStatement stmt = conn.prepareStatement(sql);
                 java.sql.ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getDouble("total_exposure");
                }
            }
        } catch (Exception e) {
            logger.error("Failed to get current exposure", e);
        }
        return 0.0;
    }
    
    /**
     * 停止套利检测
     */
    public void stop() {
        if (!isRunning.getAndSet(false)) {
            return;
        }
        
        logger.info("Stopping arbitrage detector...");
        
        if (scheduler != null) {
            scheduler.shutdown();
            try {
                if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                    scheduler.shutdownNow();
                }
            } catch (InterruptedException e) {
                scheduler.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
        
        logger.info("Arbitrage detector stopped");
    }
}

