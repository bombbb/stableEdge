-- Fix position table schema
-- Drop and recreate the position table with correct schema

-- Drop the existing position table
DROP TABLE IF EXISTS position CASCADE;

-- Recreate the position table with correct schema
CREATE TABLE IF NOT EXISTS position (
    position_id BIGSERIAL PRIMARY KEY,
    
    -- Position basic information
    symbol VARCHAR(20) NOT NULL,
    side VARCHAR(4) NOT NULL,             -- 'LONG' or 'SHORT' (currently only LONG)
    
    -- Position quantity
    quantity NUMERIC(20, 8) NOT NULL,
    entry_price NUMERIC(20, 8) NOT NULL, -- Average entry price
    
    -- Current price and profit/loss
    current_price NUMERIC(20, 8),
    unrealized_pnl NUMERIC(20, 8),       -- Unrealized profit/loss
    realized_pnl NUMERIC(20, 8) DEFAULT 0, -- Realized profit/loss
    
    -- Position time
    entry_time TIMESTAMPTZ NOT NULL,     -- Entry time
    exposure_time_ms BIGINT,             -- Position duration (milliseconds)
    
    -- Position status
    status VARCHAR(20) NOT NULL,         -- 'OPEN', 'CLOSING', 'CLOSED'
    
    -- Related orders
    entry_order_id BIGINT,               -- Entry order ID
    exit_order_id BIGINT,                -- Exit order ID
    
    -- Arbitrage information
    arbitrage_pair_symbol VARCHAR(20),   -- Arbitrage pair symbol (e.g. buy FDUSDUSDT, pair USDCUSDT)
    target_exit_price NUMERIC(20, 8),    -- Target exit price
    max_exposure_time_ms BIGINT,         -- Maximum position duration (milliseconds)
    max_exposure_amount NUMERIC(20, 8), -- Maximum position amount
    
    -- Risk control information
    panic_close_triggered BOOLEAN DEFAULT FALSE, -- Whether forced closure is triggered
    panic_close_reason TEXT,             -- Forced closure reason
    
    -- Simulation execution related fields
    is_simulation BOOLEAN DEFAULT TRUE,  -- Is simulation position
    
    -- Time information
    update_time TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    close_time TIMESTAMPTZ,              -- Close time
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    
    FOREIGN KEY (entry_order_id) REFERENCES orders(order_id),
    FOREIGN KEY (exit_order_id) REFERENCES orders(order_id)
);

-- Create indexes
CREATE INDEX IF NOT EXISTS idx_position_symbol_status ON position(symbol, status);
CREATE INDEX IF NOT EXISTS idx_position_status ON position(status, entry_time DESC);
CREATE INDEX IF NOT EXISTS idx_position_entry_time ON position(entry_time DESC);
CREATE INDEX IF NOT EXISTS idx_position_entry_order_id ON position(entry_order_id);

-- Add table comment
COMMENT ON TABLE position IS 'Position table - stores current position status and naked position information';

-- Add column comments
COMMENT ON COLUMN position.position_id IS 'Position ID (primary key, auto-increment)';
COMMENT ON COLUMN position.symbol IS 'Position symbol (e.g. FDUSDUSDT, USDCUSDT)';
COMMENT ON COLUMN position.side IS 'Position side: LONG (long), SHORT (short, currently only LONG)';
COMMENT ON COLUMN position.quantity IS 'Position quantity (base asset quantity)';
COMMENT ON COLUMN position.entry_price IS 'Average entry price (weighted average price of all buy orders)';
COMMENT ON COLUMN position.current_price IS 'Current market price (latest ask price)';
COMMENT ON COLUMN position.unrealized_pnl IS 'Unrealized PNL = (current_price - entry_price) * quantity';
COMMENT ON COLUMN position.realized_pnl IS 'Realized profit/loss (calculated after closing)';
COMMENT ON COLUMN position.entry_time IS 'Entry time (first buy order execution time)';
COMMENT ON COLUMN position.exposure_time_ms IS 'Position duration (milliseconds), used for naked position strategy, forced closure if exceeds max_exposure_time_ms';
COMMENT ON COLUMN position.status IS 'Position status: OPEN (open), CLOSING (closing), CLOSED (closed)';
COMMENT ON COLUMN position.entry_order_id IS 'Entry order ID (first buy order)';
COMMENT ON COLUMN position.exit_order_id IS 'Exit order ID (sell order)';
COMMENT ON COLUMN position.arbitrage_pair_symbol IS 'Arbitrage pair symbol (e.g. buy FDUSDUSDT, pair USDCUSDT)';
COMMENT ON COLUMN position.target_exit_price IS 'Target exit price (expected sell price)';
COMMENT ON COLUMN position.max_exposure_time_ms IS 'Maximum position duration (milliseconds), read from system_config table';
COMMENT ON COLUMN position.max_exposure_amount IS 'Maximum position amount (USDT), read from system_config table';
COMMENT ON COLUMN position.panic_close_triggered IS 'Whether forced closure is triggered (price reversal or timeout)';
COMMENT ON COLUMN position.panic_close_reason IS 'Forced closure reason (e.g.: TIME_LIMIT, PRICE_REVERSAL, MAX_LOSS)';
COMMENT ON COLUMN position.is_simulation IS 'Is simulation position (true=simulation, false=real position)';
COMMENT ON COLUMN position.update_time IS 'Last update time';
COMMENT ON COLUMN position.close_time IS 'Close time (close order execution time)';
COMMENT ON COLUMN position.created_at IS 'Record creation time';


