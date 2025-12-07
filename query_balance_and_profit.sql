-- 查询初始余额、当前余额和订单收益

-- 1. 查询当前账户余额
SELECT 
    '当前账户余额' as info_type,
    asset,
    balance as current_balance,
    available_balance,
    frozen_balance,
    updated_at
FROM account_balance
ORDER BY asset;

-- 2. 查询初始余额（从balance_change表的最早记录）
SELECT 
    '初始余额（最早记录）' as info_type,
    asset,
    balance_before as initial_balance,
    change_time as record_time
FROM balance_change
WHERE (asset, change_time) IN (
    SELECT asset, MIN(change_time)
    FROM balance_change
    GROUP BY asset
)
ORDER BY asset;

-- 3. 查询所有已平仓持仓的总收益
SELECT 
    '已平仓持仓总收益' as info_type,
    COUNT(*) as total_closed_positions,
    SUM(realized_pnl) as total_realized_pnl,
    AVG(realized_pnl) as avg_pnl,
    MAX(realized_pnl) as max_profit,
    MIN(realized_pnl) as max_loss,
    SUM(CASE WHEN realized_pnl > 0 THEN realized_pnl ELSE 0 END) as total_profit,
    SUM(CASE WHEN realized_pnl < 0 THEN ABS(realized_pnl) ELSE 0 END) as total_loss,
    SUM(CASE WHEN realized_pnl > 0 THEN 1 ELSE 0 END) as profitable_trades,
    SUM(CASE WHEN realized_pnl <= 0 THEN 1 ELSE 0 END) as loss_trades
FROM position
WHERE status = 'CLOSED';

-- 4. 查询当前持仓的未实现盈亏
SELECT 
    '当前持仓（未实现盈亏）' as info_type,
    position_id,
    symbol,
    quantity,
    entry_price,
    current_price,
    unrealized_pnl,
    entry_time
FROM position
WHERE status = 'OPEN'
ORDER BY entry_time DESC;

-- 5. 查询所有余额变化汇总（按资产类型）
SELECT 
    '余额变化汇总' as info_type,
    asset,
    COUNT(*) as change_count,
    SUM(CASE WHEN change_type = 'TRADE' THEN change_amount ELSE 0 END) as trade_changes,
    SUM(CASE WHEN change_type = 'COMMISSION' THEN change_amount ELSE 0 END) as commission_changes,
    SUM(change_amount) as total_change,
    MIN(change_time) as first_change_time,
    MAX(change_time) as last_change_time
FROM balance_change
GROUP BY asset
ORDER BY asset;

-- 6. 查询USDT的初始余额（从系统配置或最早余额记录）
SELECT 
    'USDT初始余额（系统配置）' as info_type,
    config_value::NUMERIC as initial_balance_usdt
FROM system_config
WHERE config_key = 'simulation_initial_balance';


