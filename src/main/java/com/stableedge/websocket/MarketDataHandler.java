package com.stableedge.websocket;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.stableedge.model.DepthData;
import com.stableedge.model.TickerData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 市场数据处理器
 * 
 * 负责处理从Binance WebSocket接收到的市场数据
 * 包括Ticker（价格快照）和Depth（订单簿深度）数据
 * 
 * 功能：
 * - 解析WebSocket消息
 * - 存储最新的市场数据
 * - 定时输出数据快照（每秒一次）
 */
public class MarketDataHandler {
    private static final Logger logger = LoggerFactory.getLogger(MarketDataHandler.class);
    
    /** JSON解析器 */
    private final Gson gson = new Gson();
    
    /** 定时任务调度器 */
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2);
    
    // 存储最新的数据（使用AtomicReference保证线程安全）
    /** FDUSDUSDT交易对的Ticker数据 */
    private final AtomicReference<TickerData> latestTickerFDUSD = new AtomicReference<>();
    
    /** USDCUSDT交易对的Ticker数据 */
    private final AtomicReference<TickerData> latestTickerUSDC = new AtomicReference<>();
    
    /** FDUSDUSDT交易对的Depth数据 */
    private final AtomicReference<DepthData> latestDepthFDUSD = new AtomicReference<>();
    
    /** USDCUSDT交易对的Depth数据 */
    private final AtomicReference<DepthData> latestDepthUSDC = new AtomicReference<>();

    /**
     * 构造函数
     * 启动定时打印任务，每秒输出一次市场数据快照
     */
    public MarketDataHandler() {
        // 启动定时打印任务：延迟1秒后开始，之后每1秒执行一次
        scheduler.scheduleAtFixedRate(this::printLatestData, 1, 1, TimeUnit.SECONDS);
        logger.debug("市场数据处理器已启动，日志输出频率：每秒一次");
    }

    /**
     * 处理WebSocket消息
     * 
     * 根据流类型（ticker或depth）分发到相应的处理方法
     * 
     * @param streamName 流名称，如 "fdusdusdt@ticker" 或 "fdusdusdt@depth20@100ms"
     * @param message JSON格式的WebSocket消息
     */
    public void handleMessage(String streamName, String message) {
        try {
            JsonObject json = gson.fromJson(message, JsonObject.class);
            
            if (streamName.contains("@ticker")) {
                handleTickerMessage(streamName, json);
            } else if (streamName.contains("@depth")) {
                handleDepthMessage(streamName, json);
            } else {
                logger.debug("未知的流类型: {}", streamName);
            }
        } catch (Exception e) {
            logger.error("解析消息失败: {}", streamName, e);
        }
    }

    /**
     * 处理Ticker消息
     * 
     * 解析Ticker数据（价格快照），包括：
     * - 最佳买价/买量（best bid）
     * - 最佳卖价/卖量（best ask）
     * - 最新成交价
     * - 24小时成交量
     * 
     * @param streamName 流名称
     * @param json JSON数据对象
     */
    private void handleTickerMessage(String streamName, JsonObject json) {
        try {
            TickerData ticker = new TickerData();
            
            // 从stream名称提取symbol
            String symbol = extractSymbolFromStream(streamName);
            ticker.setSymbol(symbol);
            
            // 解析ticker数据（Binance API字段说明）
            // b: 最佳买价, B: 最佳买量
            // a: 最佳卖价, A: 最佳卖量
            // c: 最新成交价
            // v: 24小时成交量
            ticker.setBestBidPrice(new BigDecimal(json.get("b").getAsString()));
            ticker.setBestBidQty(new BigDecimal(json.get("B").getAsString()));
            ticker.setBestAskPrice(new BigDecimal(json.get("a").getAsString()));
            ticker.setBestAskQty(new BigDecimal(json.get("A").getAsString()));
            ticker.setLastPrice(new BigDecimal(json.get("c").getAsString()));
            ticker.setVolume(new BigDecimal(json.get("v").getAsString()));
            ticker.setReceiveTime(LocalDateTime.now());
            
            // 更新最新数据（根据交易对分类存储）
            if (symbol.equals("FDUSDUSDT")) {
                latestTickerFDUSD.set(ticker);
            } else if (symbol.equals("USDCUSDT")) {
                latestTickerUSDC.set(ticker);
            }
            
        } catch (Exception e) {
            logger.error("处理ticker消息失败: {}", streamName, e);
        }
    }

    /**
     * 处理Depth消息（订单簿深度数据）
     * 
     * 解析订单簿数据，包括：
     * - Bids（买单）：按价格从高到低排列，价格最高的在前
     * - Asks（卖单）：按价格从低到高排列，价格最低的在前
     * 
     * 每个价格档位包含：价格和数量
     * 
     * @param streamName 流名称
     * @param json JSON数据对象
     */
    private void handleDepthMessage(String streamName, JsonObject json) {
        try {
            DepthData depth = new DepthData();
            
            String symbol = extractSymbolFromStream(streamName);
            depth.setSymbol(symbol);
            
            // 解析bids（买单）
            // bids数组格式：[[价格, 数量], [价格, 数量], ...]
            // 按价格从高到低排列，第一档是最高买价
            JsonArray bidsArray = json.getAsJsonArray("bids");
            List<DepthData.PriceLevel> bids = new ArrayList<>();
            for (int i = 0; i < bidsArray.size(); i++) {
                JsonArray level = bidsArray.get(i).getAsJsonArray();
                BigDecimal price = new BigDecimal(level.get(0).getAsString());
                BigDecimal qty = new BigDecimal(level.get(1).getAsString());
                bids.add(new DepthData.PriceLevel(price, qty));
            }
            depth.setBids(bids);
            
            // 解析asks（卖单）
            // asks数组格式：[[价格, 数量], [价格, 数量], ...]
            // 按价格从低到高排列，第一档是最低卖价
            JsonArray asksArray = json.getAsJsonArray("asks");
            List<DepthData.PriceLevel> asks = new ArrayList<>();
            for (int i = 0; i < asksArray.size(); i++) {
                JsonArray level = asksArray.get(i).getAsJsonArray();
                BigDecimal price = new BigDecimal(level.get(0).getAsString());
                BigDecimal qty = new BigDecimal(level.get(1).getAsString());
                asks.add(new DepthData.PriceLevel(price, qty));
            }
            depth.setAsks(asks);
            
            depth.setReceiveTime(LocalDateTime.now());
            
            // 更新最新数据（根据交易对分类存储）
            if (symbol.equals("FDUSDUSDT")) {
                latestDepthFDUSD.set(depth);
            } else if (symbol.equals("USDCUSDT")) {
                latestDepthUSDC.set(depth);
            }
            
        } catch (Exception e) {
            logger.error("处理depth消息失败: {}", streamName, e);
        }
    }

    /**
     * 从流名称中提取交易对符号
     * 
     * 流名称格式示例：
     * - "fdusdusdt@ticker" -> "FDUSDUSDT"
     * - "fdusdusdt@depth20@100ms" -> "FDUSDUSDT"
     * 
     * @param streamName 流名称
     * @return 交易对符号（大写）
     */
    private String extractSymbolFromStream(String streamName) {
        // streamName格式: fdusdusdt@ticker 或 fdusdusdt@depth20@100ms
        String[] parts = streamName.split("@");
        if (parts.length > 0) {
            return parts[0].toUpperCase();
        }
        return streamName;
    }

    /**
     * 打印最新的市场数据快照
     * 
     * 定时任务调用此方法，每秒输出一次市场数据
     * 包括两个交易对的Ticker和Depth数据
     * 
     * 注意：即使某些数据还未到达，也会输出日志，显示"暂无数据"
     * 这样可以确保日志持续输出，便于监控系统运行状态
     */
    private void printLatestData() {
        StringBuilder sb = new StringBuilder("\n========== 市场数据快照 ==========\n");
        
        // FDUSDUSDT数据
        TickerData tickerFDUSD = latestTickerFDUSD.get();
        DepthData depthFDUSD = latestDepthFDUSD.get();
        
        if (tickerFDUSD != null) {
            sb.append(String.format("[FDUSDUSDT Ticker] %s\n", tickerFDUSD));
        } else {
            sb.append("[FDUSDUSDT Ticker] 暂无数据（等待WebSocket数据...）\n");
        }
        
        if (depthFDUSD != null) {
            sb.append(String.format("[FDUSDUSDT Depth] %s\n", depthFDUSD));
            if (depthFDUSD.getBids().size() > 0 && depthFDUSD.getAsks().size() > 0) {
                // 前3档买单：价格最高的3个买单档位
                // 前3档卖单：价格最低的3个卖单档位
                sb.append(String.format("  前3档买单: %s\n", formatTopLevels(depthFDUSD.getBids(), 3)));
                sb.append(String.format("  前3档卖单: %s\n", formatTopLevels(depthFDUSD.getAsks(), 3)));
            }
        } else {
            sb.append("[FDUSDUSDT Depth] 暂无数据（等待WebSocket数据...）\n");
        }
        
        sb.append("\n");
        
        // USDCUSDT数据
        TickerData tickerUSDC = latestTickerUSDC.get();
        DepthData depthUSDC = latestDepthUSDC.get();
        
        if (tickerUSDC != null) {
            sb.append(String.format("[USDCUSDT Ticker] %s\n", tickerUSDC));
        } else {
            sb.append("[USDCUSDT Ticker] 暂无数据（等待WebSocket数据...）\n");
        }
        
        if (depthUSDC != null) {
            sb.append(String.format("[USDCUSDT Depth] %s\n", depthUSDC));
            if (depthUSDC.getBids().size() > 0 && depthUSDC.getAsks().size() > 0) {
                // 前3档买单：价格最高的3个买单档位
                // 前3档卖单：价格最低的3个卖单档位
                sb.append(String.format("  前3档买单: %s\n", formatTopLevels(depthUSDC.getBids(), 3)));
                sb.append(String.format("  前3档卖单: %s\n", formatTopLevels(depthUSDC.getAsks(), 3)));
            }
        } else {
            sb.append("[USDCUSDT Depth] 暂无数据（等待WebSocket数据...）\n");
        }
        
        sb.append("=====================================\n");
        
        logger.info(sb.toString());
    }

    /**
     * 格式化前N档价格数据
     * 
     * 用于日志输出，显示订单簿的前几档价格和数量
     * 格式：价格@数量, 价格@数量, ...
     * 
     * @param levels 价格档位列表
     * @param count 要显示的档位数
     * @return 格式化后的字符串
     */
    private String formatTopLevels(List<DepthData.PriceLevel> levels, int count) {
        StringBuilder sb = new StringBuilder();
        int size = Math.min(count, levels.size());
        for (int i = 0; i < size; i++) {
            DepthData.PriceLevel level = levels.get(i);
            if (i > 0) sb.append(", ");
            sb.append(String.format("%s@%s", level.getPrice(), level.getQuantity()));
        }
        return sb.toString();
    }

    /**
     * 关闭数据处理器
     * 
     * 停止定时任务，释放资源
     */
    public void shutdown() {
        logger.info("正在关闭市场数据处理器...");
        scheduler.shutdown();
        try {
            if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                scheduler.shutdownNow();
            }
        } catch (InterruptedException e) {
            scheduler.shutdownNow();
            Thread.currentThread().interrupt();
        }
        logger.info("市场数据处理器已关闭");
    }
}

