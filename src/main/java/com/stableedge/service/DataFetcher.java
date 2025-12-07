package com.stableedge.service;

import com.stableedge.websocket.BinanceWebSocketClient;
import com.stableedge.websocket.MarketDataHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

/**
 * 数据抓取服务类
 * 
 * 负责管理WebSocket连接，抓取Binance交易所的实时市场数据
 * 包括Ticker（价格快照）和Depth（订单簿深度）数据
 * 
 * 功能：
 * - 建立和维护WebSocket连接
 * - 自动重连机制
 * - 连接状态监控
 */
public class DataFetcher {
    private static final Logger logger = LoggerFactory.getLogger(DataFetcher.class);
    
    /** 目标交易对列表 */
    private static final String[] SYMBOLS = {"fdusdusdt", "usdcusdt"};
    
    /** 市场数据处理器 */
    private final MarketDataHandler dataHandler;
    
    /** WebSocket客户端列表 */
    private final List<BinanceWebSocketClient> clients;
    
    /** 是否正在运行 */
    private volatile boolean isRunning = false;

    /**
     * 构造函数
     * 初始化数据处理器和客户端列表
     */
    public DataFetcher() {
        this.dataHandler = new MarketDataHandler();
        this.clients = new ArrayList<>();
    }

    /**
     * 启动数据抓取
     * 
     * 为每个交易对创建Ticker和Depth两个WebSocket连接
     * 建立连接后持续接收市场数据
     * 
     * @throws Exception 如果启动失败
     */
    public void start() throws Exception {
        if (isRunning) {
            logger.warn("Data fetcher service is already running");
            return;
        }
        
        logger.info("========== Starting Data Fetcher Service ==========");
        logger.info("Target Symbols: FDUSDUSDT, USDCUSDT");
        logger.info("Data Streams: Ticker + Depth (20 levels, 100ms update)");
        logger.info("=====================================\n");
        
        isRunning = true;
        
        // 为每个交易对创建ticker和depth连接
        for (String symbol : SYMBOLS) {
            createTickerConnection(symbol);
            createDepthConnection(symbol);
        }
        
        // 连接所有WebSocket
        connectAllClients();
        
        logger.info("\nAll WebSocket connections started, receiving data continuously...\n");
    }

    /**
     * 为指定交易对创建Ticker连接
     * 
     * @param symbol 交易对符号（小写），如 "fdusdusdt"
     */
    private void createTickerConnection(String symbol) {
        String tickerStream = String.format("%s@ticker", symbol);
        URI tickerUri = buildStreamUri(tickerStream);
        BinanceWebSocketClient tickerClient = new BinanceWebSocketClient(
                tickerUri, tickerStream, dataHandler);
        clients.add(tickerClient);
        logger.debug("Created Ticker connection: {}", tickerStream);
    }

    /**
     * 为指定交易对创建Depth连接
     * 
     * @param symbol 交易对符号（小写），如 "fdusdusdt"
     */
    private void createDepthConnection(String symbol) {
        // Depth流：20档深度，100ms更新频率
        String depthStream = String.format("%s@depth20@100ms", symbol);
        URI depthUri = buildStreamUri(depthStream);
        BinanceWebSocketClient depthClient = new BinanceWebSocketClient(
                depthUri, depthStream, dataHandler);
        clients.add(depthClient);
        logger.debug("Created Depth connection: {}", depthStream);
    }

    /**
     * 连接所有WebSocket客户端
     * 
     * 逐个建立连接，避免同时连接过多导致限流
     * 
     * @throws InterruptedException 如果连接过程被中断
     */
    private void connectAllClients() throws InterruptedException {
        for (BinanceWebSocketClient client : clients) {
            logger.info("Connecting: {}", client.getStreamName());
            client.connect();
            Thread.sleep(100); // 避免同时连接过多，导致限流
        }
    }

    /**
     * 构建WebSocket URI
     * 
     * Binance WebSocket URL格式: wss://stream.binance.com:9443/ws/{stream}
     * 
     * @param stream Stream name, e.g. "fdusdusdt@ticker" or "fdusdusdt@depth20@100ms"
     * @return WebSocket URI对象
     * @throws RuntimeException 如果URI构建失败
     */
    private URI buildStreamUri(String stream) {
        try {
            String wsUrl = String.format("wss://stream.binance.com:9443/ws/%s", stream);
            return new URI(wsUrl);
        } catch (Exception e) {
            throw new RuntimeException("Failed to build WebSocket URI: " + stream, e);
        }
    }

    /**
     * 检查所有连接状态
     * 
     * @return true 如果所有连接都正常，false 如果有连接断开
     */
    public boolean areAllConnectionsAlive() {
        for (BinanceWebSocketClient client : clients) {
            if (!client.isOpen()) {
                return false;
            }
        }
        return true;
    }

    /**
     * 获取市场数据处理器
     * 
     * @return MarketDataHandler实例
     */
    public MarketDataHandler getDataHandler() {
        return dataHandler;
    }

    /**
     * 停止数据抓取服务
     * 
     * 关闭所有WebSocket连接，停止重连机制，关闭数据处理
     */
    public void stop() {
        if (!isRunning) {
            return;
        }
        
        logger.info("\n========== Stopping Data Fetcher Service ==========");
        
        isRunning = false;
        
        // 停止所有客户端的重连机制
        for (BinanceWebSocketClient client : clients) {
            client.stopReconnect();
            if (client.isOpen()) {
                client.close();
            }
        }
        
        // 关闭数据处理
        dataHandler.shutdown();
        
        logger.info("Data fetcher service stopped");
    }
}









