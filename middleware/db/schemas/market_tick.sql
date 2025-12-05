-- 市场行情快照表
-- 存储每秒的Ticker和Depth数据
-- 使用TimescaleDB超表，按时间分区

CREATE TABLE IF NOT EXISTS market_tick (
    timestamp TIMESTAMPTZ NOT NULL,
    symbol VARCHAR(20) NOT NULL,
    
    -- Ticker数据
    best_bid_price NUMERIC(20, 8),
    best_bid_qty NUMERIC(20, 8),
    best_ask_price NUMERIC(20, 8),
    best_ask_qty NUMERIC(20, 8),
    last_price NUMERIC(20, 8),
    volume_24h NUMERIC(20, 8),
    spread NUMERIC(20, 8),
    spread_percentage NUMERIC(10, 6),
    
    -- Depth数据（前20档）
    bids JSONB,  -- [[价格, 数量], ...] 按价格从高到低
    asks JSONB,  -- [[价格, 数量], ...] 按价格从低到高
    
    -- 元数据
    receive_time TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    
    PRIMARY KEY (timestamp, symbol)
);

-- 创建TimescaleDB超表（按时间分区）
SELECT create_hypertable('market_tick', 'timestamp', if_not_exists => TRUE);

-- 创建索引
CREATE INDEX IF NOT EXISTS idx_market_tick_symbol_timestamp ON market_tick(symbol, timestamp DESC);
CREATE INDEX IF NOT EXISTS idx_market_tick_receive_time ON market_tick(receive_time DESC);

-- 添加表注释
COMMENT ON TABLE market_tick IS '市场行情快照表 - 存储每秒的Ticker和Depth数据（TimescaleDB超表，按时间分区）';

-- 添加字段注释
COMMENT ON COLUMN market_tick.timestamp IS '行情时间戳（Binance服务器时间）';
COMMENT ON COLUMN market_tick.symbol IS '交易对符号（如FDUSDUSDT, USDCUSDT）';
COMMENT ON COLUMN market_tick.best_bid_price IS '最佳买价（最高买单价格）';
COMMENT ON COLUMN market_tick.best_bid_qty IS '最佳买价对应的数量';
COMMENT ON COLUMN market_tick.best_ask_price IS '最佳卖价（最低卖单价格）';
COMMENT ON COLUMN market_tick.best_ask_qty IS '最佳卖价对应的数量';
COMMENT ON COLUMN market_tick.last_price IS '最新成交价';
COMMENT ON COLUMN market_tick.volume_24h IS '24小时成交量';
COMMENT ON COLUMN market_tick.spread IS '价差 = best_ask_price - best_bid_price';
COMMENT ON COLUMN market_tick.spread_percentage IS '价差百分比 = (spread / best_bid_price) * 100';
COMMENT ON COLUMN market_tick.bids IS '买单深度数据（JSONB格式，[[价格, 数量], ...]，按价格从高到低）';
COMMENT ON COLUMN market_tick.asks IS '卖单深度数据（JSONB格式，[[价格, 数量], ...]，按价格从低到高）';
COMMENT ON COLUMN market_tick.receive_time IS '本地接收时间（WebSocket消息接收时间）';
COMMENT ON COLUMN market_tick.created_at IS '记录创建时间';

