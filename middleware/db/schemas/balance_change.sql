-- 余额变化表
-- 记录每次余额变化，用于对账和审计

CREATE TABLE IF NOT EXISTS balance_change (
    change_id BIGSERIAL PRIMARY KEY,
    
    -- 余额变化信息
    asset VARCHAR(10) NOT NULL,          -- 资产类型（USDT, FDUSD, USDC等）
    change_amount NUMERIC(20, 8) NOT NULL, -- 变化金额（正数为增加，负数为减少）
    balance_before NUMERIC(20, 8),       -- 变化前余额
    balance_after NUMERIC(20, 8),        -- 变化后余额
    
    -- 变化原因
    change_type VARCHAR(50) NOT NULL,     -- 'TRADE', 'COMMISSION', 'DEPOSIT', 'WITHDRAW', 'ADJUSTMENT'
    change_reason TEXT,                  -- 详细原因
    
    -- 关联信息
    order_id BIGINT,                     -- 关联的订单ID（如果是交易导致）
    fill_id BIGINT,                      -- 关联的成交ID
    position_id BIGINT,                   -- 关联的持仓ID
    
    -- 时间信息
    change_time TIMESTAMPTZ NOT NULL,     -- 变化时间
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    
    FOREIGN KEY (order_id) REFERENCES orders(order_id) ON DELETE SET NULL,
    FOREIGN KEY (fill_id) REFERENCES fills(fill_id) ON DELETE SET NULL,
    FOREIGN KEY (position_id) REFERENCES position(position_id) ON DELETE SET NULL
);

-- 创建索引
CREATE INDEX IF NOT EXISTS idx_balance_change_asset_time ON balance_change(asset, change_time DESC);
CREATE INDEX IF NOT EXISTS idx_balance_change_change_time ON balance_change(change_time DESC);
CREATE INDEX IF NOT EXISTS idx_balance_change_type ON balance_change(change_type, change_time DESC);
CREATE INDEX IF NOT EXISTS idx_balance_change_order_id ON balance_change(order_id);

-- 添加表注释
COMMENT ON TABLE balance_change IS '余额变化表 - 记录每次余额变化，用于对账和审计';

-- 添加字段注释
COMMENT ON COLUMN balance_change.change_id IS '变化ID（主键，自增）';
COMMENT ON COLUMN balance_change.asset IS '资产类型（USDT, FDUSD, USDC等）';
COMMENT ON COLUMN balance_change.change_amount IS '变化金额，正数为增加，负数为减少';
COMMENT ON COLUMN balance_change.balance_before IS '变化前余额';
COMMENT ON COLUMN balance_change.balance_after IS '变化后余额';
COMMENT ON COLUMN balance_change.change_type IS '变化类型：TRADE(交易), COMMISSION(手续费), DEPOSIT(充值), WITHDRAW(提现), ADJUSTMENT(调整)';
COMMENT ON COLUMN balance_change.change_reason IS '详细原因（变化的具体说明）';
COMMENT ON COLUMN balance_change.order_id IS '关联的订单ID（如果是交易导致）';
COMMENT ON COLUMN balance_change.fill_id IS '关联的成交ID（如果是交易导致）';
COMMENT ON COLUMN balance_change.position_id IS '关联的持仓ID（如果是持仓相关）';
COMMENT ON COLUMN balance_change.change_time IS '变化时间（Binance服务器时间）';
COMMENT ON COLUMN balance_change.created_at IS '记录创建时间';

