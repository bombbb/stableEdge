-- 成交详情表
-- 存储每笔成交的详细信息

CREATE TABLE IF NOT EXISTS fills (
    fill_id BIGSERIAL PRIMARY KEY,
    order_id BIGINT NOT NULL,
    client_order_id VARCHAR(100) NOT NULL,
    
    -- 成交基本信息
    symbol VARCHAR(20) NOT NULL,
    side VARCHAR(4) NOT NULL,             -- 'BUY' 或 'SELL'
    
    -- 成交价格和数量
    price NUMERIC(20, 8) NOT NULL,
    quantity NUMERIC(20, 8) NOT NULL,
    quote_qty NUMERIC(20, 8) NOT NULL,   -- 成交金额（价格 * 数量）
    
    -- 费用信息
    commission NUMERIC(20, 8) NOT NULL,
    commission_asset VARCHAR(10) NOT NULL,
    
    -- Binance成交信息
    trade_id BIGINT,                     -- Binance成交ID
    is_buyer BOOLEAN,                    -- 是否为主动买入
    is_maker BOOLEAN,                    -- 是否为Maker订单
    
    -- 滑点分析
    expected_price NUMERIC(20, 8),       -- 预期成交价（下单时的预期）
    actual_price NUMERIC(20, 8) NOT NULL, -- 实际成交价
    slippage NUMERIC(20, 8),             -- 滑点 = 实际成交价 - 预期成交价
    slippage_percentage NUMERIC(10, 6),  -- 滑点百分比
    
    -- 模拟执行相关字段
    is_simulation BOOLEAN DEFAULT TRUE,  -- 是否为模拟成交
    
    -- 时间信息
    trade_time TIMESTAMPTZ NOT NULL,      -- 成交时间
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    
    -- 关联信息
    intent_id VARCHAR(100),              -- 关联的交易意图ID
    
    FOREIGN KEY (order_id) REFERENCES orders(order_id) ON DELETE CASCADE
);

-- 创建索引
CREATE INDEX IF NOT EXISTS idx_fills_order_id ON fills(order_id);
CREATE INDEX IF NOT EXISTS idx_fills_client_order_id ON fills(client_order_id);
CREATE INDEX IF NOT EXISTS idx_fills_symbol_trade_time ON fills(symbol, trade_time DESC);
CREATE INDEX IF NOT EXISTS idx_fills_trade_time ON fills(trade_time DESC);
CREATE INDEX IF NOT EXISTS idx_fills_intent_id ON fills(intent_id);

-- 添加表注释
COMMENT ON TABLE fills IS '成交详情表 - 存储每笔成交的详细信息';

-- 添加字段注释
COMMENT ON COLUMN fills.fill_id IS '成交ID（主键，自增）';
COMMENT ON COLUMN fills.order_id IS '关联的订单ID';
COMMENT ON COLUMN fills.client_order_id IS '客户端订单ID（用于幂等性）';
COMMENT ON COLUMN fills.symbol IS '交易对符号';
COMMENT ON COLUMN fills.side IS '成交方向：BUY(买入), SELL(卖出)';
COMMENT ON COLUMN fills.price IS '成交价格';
COMMENT ON COLUMN fills.quantity IS '成交数量（基础资产）';
COMMENT ON COLUMN fills.quote_qty IS '成交金额（报价资产）= price * quantity';
COMMENT ON COLUMN fills.commission IS '手续费金额';
COMMENT ON COLUMN fills.commission_asset IS '手续费资产类型（如USDT, BNB）';
COMMENT ON COLUMN fills.trade_id IS 'Binance成交ID';
COMMENT ON COLUMN fills.is_buyer IS '是否为主动买入（true=主动买入，false=主动卖出）';
COMMENT ON COLUMN fills.is_maker IS '是否为Maker订单（提供流动性），false为Taker订单（消耗流动性）';
COMMENT ON COLUMN fills.expected_price IS '预期成交价（下单时的预期价格）';
COMMENT ON COLUMN fills.actual_price IS '实际成交价（Binance返回的成交价格）';
COMMENT ON COLUMN fills.slippage IS '滑点 = 实际成交价 - 预期成交价，正数表示滑点损失，负数表示滑点收益';
COMMENT ON COLUMN fills.slippage_percentage IS '滑点百分比 = (slippage / expected_price) * 100';
COMMENT ON COLUMN fills.is_simulation IS '是否为模拟成交（true=模拟，false=真实币安成交）';
COMMENT ON COLUMN fills.trade_time IS '成交时间（Binance服务器时间）';
COMMENT ON COLUMN fills.created_at IS '记录创建时间';
COMMENT ON COLUMN fills.intent_id IS '关联的交易意图ID';

