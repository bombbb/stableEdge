package com.stableedge.service;

import java.math.BigDecimal;

/**
 * 订单执行器接口
 * 
 * 定义订单执行的标准接口，支持模拟和真实两种实现
 */
public interface OrderExecutor {
    /**
     * 执行套利订单
     * 
     * @param buySymbol 买入交易对
     * @param buySide 买入方向（BUY）
     * @param sellSymbol 卖出交易对
     * @param sellSide 卖出方向（SELL）
     * @param tradeAmount 交易金额（USDT）
     * @param buyPrice 买入价格
     * @param sellPrice 卖出价格
     */
    void executeArbitrageOrder(String buySymbol, String buySide,
                               String sellSymbol, String sellSide,
                               BigDecimal tradeAmount,
                               BigDecimal buyPrice, BigDecimal sellPrice);
}






