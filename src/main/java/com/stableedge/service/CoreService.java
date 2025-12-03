package com.stableedge.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 核心业务逻辑服务类
 * 
 * 这是整个系统的核心控制器，负责：
 * - 启动和管理数据抓取服务
 * - 监控系统运行状态
 * - 协调各个组件的工作
 * 
 * 注意：当前版本仅负责数据抓取，不包含交易逻辑
 */
public class CoreService {
    private static final Logger logger = LoggerFactory.getLogger(CoreService.class);
    
    /** 数据抓取服务 */
    private final DataFetcher dataFetcher;
    
    /** 是否正在运行 */
    private volatile boolean isRunning = false;

    /**
     * 构造函数
     * 初始化数据抓取服务
     */
    public CoreService() {
        this.dataFetcher = new DataFetcher();
    }

    /**
     * 启动核心服务
     * 
     * 启动数据抓取服务，开始接收市场数据
     * 注册关闭钩子，确保程序退出时正确关闭资源
     * 
     * @throws Exception 如果启动失败
     */
    public void start() throws Exception {
        if (isRunning) {
            logger.warn("核心服务已在运行中");
            return;
        }
        
        logger.info("========== StableEdge 核心服务启动 ==========");
        
        isRunning = true;
        
        // 启动数据抓取服务
        dataFetcher.start();
        
        // 注册关闭钩子，确保程序退出时正确关闭
        Runtime.getRuntime().addShutdownHook(new Thread(this::shutdown, "ShutdownHook"));
        
        // 保持主线程运行，持续监控连接状态
        keepAlive();
    }

    /**
     * 保持服务运行
     * 
     * 持续监控WebSocket连接状态
     * 如果检测到连接断开，会记录警告日志
     * 数据抓取服务会自动重连
     * 
     * 注意：此方法会阻塞当前线程，直到程序被中断
     */
    private void keepAlive() {
        logger.info("主监控线程已启动，开始监控系统状态...");
        long lastStatusLogTime = 0;
        int checkCount = 0;
        
        try {
            while (isRunning) {
                Thread.sleep(1000); // 每秒检查一次
                checkCount++;
                
                // 检查连接状态
                boolean allAlive = dataFetcher.areAllConnectionsAlive();
                if (!allAlive) {
                    logger.warn("检测到部分WebSocket连接已断开，数据抓取服务会自动重连...");
                }
                
                // 每60秒输出一次状态日志
                long currentTime = System.currentTimeMillis();
                if (currentTime - lastStatusLogTime > 60000) {
                    logger.debug("系统运行正常，已检查 {} 次，所有连接状态: {}", checkCount, allAlive);
                    lastStatusLogTime = currentTime;
                }
            }
            
            logger.info("主监控循环已退出，isRunning = {}", isRunning);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            logger.info("主监控线程被中断，准备关闭... (中断原因: {})", e.getMessage());
            // 记录中断时的调用栈
            logger.debug("中断调用栈:", e);
        } catch (Exception e) {
            logger.error("主监控线程发生未预期异常，程序将退出", e);
            throw new RuntimeException("主监控线程异常", e);
        }
    }

    /**
     * 关闭核心服务
     * 
     * 停止数据抓取服务，关闭所有连接
     * 释放所有资源
     */
    public void shutdown() {
        if (!isRunning) {
            logger.warn("核心服务未在运行，跳过关闭操作");
            return;
        }
        
        logger.info("\n========== 正在关闭核心服务 ==========");
        
        // 记录调用栈，帮助排查关闭原因
        StackTraceElement[] stackTrace = Thread.currentThread().getStackTrace();
        logger.debug("关闭调用栈:");
        for (int i = 0; i < Math.min(10, stackTrace.length); i++) {
            StackTraceElement element = stackTrace[i];
            logger.debug("  at {}.{}({})", 
                element.getClassName(), 
                element.getMethodName(), 
                element.getFileName() + ":" + element.getLineNumber());
        }
        
        isRunning = false;
        
        // 停止数据抓取服务
        dataFetcher.stop();
        
        logger.info("核心服务已关闭");
    }

    /**
     * 获取数据抓取服务实例
     * 
     * @return DataFetcher实例
     */
    public DataFetcher getDataFetcher() {
        return dataFetcher;
    }
}

