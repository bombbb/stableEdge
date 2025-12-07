# StableEdge 数据库说明文档

## 概述

StableEdge 套利系统使用 PostgreSQL 14 + TimescaleDB 作为数据库，存储市场行情、订单、成交、持仓等数据。

## 数据库信息

- **数据库名**: `stableedge_db`
- **用户名**: `stableedge_user`
- **密码**: `stableedge_db_2025` (可通过环境变量 `DB_PASSWORD` 修改，默认值在docker-compose.yml中)
- **端口**: `5432`
- **数据库类型**: PostgreSQL 14 + TimescaleDB

## 快速开始

### 启动数据库

**Windows:**
```bash
cd middleware/db
start-db.bat
```

**Linux/Mac:**
```bash
cd middleware/db
./start-db.sh
```

### 停止数据库

**Windows:**
```bash
stop-db.bat
```

**Linux/Mac:**
```bash
./stop-db.sh
```

### 重启数据库

**Windows:**
```bash
restart-db.bat
```

**Linux/Mac:**
```bash
./restart-db.sh
```

## pgAdmin 管理界面

### 访问信息

- **URL**: http://localhost:8080
- **邮箱**: admin@stableedge.com
- **密码**: admin2025 (可通过环境变量 `PGADMIN_PASSWORD` 修改，默认值在docker-compose.yml中)

### 连接配置

pgAdmin 已预配置两个服务器连接：

1. **StableEdge TimescaleDB** - 主数据库连接
   - Host: timescaledb
   - Port: 5432
   - Database: stableedge_db
   - Username: stableedge_user

2. **StableEdge PostgreSQL** - 系统数据库连接
   - Host: timescaledb
   - Port: 5432
   - Database: postgres
   - Username: stableedge_user

**重要提示：** 如果在 pgAdmin UI 中手动配置连接参数，请注意：
- **SSL 模式**必须使用**英文值**，不能使用中文
- 有效值：`disable`, `allow`, `prefer`, `require`, `verify-ca`, `verify-full`
- 推荐使用：`prefer`（如果设置为中文"偏好"会导致连接失败）
- 如果遇到 "invalid sslmode value" 错误，请检查连接参数中的 SSL 模式值是否为英文

## 数据库表结构

### 1. market_tick（市场行情快照表）

存储每秒的 Ticker 和 Depth 数据，使用 TimescaleDB 超表按时间分区。

**主要字段**:
- `timestamp`: 行情时间戳
- `symbol`: 交易对符号（FDUSDUSDT, USDCUSDT）
- `best_bid_price`, `best_ask_price`: 最佳买卖价
- `bids`, `asks`: 订单簿深度（JSONB格式）

### 2. trade_intent（交易意图表）

记录每次套利决策的理由和依据。

**主要字段**:
- `intent_id`: 交易意图唯一ID
- `symbol_buy`, `symbol_sell`: 买入/卖出交易对
- `spread`: 价差
- `estimated_slippage_buy/sell`: 预估滑点
- `decision`: 决策结果（ACCEPT, REJECT, PENDING）

### 3. orders（订单表）

存储所有订单信息。

**主要字段**:
- `client_order_id`: 客户端订单ID（幂等性保证）
- `symbol`, `side`, `type`: 订单基本信息
- `status`: 订单状态（PENDING, NEW, FILLED, CANCELLED等）
- `filled_quantity`, `filled_price_avg`: 成交信息

### 4. fills（成交详情表）

存储每笔成交的详细信息。

**主要字段**:
- `order_id`: 关联的订单ID
- `price`, `quantity`: 成交价格和数量
- `slippage`: 滑点（实际成交价 - 预期成交价）
- `is_maker`: 是否为Maker订单

### 5. position（持仓表）

存储当前持仓状态和裸持仓信息。

**主要字段**:
- `symbol`, `side`: 持仓交易对和方向
- `quantity`, `entry_price`: 持仓数量和建仓价
- `exposure_time_ms`: 已持仓时间（毫秒）
- `status`: 持仓状态（OPEN, CLOSING, CLOSED）

### 6. risk_log（风控日志表）

记录所有风控动作和决策。

**主要字段**:
- `action_type`: 风控动作类型（BLOCK_ORDER, FORCE_CLOSE等）
- `trigger_reason`: 触发原因
- `current_exposure`, `exposure_time_ms`: 当前持仓信息

### 7. metrics（每日统计表）

存储每日性能指标和统计数据。

**主要字段**:
- `date`: 统计日期
- `total_pnl`: 总盈亏
- `avg_slippage`: 平均滑点
- `success_rate`: 成功率

### 8. balance_change（余额变化表）

记录每次余额变化，用于对账和审计。

**主要字段**:
- `asset`: 资产类型
- `change_amount`: 变化金额
- `change_type`: 变化类型（TRADE, COMMISSION等）

## 连接字符串

### Java 应用连接

```properties
jdbc:postgresql://localhost:5432/stableedge_db
username=stableedge_user
password=stableedge_db_2025
```

### 环境变量

可以通过环境变量修改密码：

```bash
# Windows
set DB_PASSWORD=your_password
set PGADMIN_PASSWORD=your_pgadmin_password

# Linux/Mac
export DB_PASSWORD=your_password
export PGADMIN_PASSWORD=your_pgadmin_password
```

## 数据存储策略

### 内存优先策略

- **实时计算**: 所有实时计算使用内存中的数据
- **异步存储**: 行情数据异步批量写入数据库
- **缓存机制**: 如果内存没有数据，再从数据库查询

### 异步写入

- **批量写入**: 每5秒或队列满100条时批量写入
- **失败重试**: 写入失败自动重试
- **不影响性能**: 异步写入不影响实时决策性能

## 常见操作

### 查看服务状态

```bash
docker-compose ps
```

### 查看日志

```bash
docker-compose logs -f
```

### 进入数据库

```bash
docker exec -it stableedge_timescaledb psql -U stableedge_user -d stableedge_db
```

### 备份数据库

```bash
docker exec stableedge_timescaledb pg_dump -U stableedge_user stableedge_db > backup.sql
```

### 恢复数据库

```bash
docker exec -i stableedge_timescaledb psql -U stableedge_user stableedge_db < backup.sql
```

## 常见SQL查询

详见 [常见SQL.md](常见SQL.md) 文档。

## 注意事项

1. **数据保留**: TimescaleDB 会自动管理数据分区，建议定期清理旧数据
2. **性能优化**: 已创建必要的索引，查询性能已优化
3. **连接池**: 应用应使用连接池管理数据库连接
4. **事务**: 订单和成交数据使用事务保证一致性

## 故障排查

### 数据库无法启动

1. 检查 Docker 是否运行
2. 检查端口 5432 和 8080 是否被占用
3. 查看日志: `docker-compose logs timescaledb`

### 连接失败

1. 检查数据库是否启动: `docker-compose ps`
2. 检查用户名密码是否正确
3. 检查防火墙设置
4. **SSL 模式错误**: 如果看到 "invalid sslmode value" 错误：
   - 检查连接参数中的 SSL 模式是否为英文值（如 `prefer`）
   - 不要使用中文值（如"偏好"）
   - 可以删除 SSL 模式参数，使用默认值
   - 或者将值改为：`prefer`, `require`, `disable` 等英文值

### 性能问题

1. 检查数据量是否过大
2. 检查索引是否正常
3. 考虑增加数据库资源




