-- ============================================
-- StableEdge 订单和收益查询SQL
-- 用于在pgAdmin中查看订单和收益情况
-- ============================================

-- ============================================
-- 一、订单查询
-- ============================================

-- 1. 查看最近50笔订单（按时间倒序）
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
    commission,
    commission_asset,
    is_simulation,
    cancel_reason,
    order_time,
    update_time
FROM orders
ORDER BY order_time DESC
LIMIT 50;

-- 2. 查看今日所有订单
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
    commission,
    order_time
FROM orders
WHERE DATE(order_time) = CURRENT_DATE
ORDER BY order_time DESC;

-- 3. 按状态统计订单数量
SELECT 
    status,
    COUNT(*) as order_count,
    SUM(CASE WHEN is_simulation = TRUE THEN 1 ELSE 0 END) as simulation_count,
    SUM(CASE WHEN is_simulation = FALSE THEN 1 ELSE 0 END) as real_count
FROM orders
GROUP BY status
ORDER BY order_count DESC;

-- 4. 查看已成交的订单（FILLED状态）
SELECT 
    order_id,
    client_order_id,
    symbol,
    side,
    quantity,
    filled_quantity,
    filled_price_avg,
    filled_price_weighted,
    commission,
    commission_asset,
    order_time,
    update_time
FROM orders
WHERE status = 'FILLED'
ORDER BY order_time DESC
LIMIT 50;

-- 5. 查看被取消的订单及原因
SELECT 
    order_id,
    client_order_id,
    symbol,
    side,
    quantity,
    price,
    cancel_reason,
    order_time
FROM orders
WHERE status = 'CANCELLED'
ORDER BY order_time DESC
LIMIT 50;

-- 6. 查看指定交易对的订单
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
    order_time
FROM orders
WHERE symbol = 'FDUSDUSDT'  -- 可以改为 'USDCUSDT' 或其他交易对
ORDER BY order_time DESC
LIMIT 50;

-- 7. 查看订单及其成交详情（关联fills表）
SELECT 
    o.order_id,
    o.client_order_id,
    o.symbol,
    o.side,
    o.status,
    o.quantity as order_quantity,
    o.filled_quantity,
    o.filled_price_avg,
    COUNT(f.fill_id) as fill_count,
    SUM(f.quantity) as total_filled_qty,
    AVG(f.price) as avg_fill_price,
    SUM(f.commission) as total_commission
FROM orders o
LEFT JOIN fills f ON o.order_id = f.order_id
GROUP BY o.order_id, o.client_order_id, o.symbol, o.side, o.status, 
         o.quantity, o.filled_quantity, o.filled_price_avg
ORDER BY o.order_time DESC
LIMIT 50;

-- ============================================
-- 二、收益查询
-- ============================================

-- 8. 查看今日收益统计
SELECT 
    DATE(close_time) as date,
    COUNT(*) as total_trades,
    SUM(realized_pnl) as total_pnl,
    AVG(realized_pnl) as avg_pnl,
    MAX(realized_pnl) as max_profit,
    MIN(realized_pnl) as max_loss,
    SUM(CASE WHEN realized_pnl > 0 THEN 1 ELSE 0 END) as profitable_trades,
    SUM(CASE WHEN realized_pnl <= 0 THEN 1 ELSE 0 END) as loss_trades,
    ROUND(SUM(CASE WHEN realized_pnl > 0 THEN 1 ELSE 0 END)::NUMERIC / NULLIF(COUNT(*), 0) * 100, 2) as success_rate_percentage
FROM position
WHERE status = 'CLOSED'
  AND DATE(close_time) = CURRENT_DATE
GROUP BY DATE(close_time);

-- 9. 查看最近7天的收益统计
SELECT 
    DATE(close_time) as date,
    COUNT(*) as total_trades,
    SUM(realized_pnl) as total_pnl,
    AVG(realized_pnl) as avg_pnl,
    MAX(realized_pnl) as max_profit,
    MIN(realized_pnl) as max_loss,
    SUM(CASE WHEN realized_pnl > 0 THEN 1 ELSE 0 END) as profitable_trades,
    SUM(CASE WHEN realized_pnl <= 0 THEN 1 ELSE 0 END) as loss_trades
FROM position
WHERE status = 'CLOSED'
  AND close_time >= CURRENT_DATE - INTERVAL '7 days'
GROUP BY DATE(close_time)
ORDER BY date DESC;

-- 10. 查看累计收益趋势（最近30天）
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

-- 11. 查看总收益统计（所有已平仓持仓）
SELECT 
    COUNT(*) as total_closed_positions,
    SUM(realized_pnl) as total_realized_pnl,
    AVG(realized_pnl) as avg_pnl,
    MAX(realized_pnl) as max_profit,
    MIN(realized_pnl) as max_loss,
    SUM(CASE WHEN realized_pnl > 0 THEN realized_pnl ELSE 0 END) as total_profit,
    SUM(CASE WHEN realized_pnl < 0 THEN ABS(realized_pnl) ELSE 0 END) as total_loss,
    SUM(CASE WHEN realized_pnl > 0 THEN 1 ELSE 0 END) as profitable_trades,
    SUM(CASE WHEN realized_pnl <= 0 THEN 1 ELSE 0 END) as loss_trades,
    ROUND(SUM(CASE WHEN realized_pnl > 0 THEN 1 ELSE 0 END)::NUMERIC / NULLIF(COUNT(*), 0) * 100, 2) as success_rate_percentage
