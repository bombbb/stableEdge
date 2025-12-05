# StableEdge 常见SQL查询

本文档包含常用的SQL查询语句，方便在pgAdmin中执行。

## 1. 市场行情查询

### 最近20条行情数据

```sql
-- 查询最近20条行情数据（所有交易对）
SELECT 
    timestamp,
    symbol,
    best_bid_price,
    best_ask_price,
    last_price,
    spread,
    spread_percentage,
    receive_time
FROM market_tick
ORDER BY timestamp DESC
LIMIT 20;
```

### 指定交易对的最近行情

```sql
-- 查询FDUSDUSDT的最近20条行情
SELECT 
    timestamp,
    best_bid_price,
    best_ask_price,
    last_price,
    spread,
    spread_percentage,
    receive_time
FROM market_tick
WHERE symbol = 'FDUSDUSDT'
ORDER BY timestamp DESC
LIMIT 20;
```

### 两个交易对的价差趋势

```sql
-- 查询两个交易对的价格差（最近100条）
WITH fdusd AS (
    SELECT timestamp, best_ask_price as fdusd_price
    FROM market_tick
    WHERE symbol = 'FDUSDUSDT'
    ORDER BY timestamp DESC
    LIMIT 100
),
usdc AS (
    SELECT timestamp, best_ask_price as usdc_price
    FROM market_tick
    WHERE symbol = 'USDCUSDT'
    ORDER BY timestamp DESC
    LIMIT 100
)
SELECT 
    fdusd.timestamp,
    fdusd.fdusd_price,
    usdc.usdc_price,
    ABS(fdusd.fdusd_price - usdc.usdc_price) as price_diff,
    ABS(fdusd.fdusd_price - usdc.usdc_price) / fdusd.fdusd_price * 100 as price_diff_percentage
FROM fdusd
JOIN usdc ON fdusd.timestamp = usdc.timestamp
ORDER BY fdusd.timestamp DESC;
```

## 2. 持仓和订单查询

### 当前持仓

```sql
-- 查询当前所有持仓
SELECT 
    position_id,
    symbol,
    side,
    quantity,
    entry_price,
    current_price,
    unrealized_pnl,
    entry_time,
    exposure_time_ms / 1000.0 as exposure_time_seconds,
    status,
    is_simulation
FROM position
WHERE status = 'OPEN'
ORDER BY entry_time DESC;
```

### 持仓详情（包含订单信息）

```sql
-- 查询持仓详情，包含建仓订单信息
SELECT 
    p.position_id,
    p.symbol,
    p.quantity,
    p.entry_price,
    p.current_price,
    p.unrealized_pnl,
    p.entry_time,
    o.client_order_id,
    o.status as order_status,
    o.filled_quantity,
    o.filled_price_avg
FROM position p
LEFT JOIN orders o ON p.entry_order_id = o.order_id
WHERE p.status = 'OPEN'
ORDER BY p.entry_time DESC;
```

### 最近的订单

```sql
-- 查询最近20笔订单
SELECT 
    order_id,
    client_order_id,
    symbol,
    side,
    type,
    quantity,
    price,
    status,
    filled_quantity,
    filled_price_avg,
    filled_price_weighted,
    is_simulation,
    cancel_reason,
    order_time
FROM orders
ORDER BY order_time DESC
LIMIT 20;
```

### 订单成交详情

```sql
-- 查询指定订单的成交详情
SELECT 
    f.fill_id,
    f.order_id,
    f.client_order_id,
    f.price,
    f.quantity,
    f.quote_qty,
    f.commission,
    f.commission_asset,
    f.slippage,
    f.slippage_percentage,
    f.trade_id,
    f.trade_time
FROM fills f
WHERE f.order_id = :order_id  -- 替换为实际订单ID
ORDER BY f.trade_time;
```

## 3. 盈利统计

### 今日盈亏统计

```sql
-- 查询今日盈亏统计
SELECT 
    DATE(close_time) as date,
    COUNT(*) as total_trades,
    SUM(realized_pnl) as total_pnl,
    AVG(realized_pnl) as avg_pnl,
    SUM(CASE WHEN realized_pnl > 0 THEN 1 ELSE 0 END) as profitable_trades,
    SUM(CASE WHEN realized_pnl <= 0 THEN 1 ELSE 0 END) as loss_trades
FROM position
WHERE status = 'CLOSED'
  AND DATE(close_time) = CURRENT_DATE
GROUP BY DATE(close_time);
```

### 最近7天盈亏统计

