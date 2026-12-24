-- 2026-12-24 环境变量：任务模板变量（URL / 请求头 / 请求体中的 ${KEY}），值使用 jasypt 加密存储
CREATE TABLE IF NOT EXISTS env_variable (
    id varchar(50) PRIMARY KEY,
    var_key varchar(100) NOT NULL,
    var_value text NOT NULL,
    description varchar(500),
    enabled boolean NOT NULL DEFAULT true,
    create_time timestamp DEFAULT CURRENT_TIMESTAMP,
    update_time timestamp DEFAULT CURRENT_TIMESTAMP
);

CREATE UNIQUE INDEX IF NOT EXISTS uk_env_variable_key ON env_variable (var_key);
