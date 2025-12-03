package com.stableedge;

import com.stableedge.service.CoreService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Scanner;

/**
 * 主程序入口类
 * 
 * 负责启动整个应用程序，初始化核心服务
 * 程序启动后会持续抓取Binance交易所的实时市场数据
 * 
 * 数据抓取包括：
 * - FDUSDUSDT 和 USDCUSDT 两个交易对
 * - Ticker数据（实时价格快照）
 * - Depth数据（20档订单簿深度，100ms更新频率）
 */
public class Main {
    private static final Logger logger = LoggerFactory.getLogger(Main.class);
    
    /** 核心服务实例 */
    private final CoreService coreService;
    
    /** 程序启动时间 */
    private static long startTime;
    
    /** 退出原因 */
    private static String exitReason = "未知原因";

    /**
     * 构造函数
     * 初始化核心服务
     */
    public Main() {
        this.coreService = new CoreService();
    }

    /**
     * 启动应用程序
     * 
     * 启动核心服务，开始数据抓取
     * 如果启动失败，程序会退出
     */
    public void start() {
        try {
            printWelcomeMessage();
            
            logger.info("正在初始化核心服务...");
            
            // 启动核心服务（此方法会阻塞，直到程序被关闭）
            coreService.start();
            
        } catch (Exception e) {
            exitReason = "启动异常: " + e.getClass().getSimpleName() + " - " + e.getMessage();
            logger.error("程序启动失败，即将退出。退出原因: {}", exitReason, e);
            System.exit(1);
        } finally {
            long runTime = System.currentTimeMillis() - startTime;
            logger.info("========== 程序退出信息 ==========");
            logger.info("退出原因: {}", exitReason);
            logger.info("运行时长: {} 秒 ({} 分钟)", runTime / 1000, runTime / 60000);
            logger.info("=====================================");
        }
    }

    /**
     * 打印欢迎信息
     */
    private void printWelcomeMessage() {
        System.out.println("\n" +
            "╔════════════════════════════════════════════════════════════╗\n" +
            "║                                                            ║\n" +
            "║              StableEdge 市场数据采集系统                    ║\n" +
            "║                                                            ║\n" +
            "║  版本: 1.0.0                                               ║\n" +
            "║  目标: Binance 实时市场数据监控                            ║\n" +
            "║                                                            ║\n" +
            "║  监控交易对:                                               ║\n" +
            "║    • FDUSDUSDT (First Digital USD / USDT)                 ║\n" +
            "║    • USDCUSDT (USD Coin / USDT)                           ║\n" +
            "║                                                            ║\n" +
            "║  数据类型:                                                 ║\n" +
            "║    • Ticker 数据（实时价格快照）                          ║\n" +
            "║    • Depth 数据（20档订单簿，100ms更新）                  ║\n" +
            "║                                                            ║\n" +
            "║  提示: 按 Ctrl+C 或输入 'quit' 退出程序                   ║\n" +
            "║                                                            ║\n" +
            "╚════════════════════════════════════════════════════════════╝\n");
        
        logger.info("欢迎使用 StableEdge 市场数据采集系统");
        logger.info("程序正在启动，请稍候...");
    }

    /**
     * 主方法
     * 
     * 程序入口点
     * 
     * @param args 命令行参数（当前未使用）
     */
    public static void main(String[] args) {
        startTime = System.currentTimeMillis();
        logger.info("程序启动时间: {}", new java.util.Date(startTime));
        
        // 注册全局异常处理器
        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
            exitReason = String.format("未捕获异常 [线程: %s, 异常: %s]", 
                thread.getName(), throwable.getClass().getSimpleName());
            logger.error("未捕获的异常发生在线程: {}，程序将退出", thread.getName(), throwable);
            // 打印调用栈
            logger.error("异常调用栈:", throwable);
        });
        
        // 注册JVM关闭钩子，记录退出原因
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            // 获取调用栈，判断退出原因
            StackTraceElement[] stackTrace = Thread.currentThread().getStackTrace();
            boolean foundExit = false;
            for (StackTraceElement element : stackTrace) {
                String className = element.getClassName();
                String methodName = element.getMethodName();
                if (methodName.equals("exit") || methodName.equals("halt")) {
                    logger.info("检测到 System.exit() 调用，位置: {}.{}", className, methodName);
                    foundExit = true;
                    break;
                }
            }
            if (!foundExit && exitReason.equals("未知原因")) {
                exitReason = "JVM关闭钩子触发（可能是 Ctrl+C 或其他系统信号）";
                logger.info("退出原因: {}", exitReason);
            }
        }, "ExitReasonHook"));
        
        Main main = new Main();
        
        // 启动一个线程监听用户输入（用于优雅退出）
        Thread inputThread = new Thread(() -> {
            Scanner scanner = new Scanner(System.in);
            try {
                logger.debug("输入监听线程已启动，等待用户输入...");
                while (!Thread.currentThread().isInterrupted()) {
                    try {
                        if (scanner.hasNextLine()) {
                            String input = scanner.nextLine().trim();
                            logger.debug("收到用户输入: [{}]", input);
                            String lowerInput = input.toLowerCase();
                            if ("quit".equals(lowerInput) || "exit".equals(lowerInput) || "q".equals(lowerInput)) {
                                exitReason = String.format("用户输入退出命令: '%s'", input);
                                logger.info("========== 收到退出指令 ==========");
                                logger.info("退出原因: {}", exitReason);
                                logger.info("正在关闭程序...");
                                System.exit(0);
                            } else if (!input.isEmpty()) {
                                logger.info("未知命令: '{}'，输入 'quit' 或 'exit' 退出程序", input);
                            }
                        }
                    } catch (Exception e) {
                        logger.warn("输入监听异常: {}", e.getMessage());
                        // 忽略输入异常，继续监听
                        break;
                    }
                }
            } finally {
                scanner.close();
                logger.debug("输入监听线程已关闭");
            }
        }, "InputListener");
        inputThread.setDaemon(true);
        inputThread.start();
        
        // 启动主程序
        main.start();
    }
}

