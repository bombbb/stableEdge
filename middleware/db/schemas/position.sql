-- 持仓表
-- 存储当前持仓状态和裸持仓信息

CREATE TABLE IF NOT EXISTS position (
    position_id BIGSERIAL PRIMARY KEY,
    
    -- 持仓基本信息
    symbol VARCHAR(20) NOT NULL,
    side VARCHAR(4) NOT NULL,             -- 'LONG' 或 'SHORT'（当前只做LONG）
    
    -- 持仓数量
    quantity NUMERIC(20, 8) NOT NULL,
    entry_price NUMERIC(20, 8) NOT NULL, -- 建仓均价
    
    -- 当前价格和盈亏
    current_price NUMERIC(20, 8),
    unrealized_pnl NUMERIC(20, 8),       -- 未实现盈亏
    realized_pnl NUMERIC(20, 8) DEFAULT 0, -- 已实现盈亏
    
    -- 持仓时间
    entry_time TIMESTAMPTZ NOT NULL,     -- 建仓时间
    exposure_time_ms BIGINT,             -- 已持仓时间（毫秒）
    
    -- 持仓状态
    status VARCHAR(20) NOT NULL,         -- 'OPEN', 'CLOSING', 'CLOSED'
    
    -- 关联订单
    entry_order_id BIGINT,               -- 建仓订单ID
    exit_order_id BIGINT,                -- 平仓订单ID
    
    -- 套利信息
    arbitrage_pair_symbol VARCHAR(20),   -- 套利配对交易对（如买入FDUSDUSDT，配对USDCUSDT）
    target_exit_price NUMERIC(20, 8),    -- 目标平仓价格
    max_exposure_time_ms BIGINT,         -- 最大持仓时间（毫秒）
    max_exposure_amount NUMERIC(20, 8), -- 最大持仓金额
    
    -- 风控信息
    panic_close_triggered BOOLEAN DEFAULT FALSE, -- 是否触发强制平仓
    panic_close_reason TEXT,             -- 强制平仓原因
    
    -- 模拟执行相关字段
    is_simulation BOOLEAN DEFAULT TRUE,  -- 是否为模拟持仓
    
    -- 时间信息
    update_time TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    close_time TIMESTAMPTZ,              -- 平仓时间
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    
    FOREIGN KEY (entry_order_id) REFERENCES orders(order_id),
    FOREIGN KEY (exit_order_id) REFERENCES orders(order_id)
);

-- 创建索引
CREATE INDEX IF NOT EXISTS idx_position_symbol_status ON position(symbol, status);
CREATE INDEX IF NOT EXISTS idx_position_status ON position(status, entry_time DESC);
CREATE INDEX IF NOT EXISTS idx_position_entry_time ON position(entry_time DESC);
CREATE INDEX IF NOT EXISTS idx_position_entry_order_id ON position(entry_order_id);

-- 添加表注释
COMMENT ON TABLE position IS '持仓表 - 存储当前持仓状态和裸持仓信息';

-- 添加字段注释
COMMENT ON COLUMN position.position_id IS '持仓ID（主键，自增）';
COMMENT ON COLUMN position.symbol IS '持仓交易对符号（如FDUSDUSDT, USDCUSDT）';
COMMENT ON COLUMN position.side IS '持仓方向：LONG(多头), SHORT(空头，当前只做LONG)';
COMMENT ON COLUMN position.quantity IS '持仓数量（基础资产数量）';
COMMENT ON COLUMN position.entry_price IS '建仓均价（所有买入订单的加权平均价）';
COMMENT ON COLUMN position.current_price IS '当前市场价格（最新卖价）';
COMMENT ON COLUMN position.unrealized_pnl IS '未实现盈亏 = (当前价格 - 建仓价格) * 持仓数量';
COMMENT ON COLUMN position.realized_pnl IS '已实现盈亏（平仓后计算）';
COMMENT ON COLUMN position.entry_time IS '建仓时间（第一笔买入订单成交时间）';
COMMENT ON COLUMN position.exposure_time_ms IS '已持仓时间（毫秒），用于裸持仓策略，超过max_exposure_time_ms将强制平仓';
COMMENT ON COLUMN position.status IS '持仓状态：OPEN(持仓中), CLOSING(平仓中), CLOSED(已平仓)';
COMMENT ON COLUMN position.entry_order_id IS '建仓订单ID（第一笔买入订单）';
COMMENT ON COLUMN position.exit_order_id IS '平仓订单ID（卖出订单）';
COMMENT ON COLUMN position.arbitrage_pair_symbol IS '套利配对交易对（如买入FDUSDUSDT，配对USDCUSDT）';
COMMENT ON COLUMN position.target_exit_price IS '目标平仓价格（预期卖出价格）';
COMMENT ON COLUMN position.max_exposure_time_ms IS '最大持仓时间（毫秒），从system_config表读取';
COMMENT ON COLUMN position.max_exposure_amount IS '最大持仓金额（USDT），从system_config表读取';
COMMENT ON COLUMN position.panic_close_triggered IS '是否触发强制平仓（价格反向或超时）';
COMMENT ON COLUMN position.panic_close_reason IS '强制平仓原因（如：TIME_LIMIT, PRICE_REVERSAL, MAX_LOSS）';
COMMENT ON COLUMN position.is_simulation IS '是否为模拟持仓（true=模拟，false=真实持仓）';
COMMENT ON COLUMN position.update_time IS '最后更新时间';
COMMENT ON COLUMN position.close_time IS '平仓时间（平仓订单成交时间）';
COMMENT ON COLUMN position.created_at IS '记录创建时间';