```sql
-- 查询最近7天的盈亏统计
SELECT 
    DATE(close_time) as date,
    COUNT(*) as total_trades,
    SUM(realized_pnl) as total_pnl,
    AVG(realized_pnl) as avg_pnl,
    MAX(realized_pnl) as max_profit,
    MIN(realized_pnl) as max_loss
FROM position
WHERE status = 'CLOSED'
  AND close_time >= CURRENT_DATE - INTERVAL '7 days'
GROUP BY DATE(close_time)
ORDER BY date DESC;
```

### 成功率统计

```sql
-- 查询成功率统计（最近30天）
SELECT 
    COUNT(*) as total_trades,
    SUM(CASE WHEN realized_pnl > 0 THEN 1 ELSE 0 END) as profitable_trades,
    SUM(CASE WHEN realized_pnl <= 0 THEN 1 ELSE 0 END) as loss_trades,
    ROUND(SUM(CASE WHEN realized_pnl > 0 THEN 1 ELSE 0 END)::NUMERIC / COUNT(*) * 100, 2) as success_rate_percentage
FROM position
WHERE status = 'CLOSED'
  AND close_time >= CURRENT_DATE - INTERVAL '30 days';
```

### 滑点统计

```sql
-- 查询滑点统计（最近100笔成交）
SELECT 
    AVG(ABS(slippage)) as avg_abs_slippage,
    MAX(ABS(slippage)) as max_slippage,
    MIN(ABS(slippage)) as min_slippage,
    AVG(ABS(slippage_percentage)) as avg_slippage_percentage,
    COUNT(*) as fill_count
FROM fills
WHERE trade_time >= NOW() - INTERVAL '24 hours'
ORDER BY trade_time DESC
LIMIT 100;
```

## 4. 套利机会查询

### 最近的套利机会

```sql
-- 查询最近的套利机会（最近50条）
SELECT 
    intent_id,
    timestamp,
    symbol_buy,
    symbol_sell,
    buy_price,
    sell_price,
    spread,
    spread_percentage,
    estimated_profit,
    decision,
    rejection_reason,
    created_at
FROM trade_intent
ORDER BY timestamp DESC
LIMIT 50;
```

### 被接受的套利机会

```sql
-- 查询被接受的套利机会及其执行结果
SELECT 
    ti.intent_id,
    ti.timestamp,
    ti.symbol_buy,
    ti.symbol_sell,
    ti.spread_percentage,
    ti.estimated_profit,
    COUNT(o.order_id) as order_count,
    SUM(CASE WHEN o.status = 'FILLED' THEN 1 ELSE 0 END) as filled_orders,
    SUM(p.realized_pnl) as actual_profit
FROM trade_intent ti
LEFT JOIN orders o ON ti.intent_id = o.intent_id
LEFT JOIN position p ON o.order_id = p.entry_order_id
WHERE ti.decision = 'ACCEPT'
GROUP BY ti.intent_id, ti.timestamp, ti.symbol_buy, ti.symbol_sell, 
         ti.spread_percentage, ti.estimated_profit
ORDER BY ti.timestamp DESC
LIMIT 20;
```

### 被拒绝的套利机会及原因

```sql
-- 查询被拒绝的套利机会及拒绝原因
SELECT 
    intent_id,
    timestamp,
    symbol_buy,
    symbol_sell,
    spread_percentage,
    estimated_profit,
    rejection_reason,
    created_at
FROM trade_intent
WHERE decision = 'REJECT'
ORDER BY timestamp DESC
LIMIT 50;
```

## 5. 风控日志查询

### 最近的风控动作

```sql
-- 查询最近的风控动作
SELECT 
    log_id,
    action_type,
    action_level,
    trigger_reason,
    description,
    symbol,
    current_exposure,
    exposure_time_ms / 1000.0 as exposure_time_seconds,
    trigger_time
FROM risk_log
ORDER BY trigger_time DESC
LIMIT 50;
```

### 强制平仓记录

```sql
-- 查询所有强制平仓记录
SELECT 
    rl.log_id,
    rl.trigger_reason,
    rl.description,
    rl.symbol,
    rl.price_change_percentage,
    p.position_id,
    p.quantity,
    p.entry_price,
    p.realized_pnl,
    rl.trigger_time
FROM risk_log rl
LEFT JOIN position p ON rl.position_id = p.position_id
WHERE rl.action_type = 'FORCE_CLOSE'
ORDER BY rl.trigger_time DESC;
```

## 6. 每日统计查询

### 查看每日统计

```sql
-- 查询每日统计（最近30天）
SELECT 
    date,
    total_trades,
    detected_opportunities,
    avg_slippage,
    avg_holding_time_ms / 1000.0 / 60.0 as avg_holding_time_minutes,
    total_exposure_time_ms / 1000.0 / 60.0 as total_exposure_time_minutes,
    updated_at
FROM metrics
ORDER BY date DESC
LIMIT 30;
```

