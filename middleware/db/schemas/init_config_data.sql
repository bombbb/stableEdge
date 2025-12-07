-- 系统配置初始化数据
-- 在创建 system_config 表后执行此脚本初始化默认配置

-- ========================================
-- 风控参数配置 (RISK)
-- ========================================

-- 最大裸持仓金额（USDT）
INSERT INTO system_config (config_key, config_value, config_type, category, description, default_value, min_value, max_value, is_required, is_readonly)
VALUES ('max_exposure_amount', '1000', 'DOUBLE', 'RISK', 
    '最大裸持仓金额（USDT）。系统允许的最大单笔持仓金额，超过此值将阻止下单。建议根据账户总资金设置，通常为总资金的10-20%。',
    '1000', 100, 100000, TRUE, FALSE)
ON CONFLICT (config_key) DO NOTHING;

-- 最大裸持仓时间（毫秒）
INSERT INTO system_config (config_key, config_value, config_type, category, description, default_value, min_value, max_value, is_required, is_readonly)
VALUES ('max_exposure_time_ms', '20000', 'LONG', 'RISK',
    '最大裸持仓时间（毫秒）。系统允许的最大持仓时间，超过此时间将强制平仓。对于套利策略，建议设置为15-30秒（15000-30000ms），给市场足够时间完成套利。默认20秒。',
    '20000', 1000, 300000, TRUE, FALSE)
ON CONFLICT (config_key) DO NOTHING;

-- 价格反向强制平仓比例
INSERT INTO system_config (config_key, config_value, config_type, category, description, default_value, min_value, max_value, is_required, is_readonly)
VALUES ('panic_close_ratio', '0.0015', 'DOUBLE', 'RISK',
    '价格反向强制平仓比例。当价格反向变化超过此比例时，立即强制平仓止损。例如0.0015表示0.15%，即价格反向0.15%时触发强制平仓。',
    '0.0015', 0.0001, 0.01, TRUE, FALSE)
ON CONFLICT (config_key) DO NOTHING;

-- 价格向好补腿比例
INSERT INTO system_config (config_key, config_value, config_type, category, description, default_value, min_value, max_value, is_required, is_readonly)
VALUES ('rebalance_spread', '0.0005', 'DOUBLE', 'RISK',
    '价格向好补腿比例。当价格向好变化超过此比例时，可以等待更好价格再补腿。例如0.0005表示0.05%，即价差扩大0.05%时可以等待。',
    '0.0005', 0.0001, 0.01, TRUE, FALSE)
ON CONFLICT (config_key) DO NOTHING;

-- 最大亏损金额（USDT）
INSERT INTO system_config (config_key, config_value, config_type, category, description, default_value, min_value, max_value, is_required, is_readonly)
VALUES ('max_loss_amount', '20', 'DOUBLE', 'RISK',
    '最大亏损金额（USDT）。单笔持仓允许的最大亏损金额（绝对值），超过此值立即强制平仓。对于100 USDT交易，20 USDT相当于20%的最大亏损容忍。此参数与panic_close_ratio配合使用，任一条件触发都会强制平仓。',
    '20', 1, 100, TRUE, FALSE)
ON CONFLICT (config_key) DO NOTHING;

-- 强制平仓订单类型
INSERT INTO system_config (config_key, config_value, config_type, category, description, default_value, min_value, max_value, is_required, is_readonly)
VALUES ('force_close_order_type', 'MARKET', 'STRING', 'RISK',
    '强制平仓时的订单类型。MARKET=市价单（保证快速成交，优先止损），LIMIT=限价单（可能无法成交，有卡单风险）。强烈建议使用MARKET以确保风控有效性。',
    'MARKET', NULL, NULL, TRUE, FALSE)
ON CONFLICT (config_key) DO NOTHING;

-- ========================================
-- 交易参数配置 (TRADING)
-- ========================================

-- 目标价差阈值（调整为0.25%，确保覆盖成本）
INSERT INTO system_config (config_key, config_value, config_type, category, description, default_value, min_value, max_value, is_required, is_readonly)
VALUES ('target_spread', '0.0025', 'DOUBLE', 'TRADING',
    '目标价差阈值。套利机会的最低价差要求，必须覆盖手续费、滑点和风控缓冲。例如0.0025表示0.25%（25个基点）。实际价差必须 >= target_spread 才会下单。',
    '0.0025', 0.0001, 0.01, TRUE, FALSE)
ON CONFLICT (config_key) DO NOTHING;

