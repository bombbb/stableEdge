package com.stableedge.service;

import com.stableedge.config.ConfigManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 核心业务逻辑服务类
 * 
 * 这是整个系统的核心控制器，负责：
 * - 初始化配置管理器（从数据库加载配置）
 * - 初始化余额管理器
 * - 启动和管理数据抓取服务
 * - 启动套利检测器
 * - 监控系统运行状态
 * - 协调各个组件的工作
 */
public class CoreService {
    private static final Logger logger = LoggerFactory.getLogger(CoreService.class);
    
    /** 配置管理器 */
    private final ConfigManager configManager;
    
    /** 数据抓取服务 */
    private final DataFetcher dataFetcher;
    
    /** 余额管理器 */
    private BalanceManager balanceManager;
    
    /** 策略日志记录器 */
    private StrategyLogger strategyLogger;
    
    /** 订单执行器 */
    private OrderExecutor orderExecutor;
    
    /** 套利检测器 */
    private ArbitrageDetector arbitrageDetector;
    
    /** 是否正在运行 */
    private volatile boolean isRunning = false;

    /**
     * 构造函数
     * 初始化配置管理器和数据抓取服务
     */
    public CoreService() {
        this.configManager = ConfigManager.getInstance();
        this.dataFetcher = new DataFetcher();
    }

    /**
     * 启动核心服务
     * 
     * 1. 初始化配置管理器（从数据库加载配置到内存）
     * 2. 启动数据抓取服务，开始接收市场数据
     * 3. 注册关闭钩子，确保程序退出时正确关闭资源
     * 
     * @throws Exception 如果启动失败
     */
    public void start() throws Exception {
        if (isRunning) {
            logger.warn("Core service is already running");
            return;
        }
        
        logger.info("========== StableEdge Core Service Starting ==========");
        
        isRunning = true;
        
        // 1. 初始化配置管理器（从数据库加载配置）
        try {
            configManager.initialize();
        } catch (Exception e) {
            logger.error("Config manager initialization failed, application will exit", e);
            throw new Exception("System startup failed: Config manager initialization failed", e);
        }
        
        // 2. 初始化余额管理器
        try {
            balanceManager = new BalanceManager();
            balanceManager.initialize();
            balanceManager.printBalances(); // 打印当前余额
        } catch (Exception e) {
            logger.error("Balance manager initialization failed, application will exit", e);
            throw new Exception("System startup failed: Balance manager initialization failed", e);
        }
        
        // 3. 初始化策略日志记录器
        strategyLogger = new StrategyLogger();
        
        // 4. 初始化订单执行器（统一使用 DefaultOrderExecutor，根据 user_mode 自动判断模拟/真实）
        orderExecutor = new DefaultOrderExecutor(configManager, balanceManager);
        String userMode = configManager.getString("user_mode", "SIMULATION");
        logger.info("Using unified order executor, mode: {}", userMode);
        
        // 5. 初始化套利检测器
        arbitrageDetector = new ArbitrageDetector(
            configManager,
            dataFetcher.getDataHandler(),
            strategyLogger,
            orderExecutor
        );
        
        // 6. 启动数据抓取服务
        dataFetcher.start();
        
        // 等待数据就绪（给WebSocket一些时间建立连接）
        try {
            Thread.sleep(2000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        // 7. 启动套利检测器
        arbitrageDetector.start();
        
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
        logger.info("Main monitor thread started, monitoring system status...");
        long lastStatusLogTime = 0;
        int checkCount = 0;
        
        try {
            while (isRunning) {
                Thread.sleep(1000); // 每秒检查一次
                checkCount++;
                
                // 检查连接状态
                boolean allAlive = dataFetcher.areAllConnectionsAlive();
                if (!allAlive) {
                    logger.warn("Detected disconnected WebSocket connections, data fetcher will auto-reconnect...");
                }
                
                // 每60秒输出一次状态日志
                long currentTime = System.currentTimeMillis();
                if (currentTime - lastStatusLogTime > 60000) {
                    logger.debug("System running normally, checked {} times, all connections status: {}", checkCount, allAlive);
                    lastStatusLogTime = currentTime;
                }
            }
            
            logger.info("Main monitor loop exited, isRunning = {}", isRunning);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            logger.info("Main monitor thread interrupted, preparing to shutdown... (reason: {})", e.getMessage());
            // 记录中断时的调用栈
            logger.debug("Interrupt call stack:", e);
        } catch (Exception e) {
            logger.error("Unexpected exception in main monitor thread, program will exit", e);
            throw new RuntimeException("Main monitor thread exception", e);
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
            logger.warn("Core service not running, skipping shutdown");
            return;
        }
        
        logger.info("\n========== Shutting Down Core Service ==========");
        
        // 记录调用栈，帮助排查关闭原因
        StackTraceElement[] stackTrace = Thread.currentThread().getStackTrace();
        logger.debug("Shutdown call stack:");
        for (int i = 0; i < Math.min(10, stackTrace.length); i++) {
            StackTraceElement element = stackTrace[i];
            logger.debug("  at {}.{}({})", 
                element.getClassName(), 
                element.getMethodName(), 
                element.getFileName() + ":" + element.getLineNumber());
        }
        
        isRunning = false;
        
        // 停止套利检测器
        if (arbitrageDetector != null) {
            arbitrageDetector.stop();
        }
        
        // 停止数据抓取服务
        dataFetcher.stop();
        
        // 打印最终余额
        if (balanceManager != null) {
            logger.info("\n========== Final Account Balance ==========");
            balanceManager.printBalances();
        }
        
        logger.info("Core service closed");
    }

    /**
     * 获取数据抓取服务实例
     * 
     * @return DataFetcher实例
     */
    public DataFetcher getDataFetcher() {
        return dataFetcher;
    }
    
    /**
     * 获取配置管理器实例
     * 
     * @return ConfigManager实例
     */
    public ConfigManager getConfigManager() {
        return configManager;
    }
}









