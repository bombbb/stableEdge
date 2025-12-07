-- 系统配置表
-- 存储系统运行时的配置参数，启动时加载到内存
-- 支持动态修改配置，修改后需要重启系统生效

CREATE TABLE IF NOT EXISTS system_config (
    config_key VARCHAR(100) PRIMARY KEY,
    config_value TEXT NOT NULL,
    config_type VARCHAR(20) NOT NULL,        -- 'STRING', 'INTEGER', 'LONG', 'DOUBLE', 'BOOLEAN'
    category VARCHAR(50) NOT NULL,            -- 'RISK', 'TRADING', 'DATA', 'PERFORMANCE'
    description TEXT,                         -- 配置项说明
    default_value TEXT,                       -- 默认值
    min_value NUMERIC(20, 8),                 -- 最小值（数值类型）
    max_value NUMERIC(20, 8),                 -- 最大值（数值类型）
    is_required BOOLEAN DEFAULT TRUE,        -- 是否必需
    is_readonly BOOLEAN DEFAULT FALSE,        -- 是否只读
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 创建索引
CREATE INDEX IF NOT EXISTS idx_system_config_category ON system_config(category);
CREATE INDEX IF NOT EXISTS idx_system_config_updated_at ON system_config(updated_at DESC);

-- 添加表注释
COMMENT ON TABLE system_config IS '系统配置表 - 存储系统运行时的配置参数，启动时加载到内存';

-- 添加字段注释
COMMENT ON COLUMN system_config.config_key IS '配置键（唯一标识符）';
COMMENT ON COLUMN system_config.config_value IS '配置值（文本格式，根据config_type解析）';
COMMENT ON COLUMN system_config.config_type IS '配置值类型：STRING(字符串), INTEGER(整数), LONG(长整数), DOUBLE(浮点数), BOOLEAN(布尔值)';
COMMENT ON COLUMN system_config.category IS '配置分类：RISK(风控), TRADING(交易), DATA(数据), PERFORMANCE(性能)';
COMMENT ON COLUMN system_config.description IS '配置项详细说明和用途';
COMMENT ON COLUMN system_config.default_value IS '默认值（用于重置配置）';
COMMENT ON COLUMN system_config.min_value IS '最小值限制（数值类型配置）';
COMMENT ON COLUMN system_config.max_value IS '最大值限制（数值类型配置）';
COMMENT ON COLUMN system_config.is_required IS '是否必需配置项（true=必需，false=可选）';
COMMENT ON COLUMN system_config.is_readonly IS '是否只读配置项（true=只读，false=可修改）';
COMMENT ON COLUMN system_config.updated_at IS '最后更新时间';
COMMENT ON COLUMN system_config.created_at IS '创建时间';






