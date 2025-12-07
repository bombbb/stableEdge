-- 检查并创建缺失的数据库表
-- 用于修复数据库表缺失问题

-- 检查orders表是否存在，如果不存在则创建
DO $$
BEGIN
    IF NOT EXISTS (SELECT FROM information_schema.tables WHERE table_schema = 'public' AND table_name = 'orders') THEN
        RAISE NOTICE 'Creating orders table...';
        
        CREATE TABLE orders (
            order_id BIGSERIAL PRIMARY KEY,
            client_order_id VARCHAR(100) UNIQUE NOT NULL,
            symbol VARCHAR(20) NOT NULL,
            side VARCHAR(4) NOT NULL,
            type VARCHAR(10) NOT NULL,
            time_in_force VARCHAR(10),
            quantity NUMERIC(20, 8) NOT NULL,
            price NUMERIC(20, 8),
            status VARCHAR(20) NOT NULL,
            filled_quantity NUMERIC(20, 8) DEFAULT 0,
            filled_price_avg NUMERIC(20, 8),
            filled_price_weighted NUMERIC(20, 8),
            commission NUMERIC(20, 8) DEFAULT 0,
            commission_asset VARCHAR(10),
            binance_order_id BIGINT,
            binance_order_list_id BIGINT,
            executed_qty NUMERIC(20, 8) DEFAULT 0,
            cummulative_quote_qty NUMERIC(20, 8) DEFAULT 0,
            intent_id VARCHAR(100),
            position_id BIGINT,
            is_simulation BOOLEAN DEFAULT TRUE,
            cancel_reason VARCHAR(100),
            order_time TIMESTAMPTZ NOT NULL,
            update_time TIMESTAMPTZ,
            created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
            notes TEXT
        );
        
        CREATE INDEX IF NOT EXISTS idx_orders_client_order_id ON orders(client_order_id);
        CREATE INDEX IF NOT EXISTS idx_orders_symbol_status ON orders(symbol, status);
        CREATE INDEX IF NOT EXISTS idx_orders_order_time ON orders(order_time DESC);
        CREATE INDEX IF NOT EXISTS idx_orders_intent_id ON orders(intent_id);
        CREATE INDEX IF NOT EXISTS idx_orders_position_id ON orders(position_id);
        CREATE INDEX IF NOT EXISTS idx_orders_status ON orders(status, order_time DESC);
        
        RAISE NOTICE 'orders table created successfully';
    ELSE
        RAISE NOTICE 'orders table already exists';
    END IF;
END
$$;



