# StableEdge - 稳定币套利交易系统

StableEdge 是一个基于价格差套利（Mispricing Arbitrage）的交易系统，利用 FDUSDUSDT 和 USDCUSDT 两个稳定币交易对之间的短期价格偏离进行套利。

## 功能特性

### 数据抓取
- ✅ 实时抓取两个交易对（FDUSDUSDT、USDCUSDT）的Ticker和Depth数据
- ✅ 每秒打印一次数据快照日志
- ✅ 自动重连机制
- ✅ 日志管理：保留7天，总大小超过2GB自动删除旧日志

### 套利系统（规划中）
- 🔄 延迟对齐（combineLatest策略）
- 🔄 滑点估算
- 🔄 套利机会检测
- 🔄 风控管理
- 🔄 订单执行
- 🔄 持仓管理
- 🔄 数据持久化（PostgreSQL + TimescaleDB）

### 技术特点
- ✅ 轻量级实现，不依赖Spring Boot
- ✅ 内存优先的数据访问策略
- ✅ 异步批量写入数据库

## 项目结构

```
stableEdge/
├── build.gradle                    # Gradle构建配置
├── settings.gradle                 # Gradle设置
├── docs/
│   └── 套利流程设计.md              # 套利系统流程设计文档
├── middleware/
│   └── db/                        # 数据库配置
│       ├── docker-compose.yml     # Docker Compose配置
│       ├── init.sql               # 数据库初始化脚本
│       ├── schemas/               # 表结构定义
│       │   ├── market_tick.sql    # 市场行情表
│       │   ├── trade_intent.sql   # 交易意图表
│       │   ├── orders.sql         # 订单表
│       │   ├── fills.sql          # 成交详情表
│       │   ├── position.sql      # 持仓表
│       │   ├── risk_log.sql       # 风控日志表
│       │   ├── metrics.sql        # 每日统计表
│       │   └── balance_change.sql # 余额变化表
│       ├── start-db.bat/sh        # 数据库启动脚本
│       ├── stop-db.bat/sh         # 数据库停止脚本
│       ├── restart-db.bat/sh      # 数据库重启脚本
│       ├── README.md              # 数据库说明文档
│       └── 常见SQL.md             # 常用SQL查询
├── src/
│   └── main/
│       ├── java/
│       │   └── com/stableedge/
│       │       ├── Main.java                    # 主入口
│       │       ├── service/
│       │       │   ├── CoreService.java         # 核心业务逻辑
│       │       │   └── DataFetcher.java         # 数据抓取服务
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

## 数据库

### 快速启动

StableEdge 使用 PostgreSQL 14 + TimescaleDB 作为数据库。

**启动数据库：**
```bash
# Windows
cd middleware/db
start-db.bat

# Linux/Mac
cd middleware/db
./start-db.sh
```

**访问pgAdmin：**
- URL: http://localhost:8080
- 邮箱: admin@stableedge.com
- 密码: admin123

详细说明请参考 [middleware/db/README.md](middleware/db/README.md)

### 数据库表结构

- **market_tick**: 市场行情快照表（TimescaleDB超表）
- **trade_intent**: 交易意图表（记录套利决策理由）
- **orders**: 订单表
- **fills**: 成交详情表
- **position**: 持仓表
- **risk_log**: 风控日志表
- **metrics**: 每日统计表
- **balance_change**: 余额变化表

## 套利流程

StableEdge 套利系统包含7个主要阶段：

1. **系统初始化** - 可交易性检查、组件初始化
2. **数据收集与对齐** - WebSocket数据接收、延迟对齐
3. **套利机会检测** - 价格差计算、滑点估算
4. **风控检查** - 持仓限制、时间限制检查
5. **下单执行** - 幂等下单、订单监控
6. **持仓管理** - 裸持仓策略、补腿/平仓决策
7. **对账与审计** - 成交回报处理、余额对账、数据持久化

详细流程设计请参考 [docs/套利流程设计.md](docs/套利流程设计.md)

## 技术栈

### 核心框架
- **Java 17**: 编程语言
- **Gradle**: 构建工具

### 数据抓取
- **Java-WebSocket**: WebSocket客户端库
- **Gson**: JSON解析库

### 数据库
- **PostgreSQL 14**: 关系数据库
- **TimescaleDB**: 时序数据库扩展

### 日志
- **Logback**: 日志框架

## 开发计划

### 已完成
- ✅ 数据抓取（Ticker + Depth）
- ✅ 数据库表结构设计
- ✅ 数据库配置和脚本
- ✅ 套利流程设计文档

### 进行中
- 🔄 异步数据存储（内存优先策略）
- 🔄 延迟对齐逻辑
- 🔄 滑点估算

### 计划中
- [ ] 套利机会检测
- [ ] 风控模块
- [ ] 订单执行
- [ ] 持仓管理
- [ ] Web管理界面

## 许可证

MIT