### 累计盈亏趋势

```sql
-- 查询累计盈亏趋势（最近30天）
-- 注意：实际盈亏需要从position表的realized_pnl字段统计
SELECT 
    DATE(close_time) as date,
    COUNT(*) as closed_positions,
    SUM(realized_pnl) as daily_pnl,
    SUM(SUM(realized_pnl)) OVER (ORDER BY DATE(close_time)) as cumulative_pnl
FROM position
WHERE status = 'CLOSED'
  AND close_time >= CURRENT_DATE - INTERVAL '30 days'
GROUP BY DATE(close_time)
ORDER BY date;
```

## 7. 余额变化查询

### 最近的余额变化

```sql
-- 查询最近的余额变化
SELECT 
    change_id,
    asset,
    change_amount,
    balance_before,
    balance_after,
    change_type,
    change_reason,
    change_time
FROM balance_change
ORDER BY change_time DESC
LIMIT 50;
```

### 按资产类型统计余额变化

```sql
-- 按资产类型统计余额变化（今日）
SELECT 
    asset,
    change_type,
    COUNT(*) as change_count,
    SUM(change_amount) as total_change
FROM balance_change
WHERE DATE(change_time) = CURRENT_DATE
GROUP BY asset, change_type
ORDER BY asset, change_type;
```

## 8. 性能分析查询

### 平均持仓时间分析

```sql
-- 分析平均持仓时间（按交易对）
SELECT 
    symbol,
    COUNT(*) as trade_count,
    AVG(EXTRACT(EPOCH FROM (close_time - entry_time))) as avg_holding_seconds,
    MIN(EXTRACT(EPOCH FROM (close_time - entry_time))) as min_holding_seconds,
    MAX(EXTRACT(EPOCH FROM (close_time - entry_time))) as max_holding_seconds
FROM position
WHERE status = 'CLOSED'
  AND close_time >= CURRENT_DATE - INTERVAL '30 days'
GROUP BY symbol;
```

### 滑点误差分析

```sql
-- 分析滑点误差（预估 vs 实际）
SELECT 
    ti.intent_id,
    ti.estimated_slippage_buy + ti.estimated_slippage_sell as estimated_total_slippage,
    AVG(ABS(f.slippage)) as actual_avg_slippage,
    AVG(ABS(f.slippage_percentage)) as actual_avg_slippage_percentage,
    AVG(ABS(f.slippage)) - (ti.estimated_slippage_buy + ti.estimated_slippage_sell) as slippage_error,
    COUNT(f.fill_id) as fill_count
FROM trade_intent ti
JOIN orders o ON ti.intent_id = o.intent_id
JOIN fills f ON o.order_id = f.order_id
WHERE ti.decision = 'ACCEPT'
  AND o.status = 'FILLED'
GROUP BY ti.intent_id, ti.estimated_slippage_buy, ti.estimated_slippage_sell
ORDER BY ti.intent_id DESC
LIMIT 20;
```

## 使用说明

1. 在pgAdmin中连接到数据库
2. 打开Query Tool
3. 复制上述SQL语句
4. 替换参数（如 `:order_id` 替换为实际值）
5. 执行查询

## 注意事项

- 所有时间字段使用UTC时区
- 金额字段使用NUMERIC类型，精度为20位，小数8位
- 时间差计算使用毫秒，查询时转换为秒或分钟便于阅读
- 建议对大数据量查询添加时间范围限制
- `market_tick` 表是TimescaleDB超表，按时间自动分区，查询性能优异
- `position` 表的 `status` 字段可能的值：'OPEN', 'CLOSING', 'CLOSED'
- `orders` 表的 `status` 字段可能的值：'PENDING', 'NEW', 'PARTIALLY_FILLED', 'FILLED', 'CANCELLED', 'REJECTED'
- 所有表都有 `is_simulation` 字段，用于区分模拟和真实交易数据

## 快速查询模板

### 查看系统配置

```sql
-- 查看所有系统配置
SELECT config_key, config_value, config_type, category, description
FROM system_config
ORDER BY category, config_key;
```

### 查看账户余额

```sql
-- 查看当前账户余额
SELECT asset, available_balance, locked_balance, total_balance, updated_at
FROM account_balance
ORDER BY asset;
```

### 查看最近的套利机会检测

```sql
-- 查看最近检测到的套利机会（包括被拒绝的）
SELECT 
    intent_id,
    timestamp,
    symbol_buy,
    symbol_sell,
    spread_percentage,
    estimated_profit,
    decision,
    rejection_reason,
    created_at
FROM trade_intent
ORDER BY timestamp DESC
LIMIT 50;
```




