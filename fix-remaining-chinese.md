# Remaining Chinese Strings to Fix

## Files with Chinese strings:

### ArbitrageDetector.java
- Line 65: "套利检测器已在运行中" → "Arbitrage detector already running"
- Line 69: "========== 启动套利检测器 ==========" → "========== Starting Arbitrage Detector =========="
- Line 72: "检测频率: {} ms" → "Detection interval: {} ms"
- Line 83: "套利检测器已启动" → "Arbitrage detector started"
- Line 103: "数据不完整，跳过本次检测" → "Incomplete data, skipping detection"
- Line 135: "价差不足: {:.6f}% < {:.6f}%" → "Spread insufficient: {:.6f}% < {:.6f}%"
- Line 157: "✗ 滑点计算失败，跳过本次检测" → "✗ Slippage calculation failed, skipping detection"
- Line 226: "套利检测异常" → "Arbitrage detection error"
- Line 243: "数据对齐检查失败: 时间差 {}ms > 最大容忍 {}ms" → "Data alignment check failed: time skew {}ms > max tolerance {}ms"
- Line 282: "计算滑点失败" → "Failed to calculate slippage"
- Line 313: "正在停止套利检测器..." → "Stopping arbitrage detector..."
- Line 327: "套利检测器已停止" → "Arbitrage detector stopped"

### CoreService.java
- Line 94: "使用统一订单执行器，模式: {}" → "Using unified order executor, mode: {}"
- Line 134: "主监控线程已启动，开始监控系统状态..." → "Main monitor thread started, monitoring system status..."
- Line 146: "检测到部分WebSocket连接已断开，数据抓取服务会自动重连..." → "Detected disconnected WebSocket connections, data fetcher will auto-reconnect..."
- Line 152: "系统运行正常，已检查 {} 次，所有连接状态: {}" → "System running normally, checked {} times, all connections status: {}"
- Line 157: "主监控循环已退出，isRunning = {}" → "Main monitor loop exited, isRunning = {}"
- Line 160: "主监控线程被中断，准备关闭... (中断原因: {})" → "Main monitor thread interrupted, preparing to shutdown... (reason: {})"
- Line 162: "中断调用栈:" → "Interrupt call stack:"
- Line 164: "主监控线程发生未预期异常，程序将退出" → "Unexpected exception in main monitor thread, program will exit"
- Line 165: "主监控线程异常" → "Main monitor thread exception"
- Line 177: "核心服务未在运行，跳过关闭操作" → "Core service not running, skipping shutdown"
- Line 181: "\n========== 正在关闭核心服务 ==========" → "\n========== Shutting Down Core Service =========="
- Line 185: "关闭调用栈:" → "Shutdown call stack:"
- Line 206: "\n========== 最终账户余额 ==========" → "\n========== Final Account Balance =========="
- Line 210: "核心服务已关闭" → "Core service closed"

### BinanceWebSocketClient.java & MarketDataHandler.java
- Similar pattern of Chinese strings need to be replaced with English equivalents

## Note:
These changes will improve English language consistency but Chinese comments can remain.


