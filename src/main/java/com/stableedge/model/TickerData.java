package com.stableedge.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

/**
 * 实时价格数据模型
 */
public class TickerData {
    private String symbol;
    private BigDecimal bestBidPrice;
    private BigDecimal bestBidQty;
    private BigDecimal bestAskPrice;
    private BigDecimal bestAskQty;
    private BigDecimal lastPrice;
    private BigDecimal volume;
    private LocalDateTime receiveTime;

    public TickerData() {
        this.receiveTime = LocalDateTime.now();
    }

    public String getSymbol() {
        return symbol;
    }

    public void setSymbol(String symbol) {
        this.symbol = symbol;
    }

    public BigDecimal getBestBidPrice() {
        return bestBidPrice;
    }

    public void setBestBidPrice(BigDecimal bestBidPrice) {
        this.bestBidPrice = bestBidPrice;
    }

    public BigDecimal getBestBidQty() {
        return bestBidQty;
    }

    public void setBestBidQty(BigDecimal bestBidQty) {
        this.bestBidQty = bestBidQty;
    }

    public BigDecimal getBestAskPrice() {
        return bestAskPrice;
    }

    public void setBestAskPrice(BigDecimal bestAskPrice) {
        this.bestAskPrice = bestAskPrice;
    }

    public BigDecimal getBestAskQty() {
        return bestAskQty;
    }

    public void setBestAskQty(BigDecimal bestAskQty) {
        this.bestAskQty = bestAskQty;
    }

    public BigDecimal getLastPrice() {
        return lastPrice;
    }

    public void setLastPrice(BigDecimal lastPrice) {
        this.lastPrice = lastPrice;
    }

    public BigDecimal getVolume() {
        return volume;
    }

    public void setVolume(BigDecimal volume) {
        this.volume = volume;
    }

    public LocalDateTime getReceiveTime() {
        return receiveTime;
    }

    public void setReceiveTime(LocalDateTime receiveTime) {
        this.receiveTime = receiveTime;
    }

    /**
     * 计算买卖价差
     */
    public BigDecimal getSpread() {
        if (bestBidPrice != null && bestAskPrice != null) {
            return bestAskPrice.subtract(bestBidPrice);
        }
        return BigDecimal.ZERO;
    }

    /**
     * 计算价差百分比
     */
    public BigDecimal getSpreadPercentage() {
        if (bestBidPrice != null && bestAskPrice != null && bestBidPrice.compareTo(BigDecimal.ZERO) > 0) {
            return getSpread().divide(bestBidPrice, 6, RoundingMode.HALF_UP)
                    .multiply(new BigDecimal("100"));
        }
        return BigDecimal.ZERO;
    }

    @Override
    public String toString() {
        return String.format("Ticker[%s] Bid: %s@%s Ask: %s@%s Last: %s Spread: %s (%.4f%%)",
                symbol,
                bestBidPrice, bestBidQty,
                bestAskPrice, bestAskQty,
                lastPrice,
                getSpread(),
                getSpreadPercentage().doubleValue());
    }
}

