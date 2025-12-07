#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Script to replace Chinese strings with English equivalents in Java source files
"""

import os
import re

# Mapping of Chinese strings to English translations
translations = {
    # ArbitrageDetector.java
    "套利检测器已在运行中": "Arbitrage detector already running",
    "========== 启动套利检测器 ==========": "========== Starting Arbitrage Detector ==========",
    "检测频率: {} ms": "Detection interval: {} ms",
    "套利检测器已启动": "Arbitrage detector started",
    "数据不完整，跳过本次检测": "Incomplete data, skipping detection",
    "价差不足": "Spread insufficient",
    "✗ 滑点计算失败，跳过本次检测": "✗ Slippage calculation failed, skipping detection",
    "套利检测异常": "Arbitrage detection error",
    "数据对齐检查失败: 时间差 {}ms > 最大容忍 {}ms": "Data alignment check failed: time skew {}ms > max tolerance {}ms",
    "计算滑点失败": "Failed to calculate slippage",
    "正在停止套利检测器...": "Stopping arbitrage detector...",
    "套利检测器已停止": "Arbitrage detector stopped",
    
    # CoreService.java
    "使用统一订单执行器，模式: {}": "Using unified order executor, mode: {}",
    "主监控线程已启动，开始监控系统状态...": "Main monitor thread started, monitoring system status...",
    "检测到部分WebSocket连接已断开，数据抓取服务会自动重连...": "Detected disconnected WebSocket connections, data fetcher will auto-reconnect...",
    "系统运行正常，已检查 {} 次，所有连接状态: {}": "System running normally, checked {} times, all connections status: {}",
    "主监控循环已退出，isRunning = {}": "Main monitor loop exited, isRunning = {}",
    "主监控线程被中断，准备关闭... (中断原因: {})": "Main monitor thread interrupted, preparing to shutdown... (reason: {})",
    "中断调用栈:": "Interrupt call stack:",
    "主监控线程发生未预期异常，程序将退出": "Unexpected exception in main monitor thread, program will exit",
    "主监控线程异常": "Main monitor thread exception",
    "核心服务未在运行，跳过关闭操作": "Core service not running, skipping shutdown",
    "========== 正在关闭核心服务 ==========": "========== Shutting Down Core Service ==========",
    "关闭调用栈:": "Shutdown call stack:",
    "========== 最终账户余额 ==========": "========== Final Account Balance ==========",
    "核心服务已关闭": "Core service closed",
    
    # BinanceWebSocketClient.java
    "WebSocket连接已建立: {}": "WebSocket connection established: {}",
    "处理消息时发生错误: {}": "Error processing message: {}",
    "WebSocket连接已关闭: {} (code: {}, reason: {}, remote: {})": "WebSocket connection closed: {} (code: {}, reason: {}, remote: {})",
    "尝试重连 ({}/{}): {}": "Attempting reconnect ({}/{}): {}",
    "重连等待被中断": "Reconnect wait interrupted",
    "重连失败": "Reconnect failed",
    "达到最大重连次数，停止重连: {}": "Max reconnect attempts reached, stopping reconnect: {}",
    "WebSocket错误: {}": "WebSocket error: {}",
    
    # MarketDataHandler.java
    "市场数据处理器已启动，日志输出频率：每秒一次": "Market data handler started, log output frequency: once per second",
    "未知的流类型: {}": "Unknown stream type: {}",
    "解析消息失败: {}": "Failed to parse message: {}",
    "处理ticker消息失败: {}": "Failed to process ticker message: {}",
    "处理depth消息失败: {}": "Failed to process depth message: {}",
    "正在关闭市场数据处理器...": "Shutting down market data handler...",
    "市场数据处理器已关闭": "Market data handler closed",
}

def replace_chinese_strings(file_path):
    """Replace Chinese strings in a file with English translations"""
    try:
        with open(file_path, 'r', encoding='utf-8') as f:
            content = f.read()
        
        original_content = content
        modified = False
        
        # Replace each Chinese string with its English equivalent
        for chinese, english in translations.items():
            if chinese in content:
                content = content.replace(f'"{chinese}"', f'"{english}"')
                modified = True
                print(f"  Replaced: {chinese[:50]}...")
        
        if modified:
            with open(file_path, 'w', encoding='utf-8') as f:
                f.write(content)
            print(f"✓ Updated: {file_path}")
            return True
        else:
            return False
            
    except Exception as e:
        print(f"✗ Error processing {file_path}: {e}")
        return False

def main():
    """Main function to process all Java files"""
    src_dir = "src/main/java/com/stableedge"
    
    print("=" * 60)
    print("Fixing Chinese strings in Java source files")
    print("=" * 60)
    print()
    
    files_processed = 0
    files_updated = 0
    
    # Walk through all Java files
    for root, dirs, files in os.walk(src_dir):
        for file in files:
            if file.endswith('.java'):
                file_path = os.path.join(root, file)
                files_processed += 1
                print(f"\nProcessing: {file_path}")
                if replace_chinese_strings(file_path):
                    files_updated += 1
    
    print()
    print("=" * 60)
    print(f"Summary: Processed {files_processed} files, updated {files_updated} files")
    print("=" * 60)

if __name__ == "__main__":
    main()


