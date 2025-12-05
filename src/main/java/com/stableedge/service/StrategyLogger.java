package com.stableedge.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;

/**
 * 策略日志记录器
 * 
 * 提供结构化的策略触发日志打印，包括：
 * - 策略触发信息
 * - 当前值 vs 阈值
 * - 决策结果（通过/拒绝）及原因
 * - 参数影响说明
 */
public class StrategyLogger {
    private static final Logger logger = LoggerFactory.getLogger(StrategyLogger.class);
    
    /**
     * 记录价差检测
     */
    public void logSpreadCheck(double currentSpread, double targetSpread, boolean passed) {
        String status = passed ? "[PASS]" : "[REJECT]";
        String reason = passed ? "" : String.format(" (current spread %.6f%% < threshold %.6f%%)", 
                                                    currentSpread * 100, targetSpread * 100);
        
        logger.info("[Strategy] Spread Check");
        logger.info("  - Current Spread: {} ({:.6f}%)", formatDecimal(currentSpread), currentSpread * 100);
        logger.info("  - Threshold: {} ({:.6f}%) [target_spread]", formatDecimal(targetSpread), targetSpread * 100);
        logger.info("  - Result: {} {}", status, reason);
    }
    
    /**
     * 记录滑点检查
     */
    public void logSlippageCheck(double buySlippage, double sellSlippage, double totalSlippage, 
                                double maxSlippage, boolean passed) {
        String status = passed ? "[PASS]" : "[REJECT]";
        String reason = passed ? "" : String.format(" (total slippage %.6f%% > max slippage %.6f%%)", 
                                                    totalSlippage * 100, maxSlippage * 100);
        
        logger.info("[Strategy] Slippage Check");
        logger.info("  - Buy Slippage: {} ({:.6f}%)", formatDecimal(buySlippage), buySlippage * 100);
        logger.info("  - Sell Slippage: {} ({:.6f}%)", formatDecimal(sellSlippage), sellSlippage * 100);
        logger.info("  - Total Slippage: {} ({:.6f}%)", formatDecimal(totalSlippage), totalSlippage * 100);
        logger.info("  - Max Slippage: {} ({:.6f}%) [max_slippage]", formatDecimal(maxSlippage), maxSlippage * 100);
        logger.info("  - Result: {} {}", status, reason);
    }
    
    /**
     * 记录净收益计算
     */
    public void logNetProfitCheck(double spread, double totalSlippage, double totalFee, 
                                 double netProfit, boolean passed) {
        String status = passed ? "[PASS]" : "[REJECT]";
        String reason = passed ? "" : " (net profit <= 0, no profit after costs)";
        
        logger.info("[Strategy] Net Profit Check");
        logger.info("  - Spread: {} ({:.6f}%)", formatDecimal(spread), spread * 100);
        logger.info("  - Total Slippage: {} ({:.6f}%)", formatDecimal(totalSlippage), totalSlippage * 100);
        logger.info("  - Total Fee: {} ({:.6f}%)", formatDecimal(totalFee), totalFee * 100);
        logger.info("  - Net Profit: {} ({:.6f}%)", formatDecimal(netProfit), netProfit * 100);
        logger.info("  - Result: {} {}", status, reason);
    }
    
    /**
     * 记录风控检查
     */
    public void logRiskCheck(double currentExposure, double tradeAmount, 
                           double maxExposure, boolean passed) {
        String status = passed ? "[PASS]" : "[REJECT]";
        String reason = passed ? "" : String.format(" (current exposure %.2f + trade amount %.2f > max exposure %.2f)", 
                                                    currentExposure, tradeAmount, maxExposure);
        
        logger.info("[Strategy] Risk Control Check");
        logger.info("  - Current Exposure: {} USDT", formatDecimal(currentExposure));
        logger.info("  - Trade Amount: {} USDT", formatDecimal(tradeAmount));
        logger.info("  - Max Exposure: {} USDT [max_exposure_amount]", formatDecimal(maxExposure));
        logger.info("  - Result: {} {}", status, reason);
    }
    
    /**
     * 记录数据对齐检查
     */
    public void logDataAlignmentCheck(long timeSkew, long maxSkew, boolean passed) {
        String status = passed ? "[PASS]" : "[REJECT]";
        String reason = passed ? "" : String.format(" (time skew %dms > max tolerance %dms)", 
                                                    timeSkew, maxSkew);
        
        logger.info("[Strategy] Data Alignment Check");
        logger.info("  - Time Skew: {} ms", timeSkew);
        logger.info("  - Max Tolerance: {} ms [max_skew_ms]", maxSkew);
        logger.info("  - Result: {} {}", status, reason);
    }
    
    /**
     * 记录套利机会检测开始
     */
    public void logArbitrageDetectionStart(String symbol1, BigDecimal price1, 
                                          String symbol2, BigDecimal price2) {
        logger.info("\n[Arbitrage Detection] Starting opportunity detection");
        logger.info("  - {}: {}", symbol1, price1);
        logger.info("  - {}: {}", symbol2, price2);
    }
    
    /**
     * 记录下单决策
     */
    public void logOrderDecision(boolean accepted, String reason) {
        String status = accepted ? "[ACCEPT]" : "[REJECT]";
        logger.info("[Order Decision] {}", status);
        if (reason != null && !reason.isEmpty()) {
            logger.info("  - Reason: {}", reason);
        }
    }
    
    /**
     * 记录持仓监控
     */
    public void logPositionMonitor(String symbol, BigDecimal entryPrice, BigDecimal currentPrice, 
                                  long exposureTime, long maxExposureTime) {
        double priceChange = currentPrice.subtract(entryPrice)
                            .divide(entryPrice, 6, java.math.RoundingMode.HALF_UP)
                            .doubleValue() * 100;
        
        logger.info("[Position Monitor] {}", symbol);
        logger.info("  - Entry Price: {}", entryPrice);
        logger.info("  - Current Price: {} (change: {:.4f}%)", currentPrice, priceChange);
        logger.info("  - Exposure Time: {} ms / {} ms [max_exposure_time_ms]", 
                   exposureTime, maxExposureTime);
    }
    
    /**
     * 记录强制平仓触发
     */
    public void logForceClose(String reason, String triggerParam) {
        logger.warn("[Force Close] Triggered");
        logger.warn("  - Reason: {}", reason);
        logger.warn("  - Trigger Param: {}", triggerParam);
    }
    
    /**
     * 格式化小数
     */
    private String formatDecimal(double value) {
        return String.format("%.8f", value);
    }
    
    private String formatDecimal(BigDecimal value) {
        return value.setScale(8, java.math.RoundingMode.HALF_UP).toPlainString();
    }
}