FROM position
WHERE status = 'CLOSED';

-- 12. 按交易对统计收益
SELECT 
    symbol,
    COUNT(*) as trade_count,
    SUM(realized_pnl) as total_pnl,
    AVG(realized_pnl) as avg_pnl,
    MAX(realized_pnl) as max_profit,
    MIN(realized_pnl) as max_loss,
    SUM(CASE WHEN realized_pnl > 0 THEN 1 ELSE 0 END) as profitable_trades,
    SUM(CASE WHEN realized_pnl <= 0 THEN 1 ELSE 0 END) as loss_trades
FROM position
WHERE status = 'CLOSED'
GROUP BY symbol
ORDER BY total_pnl DESC;

-- 13. 查看当前持仓的未实现盈亏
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

-- 14. 查看已平仓持仓的详细信息（包含订单信息）
SELECT 
    p.position_id,
    p.symbol,
    p.quantity,
    p.entry_price,
    p.realized_pnl,
    p.entry_time,
    p.close_time,
    EXTRACT(EPOCH FROM (p.close_time - p.entry_time)) as holding_seconds,
    entry_order.client_order_id as entry_order_id,
    entry_order.filled_price_avg as entry_price_actual,
    exit_order.client_order_id as exit_order_id,
    exit_order.filled_price_avg as exit_price_actual,
    p.is_simulation
FROM position p
LEFT JOIN orders entry_order ON p.entry_order_id = entry_order.order_id
LEFT JOIN orders exit_order ON p.exit_order_id = exit_order.order_id
WHERE p.status = 'CLOSED'
ORDER BY p.close_time DESC
LIMIT 50;

-- 15. 查看每日统计表（metrics表）
SELECT 
    date,
    total_trades,
    successful_trades,
    failed_trades,
    success_rate,
    total_pnl,
    realized_pnl,
    unrealized_pnl,
    total_profit,
    total_loss,
    avg_slippage,
    total_commission,
    updated_at
FROM metrics
ORDER BY date DESC
LIMIT 30;

-- 16. 查看手续费统计
SELECT 
    DATE(order_time) as date,
    COUNT(*) as order_count,
    SUM(commission) as total_commission,
    commission_asset,
    AVG(commission) as avg_commission
FROM orders
WHERE status = 'FILLED'
  AND commission > 0
GROUP BY DATE(order_time), commission_asset
ORDER BY date DESC, commission_asset;

-- 17. 查看收益最好的10笔交易
SELECT 
    position_id,
    symbol,
    quantity,
    entry_price,
    realized_pnl,
    entry_time,
    close_time,
    EXTRACT(EPOCH FROM (close_time - entry_time)) as holding_seconds
FROM position
WHERE status = 'CLOSED'
  AND realized_pnl > 0
ORDER BY realized_pnl DESC
LIMIT 10;

-- 18. 查看亏损最大的10笔交易
SELECT 
    position_id,
    symbol,
    quantity,
    entry_price,
    realized_pnl,
    entry_time,
    close_time,
    EXTRACT(EPOCH FROM (close_time - entry_time)) as holding_seconds
FROM position
WHERE status = 'CLOSED'
  AND realized_pnl < 0
ORDER BY realized_pnl ASC
LIMIT 10;

-- 19. 查看最近30天的成功率趋势
SELECT 
    DATE(close_time) as date,
    COUNT(*) as total_trades,
    SUM(CASE WHEN realized_pnl > 0 THEN 1 ELSE 0 END) as profitable_trades,
    ROUND(SUM(CASE WHEN realized_pnl > 0 THEN 1 ELSE 0 END)::NUMERIC / NULLIF(COUNT(*), 0) * 100, 2) as success_rate_percentage
FROM position
WHERE status = 'CLOSED'
  AND close_time >= CURRENT_DATE - INTERVAL '30 days'
GROUP BY DATE(close_time)
ORDER BY date DESC;

-- 20. 综合收益报表（今日）
SELECT 
    '今日收益统计' as report_type,
    COUNT(DISTINCT p.position_id) as closed_positions,
    SUM(p.realized_pnl) as total_pnl,
    AVG(p.realized_pnl) as avg_pnl,
    SUM(CASE WHEN p.realized_pnl > 0 THEN 1 ELSE 0 END) as profitable_trades,
    SUM(CASE WHEN p.realized_pnl <= 0 THEN 1 ELSE 0 END) as loss_trades,
    COUNT(DISTINCT o.order_id) as total_orders,
    SUM(o.commission) as total_commission,
    COUNT(DISTINCT CASE WHEN o.status = 'FILLED' THEN o.order_id END) as filled_orders
FROM position p
LEFT JOIN orders o ON DATE(o.order_time) = CURRENT_DATE
WHERE p.status = 'CLOSED'
  AND DATE(p.close_time) = CURRENT_DATE;


