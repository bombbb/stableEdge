-- Fix fills table schema
-- Drop and recreate the fills table with correct schema

-- Drop the existing fills table
DROP TABLE IF EXISTS fills CASCADE;

-- Recreate the fills table with correct schema
CREATE TABLE IF NOT EXISTS fills (
    fill_id BIGSERIAL PRIMARY KEY,
    order_id BIGINT NOT NULL,
    client_order_id VARCHAR(100) NOT NULL,
    
    -- Basic fill information
    symbol VARCHAR(20) NOT NULL,
    side VARCHAR(4) NOT NULL,             -- 'BUY' or 'SELL'
    
    -- Fill price and quantity
    price NUMERIC(20, 8) NOT NULL,
    quantity NUMERIC(20, 8) NOT NULL,
    quote_qty NUMERIC(20, 8) NOT NULL,   -- Fill amount (price * quantity)
    
    -- Fee information
    commission NUMERIC(20, 8) NOT NULL,
    commission_asset VARCHAR(10) NOT NULL,
    
    -- Binance fill information
    trade_id BIGINT,                     -- Binance trade ID
    is_buyer BOOLEAN,                    -- Is active buyer
    is_maker BOOLEAN,                    -- Is maker order
    
    -- Slippage analysis
    expected_price NUMERIC(20, 8),       -- Expected fill price (at order time)
    actual_price NUMERIC(20, 8) NOT NULL, -- Actual fill price
    slippage NUMERIC(20, 8),             -- Slippage = actual_price - expected_price
    slippage_percentage NUMERIC(10, 6),  -- Slippage percentage
    
    -- Simulation execution related fields
    is_simulation BOOLEAN DEFAULT TRUE,  -- Is simulation fill
    
    -- Time information
    trade_time TIMESTAMPTZ NOT NULL,      -- Fill time
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    
    -- Related information
    intent_id VARCHAR(100),              -- Related trade intent ID
    
    FOREIGN KEY (order_id) REFERENCES orders(order_id) ON DELETE CASCADE
);

-- Create indexes
CREATE INDEX IF NOT EXISTS idx_fills_order_id ON fills(order_id);
CREATE INDEX IF NOT EXISTS idx_fills_client_order_id ON fills(client_order_id);
CREATE INDEX IF NOT EXISTS idx_fills_symbol_trade_time ON fills(symbol, trade_time DESC);
CREATE INDEX IF NOT EXISTS idx_fills_trade_time ON fills(trade_time DESC);
CREATE INDEX IF NOT EXISTS idx_fills_intent_id ON fills(intent_id);

-- Add table comment
COMMENT ON TABLE fills IS 'Fill details table - stores detailed information for each fill';

-- Add column comments
COMMENT ON COLUMN fills.fill_id IS 'Fill ID (primary key, auto-increment)';
COMMENT ON COLUMN fills.order_id IS 'Related order ID';
COMMENT ON COLUMN fills.client_order_id IS 'Client order ID (for idempotency)';
COMMENT ON COLUMN fills.symbol IS 'Trading pair symbol';
COMMENT ON COLUMN fills.side IS 'Fill direction: BUY (buy), SELL (sell)';
COMMENT ON COLUMN fills.price IS 'Fill price';
COMMENT ON COLUMN fills.quantity IS 'Fill quantity (base asset)';
COMMENT ON COLUMN fills.quote_qty IS 'Fill amount (quote asset) = price * quantity';
COMMENT ON COLUMN fills.commission IS 'Commission amount';
COMMENT ON COLUMN fills.commission_asset IS 'Commission asset type (e.g. USDT, BNB)';
COMMENT ON COLUMN fills.trade_id IS 'Binance trade ID';
COMMENT ON COLUMN fills.is_buyer IS 'Is active buyer (true=active buy, false=active sell)';
COMMENT ON COLUMN fills.is_maker IS 'Is maker order (provides liquidity), false for taker order (consumes liquidity)';
COMMENT ON COLUMN fills.expected_price IS 'Expected fill price (expected price at order time)';
COMMENT ON COLUMN fills.actual_price IS 'Actual fill price (fill price returned by Binance)';
COMMENT ON COLUMN fills.slippage IS 'Slippage = actual_price - expected_price, positive means slippage loss, negative means slippage gain';
COMMENT ON COLUMN fills.slippage_percentage IS 'Slippage percentage = (slippage / expected_price) * 100';
COMMENT ON COLUMN fills.is_simulation IS 'Is simulation fill (true=simulation, false=real Binance fill)';
COMMENT ON COLUMN fills.trade_time IS 'Fill time (Binance server time)';
COMMENT ON COLUMN fills.created_at IS 'Record creation time';
COMMENT ON COLUMN fills.intent_id IS 'Related trade intent ID';


