package com.stableedge;

import com.stableedge.service.CoreService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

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
            coreService.start();
        } catch (Exception e) {
            logger.error("Application startup failed", e);
            System.exit(1);
        }
    }

    /**
     * 主方法
     * 
     * 程序入口点
     * 
     * @param args 命令行参数（当前未使用）
     */
    public static void main(String[] args) {
        Main main = new Main();
        main.start();
    }
}

