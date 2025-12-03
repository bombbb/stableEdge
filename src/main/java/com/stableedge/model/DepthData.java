package com.stableedge.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 订单簿深度数据模型
 */
public class DepthData {
    private String symbol;
    private List<PriceLevel> bids;
    private List<PriceLevel> asks;
    private LocalDateTime receiveTime;

    public DepthData() {
        this.bids = new ArrayList<>();
        this.asks = new ArrayList<>();
        this.receiveTime = LocalDateTime.now();
    }

    public String getSymbol() {
        return symbol;
    }

    public void setSymbol(String symbol) {
        this.symbol = symbol;
    }

    public List<PriceLevel> getBids() {
        return bids;
    }

    public void setBids(List<PriceLevel> bids) {
        this.bids = bids;
    }

    public List<PriceLevel> getAsks() {
        return asks;
    }

    public void setAsks(List<PriceLevel> asks) {
        this.asks = asks;
    }

    public LocalDateTime getReceiveTime() {
        return receiveTime;
    }

    public void setReceiveTime(LocalDateTime receiveTime) {
        this.receiveTime = receiveTime;
    }

    /**
     * 获取最佳买价
     */
    public BigDecimal getBestBidPrice() {
        return bids.isEmpty() ? null : bids.get(0).getPrice();
    }

    /**
     * 获取最佳卖价
     */
    public BigDecimal getBestAskPrice() {
        return asks.isEmpty() ? null : asks.get(0).getPrice();
    }

    /**
     * 计算指定数量在买单侧的加权平均价
     */
    public BigDecimal calculateBidWeightedPrice(BigDecimal targetQty) {
        BigDecimal totalCost = BigDecimal.ZERO;
        BigDecimal remainingQty = targetQty;
        
        for (PriceLevel bid : bids) {
            if (remainingQty.compareTo(BigDecimal.ZERO) <= 0) {
                break;
            }
            BigDecimal qty = bid.getQuantity().min(remainingQty);
            totalCost = totalCost.add(bid.getPrice().multiply(qty));
            remainingQty = remainingQty.subtract(qty);
        }
        
        if (targetQty.subtract(remainingQty).compareTo(BigDecimal.ZERO) > 0) {
            return totalCost.divide(targetQty.subtract(remainingQty), 8, RoundingMode.HALF_UP);
        }
        return null;
    }

    /**
     * 计算指定数量在卖单侧的加权平均价
     */
    public BigDecimal calculateAskWeightedPrice(BigDecimal targetQty) {
        BigDecimal totalCost = BigDecimal.ZERO;
        BigDecimal remainingQty = targetQty;
        
        for (PriceLevel ask : asks) {
            if (remainingQty.compareTo(BigDecimal.ZERO) <= 0) {
                break;
            }
            BigDecimal qty = ask.getQuantity().min(remainingQty);
            totalCost = totalCost.add(ask.getPrice().multiply(qty));
            remainingQty = remainingQty.subtract(qty);
        }
        
        if (targetQty.subtract(remainingQty).compareTo(BigDecimal.ZERO) > 0) {
            return totalCost.divide(targetQty.subtract(remainingQty), 8, RoundingMode.HALF_UP);
        }
        return null;
    }

    @Override
    public String toString() {
        return String.format("Depth[%s] Bids: %d levels, Asks: %d levels, BestBid: %s, BestAsk: %s",
                symbol, bids.size(), asks.size(),
                getBestBidPrice(), getBestAskPrice());
    }

    /**
     * 价格档位
     */
    public static class PriceLevel {
        private BigDecimal price;
        private BigDecimal quantity;

        public PriceLevel(BigDecimal price, BigDecimal quantity) {
            this.price = price;
            this.quantity = quantity;
        }

        public BigDecimal getPrice() {
            return price;
        }

        public void setPrice(BigDecimal price) {
            this.price = price;
        }

        public BigDecimal getQuantity() {
            return quantity;
        }

        public void setQuantity(BigDecimal quantity) {
            this.quantity = quantity;
        }
    }
}

