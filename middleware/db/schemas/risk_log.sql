-- 风控日志表
-- 记录所有风控动作和决策

CREATE TABLE IF NOT EXISTS risk_log (
    log_id BIGSERIAL PRIMARY KEY,
    
    -- 风控动作类型
    action_type VARCHAR(50) NOT NULL,    -- 'BLOCK_ORDER', 'FORCE_CLOSE', 'REDUCE_EXPOSURE', 'ENTER_SAFE_MODE'
    action_level VARCHAR(20) NOT NULL,    -- 'INFO', 'WARNING', 'ERROR', 'CRITICAL'
    
    -- 触发原因
    trigger_reason VARCHAR(100) NOT NULL, -- 'EXPOSURE_LIMIT', 'TIME_LIMIT', 'PRICE_REVERSAL', 'DATA_STALE', 'SLIPPAGE_TOO_HIGH'
    description TEXT,                    -- 详细描述
    
    -- 相关数据
    symbol VARCHAR(20),
    intent_id VARCHAR(100),
    order_id BIGINT,
    position_id BIGINT,
    
    -- 风控参数快照
    current_exposure NUMERIC(20, 8),     -- 当前持仓金额
    max_exposure_amount NUMERIC(20, 8), -- 最大持仓金额限制
    exposure_time_ms BIGINT,             -- 当前持仓时间（毫秒）
    max_exposure_time_ms BIGINT,         -- 最大持仓时间限制（毫秒）
    
    -- 价格信息
    current_price NUMERIC(20, 8),
    entry_price NUMERIC(20, 8),
    price_change_percentage NUMERIC(10, 6), -- 价格变化百分比
    
    -- 时间信息
    trigger_time TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    
    FOREIGN KEY (intent_id) REFERENCES trade_intent(intent_id) ON DELETE SET NULL,
    FOREIGN KEY (order_id) REFERENCES orders(order_id) ON DELETE SET NULL,
    FOREIGN KEY (position_id) REFERENCES position(position_id) ON DELETE SET NULL
);

-- 创建索引
CREATE INDEX IF NOT EXISTS idx_risk_log_action_type ON risk_log(action_type, trigger_time DESC);
CREATE INDEX IF NOT EXISTS idx_risk_log_trigger_time ON risk_log(trigger_time DESC);
CREATE INDEX IF NOT EXISTS idx_risk_log_symbol ON risk_log(symbol, trigger_time DESC);
CREATE INDEX IF NOT EXISTS idx_risk_log_level ON risk_log(action_level, trigger_time DESC);

-- 添加表注释
COMMENT ON TABLE risk_log IS '风控日志表 - 记录所有风控动作和决策';

-- 添加字段注释
COMMENT ON COLUMN risk_log.log_id IS '日志ID（主键，自增）';
COMMENT ON COLUMN risk_log.action_type IS '风控动作类型：BLOCK_ORDER(阻止下单), FORCE_CLOSE(强制平仓), REDUCE_EXPOSURE(减少持仓), ENTER_SAFE_MODE(进入安全模式)';
COMMENT ON COLUMN risk_log.action_level IS '日志级别：INFO(信息), WARNING(警告), ERROR(错误), CRITICAL(严重)';
COMMENT ON COLUMN risk_log.trigger_reason IS '触发原因：EXPOSURE_LIMIT(持仓限制), TIME_LIMIT(时间限制), PRICE_REVERSAL(价格反向), DATA_STALE(数据过期), SLIPPAGE_TOO_HIGH(滑点过高)';
COMMENT ON COLUMN risk_log.description IS '详细描述（风控动作的详细说明）';
COMMENT ON COLUMN risk_log.symbol IS '相关交易对符号';
COMMENT ON COLUMN risk_log.intent_id IS '关联的交易意图ID';
COMMENT ON COLUMN risk_log.order_id IS '关联的订单ID';
COMMENT ON COLUMN risk_log.position_id IS '关联的持仓ID';
COMMENT ON COLUMN risk_log.current_exposure IS '当前持仓金额（USDT）';
COMMENT ON COLUMN risk_log.max_exposure_amount IS '最大持仓金额限制（USDT）';
COMMENT ON COLUMN risk_log.exposure_time_ms IS '当前持仓时间（毫秒）';
COMMENT ON COLUMN risk_log.max_exposure_time_ms IS '最大持仓时间限制（毫秒）';
COMMENT ON COLUMN risk_log.current_price IS '当前市场价格';
COMMENT ON COLUMN risk_log.entry_price IS '建仓价格';
COMMENT ON COLUMN risk_log.price_change_percentage IS '价格变化百分比 = ((current_price - entry_price) / entry_price) * 100';
COMMENT ON COLUMN risk_log.trigger_time IS '触发时间';
COMMENT ON COLUMN risk_log.created_at IS '记录创建时间';