-- 最大允许滑点
INSERT INTO system_config (config_key, config_value, config_type, category, description, default_value, min_value, max_value, is_required, is_readonly)
VALUES ('max_slippage', '0.0002', 'DOUBLE', 'TRADING',
    '最大允许滑点。单笔交易允许的最大滑点，超过此值将拒绝下单。例如0.0002表示0.02%（2个基点）。',
    '0.0002', 0.0001, 0.01, TRUE, FALSE)
ON CONFLICT (config_key) DO NOTHING;

-- 交易金额（单笔）
INSERT INTO system_config (config_key, config_value, config_type, category, description, default_value, min_value, max_value, is_required, is_readonly)
VALUES ('trade_amount', '100', 'DOUBLE', 'TRADING',
    '单笔交易金额（USDT）。每次套利交易的金额，固定使用此金额，不根据账户余额调整策略。',
    '100', 100, 10000, TRUE, FALSE)
ON CONFLICT (config_key) DO NOTHING;

-- 手续费率（Maker）
INSERT INTO system_config (config_key, config_value, config_type, category, description, default_value, min_value, max_value, is_required, is_readonly)
VALUES ('maker_fee_rate', '0.001', 'DOUBLE', 'TRADING',
    'Maker手续费率。提供流动性时的费率，例如0.001表示0.1%（千分之一）。',
    '0.001', 0, 0.01, TRUE, FALSE)
ON CONFLICT (config_key) DO NOTHING;

-- 手续费率（Taker）
INSERT INTO system_config (config_key, config_value, config_type, category, description, default_value, min_value, max_value, is_required, is_readonly)
VALUES ('taker_fee_rate', '0.001', 'DOUBLE', 'TRADING',
    'Taker手续费率。消耗流动性时的费率，例如0.001表示0.1%（千分之一）。',
    '0.001', 0, 0.01, TRUE, FALSE)
ON CONFLICT (config_key) DO NOTHING;

-- 订单超时时间（毫秒）
INSERT INTO system_config (config_key, config_value, config_type, category, description, default_value, min_value, max_value, is_required, is_readonly)
VALUES ('order_timeout_ms', '15000', 'LONG', 'TRADING',
    '订单超时时间（毫秒）。如果订单在指定时间内未完全成交，自动撤单。设置为15秒给市场足够的成交时间，同时在max_exposure_time(20秒)范围内留出处理空间。稳定币市场流动性通常很好，此时间较为合理。',
    '15000', 3000, 60000, TRUE, FALSE)
ON CONFLICT (config_key) DO NOTHING;

-- 最小成交比例
INSERT INTO system_config (config_key, config_value, config_type, category, description, default_value, min_value, max_value, is_required, is_readonly)
VALUES ('min_fill_ratio', '0.3', 'DOUBLE', 'TRADING',
    '最小成交比例。如果订单成交比例低于此值（例如0.3表示30%），自动撤单并重新评估。对于稳定币市场，30%的阈值较为合理，既能处理流动性不足情况，又不会过于激进。对冲端会根据实际成交量下单，而非预期下单量。',
    '0.3', 0.1, 0.9, TRUE, FALSE)
ON CONFLICT (config_key) DO NOTHING;

-- 最低盈利金额（USDT）
INSERT INTO system_config (config_key, config_value, config_type, category, description, default_value, min_value, max_value, is_required, is_readonly)
VALUES ('min_profit_amount', '0.5', 'DOUBLE', 'TRADING', 
    '最低盈利金额（USDT）。扣除所有成本后，净收益必须 >= 此值才会下单。建议0.5-1.0 USDT。',
    '0.5', 0.1, 10, TRUE, FALSE)
ON CONFLICT (config_key) DO NOTHING;

-- 交易冷却时间（毫秒）
INSERT INTO system_config (config_key, config_value, config_type, category, description, default_value, min_value, max_value, is_required, is_readonly)
VALUES ('trade_cooldown_ms', '5000', 'LONG', 'TRADING',
    '交易冷却时间（毫秒）。两次交易之间的最小时间间隔，防止过度频繁交易。建议3-10秒。',
    '5000', 1000, 60000, TRUE, FALSE)
ON CONFLICT (config_key) DO NOTHING;

-- 系统预热时间（毫秒）
INSERT INTO system_config (config_key, config_value, config_type, category, description, default_value, min_value, max_value, is_required, is_readonly)
VALUES ('warmup_period_ms', '30000', 'LONG', 'TRADING',
    '系统预热时间（毫秒）。系统启动后，等待此时间后才开始交易，用于收集稳定的市场数据。建议30-60秒。',
    '30000', 10000, 300000, TRUE, FALSE)
