# StableEdge - Binance WebSocket 交易对数据抓取

Java实现的Binance WebSocket客户端，用于实时抓取FDUSDUSDT和USDCUSDT交易对的价格和深度数据。

## 功能特性

- ✅ 实时抓取两个交易对（FDUSDUSDT、USDCUSDT）的Ticker和Depth数据
- ✅ 每秒打印一次数据快照日志
- ✅ 自动重连机制
- ✅ 日志管理：保留7天，总大小超过2GB自动删除旧日志
- ✅ 轻量级实现，不依赖Spring Boot

## 项目结构

```
stableEdge/
├── build.gradle                    # Gradle构建配置
├── settings.gradle                 # Gradle设置
├── src/
│   └── main/
│       ├── java/
│       │   └── com/stableedge/
│       │       ├── Main.java                    # 主入口
│       │       ├── websocket/
│       │       │   ├── BinanceWebSocketClient.java    # WebSocket客户端
│       │       │   └── MarketDataHandler.java         # 市场数据处理
│       │       └── model/
│       │           ├── TickerData.java          # 价格数据模型
│       │           └── DepthData.java           # 深度数据模型
│       └── resources/
│           └── logback.xml                      # 日志配置
└── README.md
```

## 构建和运行

### 前置要求

- JDK 17 或更高版本
- Gradle 7.0+ (或使用项目自带的Gradle Wrapper)

### 构建项目

```bash
# Windows
gradlew.bat build

# Linux/Mac
./gradlew build
```

### 运行程序

```bash
# Windows
gradlew.bat run

# Linux/Mac
./gradlew run
```

或者直接运行编译后的jar：

```bash
java -jar build/libs/stableEdge-1.0.0.jar
```

## 日志配置

- 日志文件位置: `logs/stableEdge-{date}.log`
- 保留策略: 保留7天
- 大小限制: 总日志大小超过2GB时自动删除最旧文件
- 单文件大小: 最大200MB，超过后自动滚动

## 数据输出

程序每秒输出一次数据快照，包含：

- **Ticker数据**: 最佳买卖价、最新价格、成交量、价差等
- **Depth数据**: 订单簿深度（20档）、前3档买卖单详情

示例输出：
```
========== 市场数据快照 ==========
[FDUSDUSDT Ticker] Ticker[FDUSDUSDT] Bid: 0.9998@1000.00 Ask: 1.0002@1000.00 Last: 1.0000 Spread: 0.0004 (0.0400%)
[FDUSDUSDT Depth] Depth[FDUSDUSDT] Bids: 20 levels, Asks: 20 levels, BestBid: 0.9998, BestAsk: 1.0002
  前3档买单: 0.9998@1000.00, 0.9997@2000.00, 0.9996@3000.00
  前3档卖单: 1.0002@1000.00, 1.0003@2000.00, 1.0004@3000.00

[USDCUSDT Ticker] Ticker[USDCUSDT] Bid: 0.9999@500.00 Ask: 1.0001@500.00 Last: 1.0000 Spread: 0.0002 (0.0200%)
[USDCUSDT Depth] Depth[USDCUSDT] Bids: 20 levels, Asks: 20 levels, BestBid: 0.9999, BestAsk: 1.0001
  前3档买单: 0.9999@500.00, 0.9998@1000.00, 0.9997@1500.00
  前3档卖单: 1.0001@500.00, 1.0002@1000.00, 1.0003@1500.00
=====================================
```

## 技术栈

- **Java 17**: 编程语言
- **Gradle**: 构建工具
- **Java-WebSocket**: WebSocket客户端库
- **Gson**: JSON解析库
- **Logback**: 日志框架

## 下一步扩展

- [ ] 交易对可交易性检查
- [ ] 延迟对齐逻辑
- [ ] 滑点估算
- [ ] 数据库持久化（PostgreSQL）
- [ ] 风控模块
- [ ] Web管理界面

## 许可证

MIT

