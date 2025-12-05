-- 交易意图表
-- 记录每次套利决策的理由和依据

CREATE TABLE IF NOT EXISTS trade_intent (
    intent_id VARCHAR(100) PRIMARY KEY,
    timestamp TIMESTAMPTZ NOT NULL,
    
    -- 套利机会信息
    symbol_buy VARCHAR(20) NOT NULL,      -- 买入的交易对
    symbol_sell VARCHAR(20) NOT NULL,      -- 卖出的交易对
    buy_price NUMERIC(20, 8) NOT NULL,    -- 买入价格
    sell_price NUMERIC(20, 8) NOT NULL,  -- 卖出价格
    spread NUMERIC(20, 8) NOT NULL,       -- 价差
    spread_percentage NUMERIC(10, 6) NOT NULL,  -- 价差百分比
    
    -- 滑点估算
    estimated_slippage_buy NUMERIC(20, 8),   -- 买入侧预估滑点
    estimated_slippage_sell NUMERIC(20, 8), -- 卖出侧预估滑点
    estimated_total_cost NUMERIC(20, 8),    -- 预估总成本（滑点+手续费）
    estimated_profit NUMERIC(20, 8),        -- 预估利润
    
    -- 市场深度快照（JSONB格式）
    depth_snapshot_buy JSONB,   -- 买入侧深度快照
    depth_snapshot_sell JSONB,  -- 卖出侧深度快照
    
    -- 延迟对齐信息
    time_skew_ms INTEGER,       -- 两个交易对数据的时间差（毫秒）
    buy_data_time TIMESTAMPTZ,  -- 买入侧数据时间
    sell_data_time TIMESTAMPTZ, -- 卖出侧数据时间
    
    -- 决策结果
    decision VARCHAR(20) NOT NULL,  -- 'ACCEPT', 'REJECT', 'PENDING'
    rejection_reason TEXT,            -- 拒绝原因（如果被拒绝）
    
    -- 元数据
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 创建索引
CREATE INDEX IF NOT EXISTS idx_trade_intent_timestamp ON trade_intent(timestamp DESC);
CREATE INDEX IF NOT EXISTS idx_trade_intent_decision ON trade_intent(decision, timestamp DESC);
CREATE INDEX IF NOT EXISTS idx_trade_intent_symbols ON trade_intent(symbol_buy, symbol_sell);

-- 添加表注释
COMMENT ON TABLE trade_intent IS '交易意图表 - 记录每次套利决策的理由和依据';

-- 添加字段注释
COMMENT ON COLUMN trade_intent.intent_id IS '交易意图唯一ID，格式：intent_{timestamp}_{symbol_buy}_{symbol_sell}';
COMMENT ON COLUMN trade_intent.timestamp IS '决策时间戳';
COMMENT ON COLUMN trade_intent.symbol_buy IS '买入的交易对（更便宜的交易对）';
COMMENT ON COLUMN trade_intent.symbol_sell IS '卖出的交易对（更贵的交易对）';
COMMENT ON COLUMN trade_intent.buy_price IS '买入价格（买入侧最佳卖价）';
COMMENT ON COLUMN trade_intent.sell_price IS '卖出价格（卖出侧最佳买价）';
COMMENT ON COLUMN trade_intent.spread IS '价差 = |sell_price - buy_price|';
COMMENT ON COLUMN trade_intent.spread_percentage IS '价差百分比 = (spread / buy_price) * 100';
COMMENT ON COLUMN trade_intent.estimated_slippage_buy IS '买入侧预估滑点（基于订单簿深度计算）';
COMMENT ON COLUMN trade_intent.estimated_slippage_sell IS '卖出侧预估滑点（基于订单簿深度计算）';
COMMENT ON COLUMN trade_intent.estimated_total_cost IS '预估总成本 = 预估滑点 + 手续费 + 风控缓冲';
COMMENT ON COLUMN trade_intent.estimated_profit IS '预估利润 = 价差 - 预估总成本';
COMMENT ON COLUMN trade_intent.depth_snapshot_buy IS '买入侧订单簿深度快照（JSONB格式，包含前N档买卖单）';
COMMENT ON COLUMN trade_intent.depth_snapshot_sell IS '卖出侧订单簿深度快照（JSONB格式，包含前N档买卖单）';
COMMENT ON COLUMN trade_intent.time_skew_ms IS '两个交易对数据的时间差（毫秒），超过max_skew_ms将拒绝';
COMMENT ON COLUMN trade_intent.buy_data_time IS '买入侧数据接收时间';
COMMENT ON COLUMN trade_intent.sell_data_time IS '卖出侧数据接收时间';
COMMENT ON COLUMN trade_intent.decision IS '决策结果：ACCEPT(接受), REJECT(拒绝), PENDING(待定)';
COMMENT ON COLUMN trade_intent.rejection_reason IS '拒绝原因（如果decision=REJECT）';
COMMENT ON COLUMN trade_intent.created_at IS '记录创建时间';

