-- 账户余额表
-- 存储各资产的当前余额（USDT, FDUSD, USDC等）
-- 支持模拟和真实两种模式

CREATE TABLE IF NOT EXISTS account_balance (
    asset VARCHAR(10) PRIMARY KEY,          -- 资产类型（USDT, FDUSD, USDC等）
    balance NUMERIC(20, 8) NOT NULL DEFAULT 0,  -- 总余额
    available_balance NUMERIC(20, 8) NOT NULL DEFAULT 0,  -- 可用余额（扣除持仓占用）
    frozen_balance NUMERIC(20, 8) NOT NULL DEFAULT 0,     -- 冻结余额（订单占用）
    
    -- 时间信息
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 创建索引
CREATE INDEX IF NOT EXISTS idx_account_balance_updated_at ON account_balance(updated_at DESC);

-- 添加表注释
COMMENT ON TABLE account_balance IS '账户余额表 - 存储各资产的当前余额，支持模拟和真实两种模式';

-- 添加字段注释
COMMENT ON COLUMN account_balance.asset IS '资产类型（USDT, FDUSD, USDC等）';
COMMENT ON COLUMN account_balance.balance IS '总余额';
COMMENT ON COLUMN account_balance.available_balance IS '可用余额（扣除持仓占用）';
COMMENT ON COLUMN account_balance.frozen_balance IS '冻结余额（订单占用）';
COMMENT ON COLUMN account_balance.updated_at IS '最后更新时间';
COMMENT ON COLUMN account_balance.created_at IS '创建时间';






