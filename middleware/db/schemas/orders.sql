-- 订单表
-- 存储所有订单信息（包括待执行、执行中、已完成、已取消）

CREATE TABLE IF NOT EXISTS orders (
    order_id BIGSERIAL PRIMARY KEY,
    client_order_id VARCHAR(100) UNIQUE NOT NULL,  -- 客户端订单ID（幂等性保证）
    
    -- 订单基本信息
    symbol VARCHAR(20) NOT NULL,
    side VARCHAR(4) NOT NULL,           -- 'BUY' 或 'SELL'
    type VARCHAR(10) NOT NULL,           -- 'MARKET' 或 'LIMIT'
    time_in_force VARCHAR(10),          -- 'GTC', 'IOC', 'FOK'
    
    -- 订单数量
    quantity NUMERIC(20, 8) NOT NULL,
    price NUMERIC(20, 8),                -- 限价单价格（市价单为NULL）
    
    -- 订单状态
    status VARCHAR(20) NOT NULL,        -- 'PENDING', 'NEW', 'PARTIALLY_FILLED', 'FILLED', 'CANCELLED', 'REJECTED'
    
    -- 成交信息
    filled_quantity NUMERIC(20, 8) DEFAULT 0,
    filled_price_avg NUMERIC(20, 8),     -- 平均成交价
    filled_price_weighted NUMERIC(20, 8), -- 加权平均成交价
    
    -- 费用信息
    commission NUMERIC(20, 8) DEFAULT 0,
    commission_asset VARCHAR(10),
    
    -- Binance订单信息
    binance_order_id BIGINT,             -- Binance返回的订单ID
    binance_order_list_id BIGINT,
    executed_qty NUMERIC(20, 8) DEFAULT 0,
    cummulative_quote_qty NUMERIC(20, 8) DEFAULT 0,
    
    -- 关联信息
    intent_id VARCHAR(100),              -- 关联的交易意图ID
    position_id BIGINT,                  -- 关联的持仓ID
    
    -- 模拟执行相关字段
    is_simulation BOOLEAN DEFAULT TRUE,  -- 是否为模拟订单
    cancel_reason VARCHAR(100),          -- 撤单原因（TIMEOUT, MIN_FILL_RATIO, MANUAL等）
    
    -- 时间信息
    order_time TIMESTAMPTZ NOT NULL,     -- 下单时间
    update_time TIMESTAMPTZ,             -- 最后更新时间
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    
    -- 备注
    notes TEXT
);

-- 创建索引
CREATE INDEX IF NOT EXISTS idx_orders_client_order_id ON orders(client_order_id);
CREATE INDEX IF NOT EXISTS idx_orders_symbol_status ON orders(symbol, status);
CREATE INDEX IF NOT EXISTS idx_orders_order_time ON orders(order_time DESC);
CREATE INDEX IF NOT EXISTS idx_orders_intent_id ON orders(intent_id);
CREATE INDEX IF NOT EXISTS idx_orders_position_id ON orders(position_id);
CREATE INDEX IF NOT EXISTS idx_orders_status ON orders(status, order_time DESC);

-- 添加表注释
COMMENT ON TABLE orders IS '订单表 - 存储所有订单信息（包括待执行、执行中、已完成、已取消）';

-- 添加字段注释
COMMENT ON COLUMN orders.order_id IS '订单ID（主键，自增）';
COMMENT ON COLUMN orders.client_order_id IS '客户端订单ID，用于幂等性保证，格式：hash(symbol + timestamp + direction + amount)';
COMMENT ON COLUMN orders.symbol IS '交易对符号（如FDUSDUSDT, USDCUSDT）';
COMMENT ON COLUMN orders.side IS '订单方向：BUY(买入), SELL(卖出)';
COMMENT ON COLUMN orders.type IS '订单类型：MARKET(市价单), LIMIT(限价单)';
COMMENT ON COLUMN orders.time_in_force IS '订单有效期：GTC(一直有效), IOC(立即成交否则取消), FOK(全部成交否则取消)';
COMMENT ON COLUMN orders.quantity IS '订单数量（基础资产数量）';
COMMENT ON COLUMN orders.price IS '限价单价格（市价单为NULL）';
COMMENT ON COLUMN orders.status IS '订单状态：PENDING(待执行), NEW(新建), PARTIALLY_FILLED(部分成交), FILLED(完全成交), CANCELLED(已取消), REJECTED(已拒绝)';
COMMENT ON COLUMN orders.filled_quantity IS '已成交数量';
COMMENT ON COLUMN orders.filled_price_avg IS '平均成交价（所有成交的加权平均）';
COMMENT ON COLUMN orders.filled_price_weighted IS '加权平均成交价（考虑成交数量的加权平均）';
COMMENT ON COLUMN orders.commission IS '手续费金额';
COMMENT ON COLUMN orders.commission_asset IS '手续费资产类型（如USDT, BNB）';
COMMENT ON COLUMN orders.binance_order_id IS 'Binance返回的订单ID';
COMMENT ON COLUMN orders.binance_order_list_id IS 'Binance订单列表ID（OCO订单等）';
COMMENT ON COLUMN orders.executed_qty IS 'Binance已执行数量';
COMMENT ON COLUMN orders.cummulative_quote_qty IS 'Binance累计成交金额（报价资产）';
COMMENT ON COLUMN orders.intent_id IS '关联的交易意图ID，用于追溯决策理由';
COMMENT ON COLUMN orders.position_id IS '关联的持仓ID（如果订单属于某个持仓）';
COMMENT ON COLUMN orders.is_simulation IS '是否为模拟订单（true=模拟，false=真实币安订单）';
COMMENT ON COLUMN orders.cancel_reason IS '撤单原因：TIMEOUT(超时), MIN_FILL_RATIO(成交比例不足), MANUAL(手动撤单), RISK_LIMIT(风控限制)';
COMMENT ON COLUMN orders.order_time IS '下单时间';
COMMENT ON COLUMN orders.update_time IS '最后更新时间';
COMMENT ON COLUMN orders.created_at IS '记录创建时间';
COMMENT ON COLUMN orders.notes IS '备注信息';