ON CONFLICT (config_key) DO NOTHING;

-- ========================================
-- 数据参数配置 (DATA)
-- ========================================

-- 最大时间差容忍（毫秒）
INSERT INTO system_config (config_key, config_value, config_type, category, description, default_value, min_value, max_value, is_required, is_readonly)
VALUES ('max_skew_ms', '120', 'LONG', 'DATA',
    '最大时间差容忍（毫秒）。两个交易对数据的时间差超过此值则不下单，确保数据同步。建议设置为100-200ms。',
    '120', 50, 1000, TRUE, FALSE)
ON CONFLICT (config_key) DO NOTHING;

-- 最大WebSocket数据间隔（毫秒）
INSERT INTO system_config (config_key, config_value, config_type, category, description, default_value, min_value, max_value, is_required, is_readonly)
VALUES ('max_ws_gap_ms', '2000', 'LONG', 'DATA',
    '最大WebSocket数据间隔（毫秒）。如果某个交易对超过此时间没收到行情数据，自动进入安全模式。建议设置为2-5秒。',
    '2000', 1000, 10000, TRUE, FALSE)
ON CONFLICT (config_key) DO NOTHING;

-- 订单簿深度档数
INSERT INTO system_config (config_key, config_value, config_type, category, description, default_value, min_value, max_value, is_required, is_readonly)
VALUES ('depth_levels', '20', 'INTEGER', 'DATA',
    '订单簿深度档数。用于滑点估算的订单簿深度，建议设置为10-20档。',
    '20', 5, 50, TRUE, FALSE)
ON CONFLICT (config_key) DO NOTHING;

-- ========================================
-- 性能参数配置 (PERFORMANCE)
-- ========================================

-- 批量写入大小
INSERT INTO system_config (config_key, config_value, config_type, category, description, default_value, min_value, max_value, is_required, is_readonly)
VALUES ('batch_size', '100', 'INTEGER', 'PERFORMANCE',
    '批量写入大小。异步批量写入数据库的批次大小，建议设置为50-200。',
    '100', 10, 1000, TRUE, FALSE)
ON CONFLICT (config_key) DO NOTHING;

-- 批量写入间隔（毫秒）
INSERT INTO system_config (config_key, config_value, config_type, category, description, default_value, min_value, max_value, is_required, is_readonly)
VALUES ('batch_interval_ms', '5000', 'LONG', 'PERFORMANCE',
    '批量写入间隔（毫秒）。异步批量写入数据库的时间间隔，建议设置为3-10秒。',
    '5000', 1000, 30000, TRUE, FALSE)
ON CONFLICT (config_key) DO NOTHING;

-- 套利检测频率（毫秒）
INSERT INTO system_config (config_key, config_value, config_type, category, description, default_value, min_value, max_value, is_required, is_readonly)
VALUES ('arbitrage_check_interval_ms', '100', 'LONG', 'PERFORMANCE',
    '套利检测频率（毫秒）。系统检测套利机会的时间间隔，建议设置为50-200ms。',
    '100', 10, 1000, TRUE, FALSE)
ON CONFLICT (config_key) DO NOTHING;

-- ========================================
-- 用户配置 (USER)
-- ========================================

-- 用户模式
INSERT INTO system_config (config_key, config_value, config_type, category, description, default_value, min_value, max_value, is_required, is_readonly)
VALUES ('user_mode', 'SIMULATION', 'STRING', 'USER',
    '用户模式。SIMULATION=模拟模式（使用模拟资金，不调用真实API），REAL=真实模式（使用真实API key进行交易）。真实模式需要配置环境变量BINANCE_API_KEY和BINANCE_SECRET_KEY。',
    'SIMULATION', NULL, NULL, TRUE, FALSE)
ON CONFLICT (config_key) DO NOTHING;

-- 模拟用户初始资金（USDT）
INSERT INTO system_config (config_key, config_value, config_type, category, description, default_value, min_value, max_value, is_required, is_readonly)
VALUES ('simulation_initial_balance', '3000', 'DOUBLE', 'USER',
    '模拟用户初始资金（USDT）。模拟模式下账户的初始USDT余额，默认3000 USDT。',
    '3000', 100, 1000000, TRUE, FALSE)
ON CONFLICT (config_key) DO NOTHING;

