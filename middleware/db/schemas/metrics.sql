-- 每日统计表
-- 存储每日性能指标和统计数据

CREATE TABLE IF NOT EXISTS metrics (
    metric_id BIGSERIAL PRIMARY KEY,
    date DATE NOT NULL UNIQUE,            -- 统计日期
    
    -- 交易统计
    total_trades INTEGER DEFAULT 0,        -- 总交易次数
    successful_trades INTEGER DEFAULT 0,   -- 成功交易次数
    failed_trades INTEGER DEFAULT 0,      -- 失败交易次数
    success_rate NUMERIC(5, 4),           -- 成功率
    
    -- 盈亏统计
    total_pnl NUMERIC(20, 8) DEFAULT 0,  -- 总盈亏
    realized_pnl NUMERIC(20, 8) DEFAULT 0, -- 已实现盈亏
    unrealized_pnl NUMERIC(20, 8) DEFAULT 0, -- 未实现盈亏
    total_profit NUMERIC(20, 8) DEFAULT 0,  -- 总利润
    total_loss NUMERIC(20, 8) DEFAULT 0,    -- 总亏损
    
    -- 滑点统计
    avg_slippage NUMERIC(20, 8),          -- 平均滑点
    max_slippage NUMERIC(20, 8),          -- 最大滑点
    min_slippage NUMERIC(20, 8),          -- 最小滑点
    slippage_error_avg NUMERIC(20, 8),    -- 平均滑点误差（预估 vs 实际）
    
    -- 持仓统计
    avg_holding_time_ms BIGINT,          -- 平均持仓时间（毫秒）
    max_holding_time_ms BIGINT,           -- 最大持仓时间（毫秒）
    total_exposure_time_ms BIGINT DEFAULT 0, -- 总持仓时间（毫秒）
    
    -- 订单统计
    total_orders INTEGER DEFAULT 0,       -- 总订单数
    filled_orders INTEGER DEFAULT 0,      -- 已成交订单数
    cancelled_orders INTEGER DEFAULT 0,   -- 已取消订单数
    maker_orders INTEGER DEFAULT 0,       -- Maker订单数
    taker_orders INTEGER DEFAULT 0,      -- Taker订单数
    
    -- 费用统计
    total_commission NUMERIC(20, 8) DEFAULT 0, -- 总手续费
    
    -- 套利机会统计
    detected_opportunities INTEGER DEFAULT 0, -- 检测到的套利机会数
    executed_opportunities INTEGER DEFAULT 0,  -- 执行的套利机会数
    rejected_opportunities INTEGER DEFAULT 0,  -- 拒绝的套利机会数
    
    -- 风控统计
    risk_blocks INTEGER DEFAULT 0,        -- 风控阻止次数
    force_closes INTEGER DEFAULT 0,       -- 强制平仓次数
    
    -- 时间信息
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 创建索引
CREATE INDEX IF NOT EXISTS idx_metrics_date ON metrics(date DESC);

-- 添加表注释
COMMENT ON TABLE metrics IS '每日统计表 - 存储每日性能指标和统计数据';

-- 添加字段注释
COMMENT ON COLUMN metrics.metric_id IS '统计ID（主键，自增）';
COMMENT ON COLUMN metrics.date IS '统计日期（YYYY-MM-DD）';
COMMENT ON COLUMN metrics.total_trades IS '总交易次数（当日所有交易）';
COMMENT ON COLUMN metrics.successful_trades IS '成功交易次数（完成套利的交易）';
COMMENT ON COLUMN metrics.failed_trades IS '失败交易次数（亏损或未完成的交易）';
COMMENT ON COLUMN metrics.success_rate IS '成功率 = successful_trades / total_trades';
COMMENT ON COLUMN metrics.total_pnl IS '总盈亏（已实现 + 未实现）';
COMMENT ON COLUMN metrics.realized_pnl IS '已实现盈亏（平仓后的盈亏）';
COMMENT ON COLUMN metrics.unrealized_pnl IS '未实现盈亏（持仓中的盈亏）';
COMMENT ON COLUMN metrics.total_profit IS '总利润（盈利交易的利润总和）';
COMMENT ON COLUMN metrics.total_loss IS '总亏损（亏损交易的亏损总和）';
COMMENT ON COLUMN metrics.avg_slippage IS '平均滑点（所有成交的平均滑点）';
COMMENT ON COLUMN metrics.max_slippage IS '最大滑点（当日最大滑点）';
COMMENT ON COLUMN metrics.min_slippage IS '最小滑点（当日最小滑点）';
COMMENT ON COLUMN metrics.slippage_error_avg IS '平均滑点误差 = 平均(实际滑点 - 预估滑点)，用于评估滑点估算准确性';
COMMENT ON COLUMN metrics.avg_holding_time_ms IS '平均持仓时间（毫秒）';
COMMENT ON COLUMN metrics.max_holding_time_ms IS '最大持仓时间（毫秒）';
COMMENT ON COLUMN metrics.total_exposure_time_ms IS '总持仓时间（毫秒，所有持仓时间的总和）';
COMMENT ON COLUMN metrics.total_orders IS '总订单数';
COMMENT ON COLUMN metrics.filled_orders IS '已成交订单数';
COMMENT ON COLUMN metrics.cancelled_orders IS '已取消订单数';
COMMENT ON COLUMN metrics.maker_orders IS 'Maker订单数（提供流动性）';
COMMENT ON COLUMN metrics.taker_orders IS 'Taker订单数（消耗流动性）';
COMMENT ON COLUMN metrics.total_commission IS '总手续费（当日支付的手续费总和）';
COMMENT ON COLUMN metrics.detected_opportunities IS '检测到的套利机会数（trade_intent表中decision=ACCEPT的数量）';
COMMENT ON COLUMN metrics.executed_opportunities IS '执行的套利机会数（实际下单的机会）';
COMMENT ON COLUMN metrics.rejected_opportunities IS '拒绝的套利机会数（trade_intent表中decision=REJECT的数量）';
COMMENT ON COLUMN metrics.risk_blocks IS '风控阻止次数（risk_log表中action_type=BLOCK_ORDER的数量）';
COMMENT ON COLUMN metrics.force_closes IS '强制平仓次数（risk_log表中action_type=FORCE_CLOSE的数量）';
COMMENT ON COLUMN metrics.created_at IS '记录创建时间';
COMMENT ON COLUMN metrics.updated_at IS '最后更新时间';

