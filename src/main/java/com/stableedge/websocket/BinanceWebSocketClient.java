package com.stableedge.websocket;

import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;

/**
 * Binance WebSocket客户端
 * 
 * 负责与Binance WebSocket服务器建立连接，接收实时市场数据
 * 具备自动重连机制，确保连接稳定性
 * 
 * 功能：
 * - 建立和维护WebSocket连接
 * - 接收服务器推送的市场数据
 * - 自动重连（最多10次）
 * - 将接收到的数据传递给MarketDataHandler处理
 */
public class BinanceWebSocketClient extends WebSocketClient {
    private static final Logger logger = LoggerFactory.getLogger(BinanceWebSocketClient.class);
    
    /** 市场数据处理器 */
    private final MarketDataHandler dataHandler;
    
    /** 流名称，用于标识连接的数据流类型 */
    private final String streamName;
    
    /** 是否应该自动重连 */
    private volatile boolean shouldReconnect = true;
    
    /** 当前重连尝试次数 */
    private volatile int reconnectAttempts = 0;
    
    /** 最大重连尝试次数 */
    private static final int MAX_RECONNECT_ATTEMPTS = 10;
    
    /** 重连延迟时间（毫秒） */
    private static final long RECONNECT_DELAY_MS = 5000;

    /**
     * 构造函数
     * 
     * @param serverUri WebSocket服务器URI
     * @param streamName 流名称，如 "fdusdusdt@ticker"
     * @param dataHandler 数据处理器，用于处理接收到的消息
     */
    public BinanceWebSocketClient(URI serverUri, String streamName, MarketDataHandler dataHandler) {
        super(serverUri);
        this.streamName = streamName;
        this.dataHandler = dataHandler;
    }

    /**
     * WebSocket连接成功回调
     * 
     * 当连接建立成功时调用，重置重连计数器
     * 
     * @param handshake 服务器握手信息
     */
    @Override
    public void onOpen(ServerHandshake handshake) {
        logger.info("WebSocket connection established: {}", streamName);
        reconnectAttempts = 0;
    }

    /**
     * 接收到消息回调
     * 
     * 当服务器推送数据时调用，将消息传递给数据处理器
     * 
     * @param message JSON格式的消息字符串
     */
    @Override
    public void onMessage(String message) {
        try {
            dataHandler.handleMessage(streamName, message);
        } catch (Exception e) {
            logger.error("Error processing message: {}", streamName, e);
        }
    }

    /**
     * WebSocket连接关闭回调
     * 
     * 当连接关闭时调用，如果允许重连且未达到最大重连次数，则自动重连
     * 
     * @param code 关闭代码
     * @param reason 关闭原因
     * @param remote 是否由远程端关闭
     */
    @Override
    public void onClose(int code, String reason, boolean remote) {
        logger.warn("WebSocket connection closed: {} (code: {}, reason: {}, remote: {})", 
                streamName, code, reason, remote);
        
        if (shouldReconnect && reconnectAttempts < MAX_RECONNECT_ATTEMPTS) {
            reconnectAttempts++;
            logger.info("Attempting reconnect ({}/{}): {}", reconnectAttempts, MAX_RECONNECT_ATTEMPTS, streamName);
            
            try {
                Thread.sleep(RECONNECT_DELAY_MS);
                reconnect();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                logger.error("Reconnect wait interrupted", e);
            } catch (Exception e) {
                logger.error("Reconnect failed", e);
            }
        } else if (reconnectAttempts >= MAX_RECONNECT_ATTEMPTS) {
            logger.error("Max reconnect attempts reached, stopping reconnect: {}", streamName);
        }
    }

    /**
     * WebSocket错误回调
     * 
     * 当连接发生错误时调用
     * 
     * @param ex 异常信息
     */
    @Override
    public void onError(Exception ex) {
        logger.error("WebSocket error: {}", streamName, ex);
    }

    /**
     * 停止自动重连
     * 
     * 在程序关闭时调用，防止继续尝试重连
     */
    public void stopReconnect() {
        this.shouldReconnect = false;
    }

    /**
     * 获取流名称
     * 
     * @return 流名称
     */
    public String getStreamName() {
        return streamName;
    }
}

