-- ========================================
-- StableEdge 套利系统数据库初始化脚本
-- ========================================
-- 数据库：stableedge_db
-- 用户：stableedge_user
-- 数据库类型：PostgreSQL 14 + TimescaleDB
-- ========================================

-- 创建 TimescaleDB 扩展
CREATE EXTENSION IF NOT EXISTS timescaledb;

-- 创建数据库用户和权限
DO $$
BEGIN
    IF NOT EXISTS (SELECT FROM pg_catalog.pg_roles WHERE rolname = 'stableedge_user') THEN
        CREATE ROLE stableedge_user WITH LOGIN PASSWORD 'stableedge_password_2024';
    END IF;
END
$$;

-- 授予权限
GRANT ALL PRIVILEGES ON DATABASE stableedge_db TO stableedge_user;
GRANT ALL PRIVILEGES ON SCHEMA public TO stableedge_user;

-- 设置时区
SET timezone = 'UTC';

-- ========================================
-- 数据库性能配置
-- ========================================
ALTER SYSTEM SET max_connections = 200;
ALTER SYSTEM SET shared_buffers = '256MB';
ALTER SYSTEM SET effective_cache_size = '1GB';
ALTER SYSTEM SET maintenance_work_mem = '64MB';
ALTER SYSTEM SET checkpoint_completion_target = 0.9;
ALTER SYSTEM SET wal_buffers = '16MB';
ALTER SYSTEM SET default_statistics_target = 100;

-- 重新加载配置
SELECT pg_reload_conf();

-- ========================================
-- 导入表结构
-- ========================================
-- 注意：表结构定义在 schemas/ 目录下的各个SQL文件中
-- Docker会自动执行该目录下的所有SQL文件

-- 表结构说明：
-- 1. system_config - 系统配置表（存储系统运行时配置参数）
-- 2. market_tick - 市场行情快照表（TimescaleDB超表）
-- 3. trade_intent - 交易意图表
-- 4. orders - 订单表
-- 5. fills - 成交详情表
-- 6. position - 持仓表
-- 7. risk_log - 风控日志表
-- 8. metrics - 每日统计表
-- 9. balance_change - 余额变化表

-- 注意：system_config 表的初始化数据在 init_config_data.sql 中
-- Docker 会自动执行 schemas/ 目录下的所有 SQL 文件

-- ========================================
-- 初始化完成
-- ========================================
