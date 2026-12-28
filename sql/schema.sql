CREATE TABLE IF NOT EXISTS sys_role (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    role_code VARCHAR(32) NOT NULL,
    role_name VARCHAR(64) NOT NULL,
    description VARCHAR(255) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    CONSTRAINT uk_role_code UNIQUE (role_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS sys_user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(64) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    real_name VARCHAR(64) NOT NULL,
    phone VARCHAR(32) NULL,
    email VARCHAR(128) NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'ENABLED',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    deleted TINYINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_user_username UNIQUE (username),
    INDEX idx_user_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS sys_user_role (
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_user_role_user FOREIGN KEY (user_id) REFERENCES sys_user (id) ON DELETE CASCADE,
    CONSTRAINT fk_user_role_role FOREIGN KEY (role_id) REFERENCES sys_role (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS station (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    station_name VARCHAR(128) NOT NULL,
    station_code VARCHAR(64) NOT NULL,
    region VARCHAR(64) NOT NULL,
    address VARCHAR(255) NOT NULL,
    installed_capacity_mw DECIMAL(12,2) NOT NULL,
    commission_date DATE NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'RUNNING',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    deleted TINYINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_station_code UNIQUE (station_code),
    INDEX idx_station_region (region),
    INDEX idx_station_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS energy_device (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    station_id BIGINT NOT NULL,
    device_code VARCHAR(64) NOT NULL,
    device_name VARCHAR(128) NOT NULL,
    device_type VARCHAR(16) NOT NULL,
    model VARCHAR(128) NOT NULL,
    rated_capacity DECIMAL(12,2) NULL COMMENT '电池额定容量(Ah)或PCS额定功率(kW)',
    commissioned_at DATE NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'ONLINE',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    deleted TINYINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_device_code UNIQUE (device_code),
    CONSTRAINT fk_device_station FOREIGN KEY (station_id) REFERENCES station (id) ON DELETE RESTRICT,
    INDEX idx_device_station (station_id),
    INDEX idx_device_type_status (device_type, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS battery_data (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    device_id BIGINT NOT NULL,
    voltage DECIMAL(10,3) NOT NULL,
    current_value DECIMAL(10,3) NOT NULL COMMENT '充电为负，放电为正',
    temperature DECIMAL(8,3) NOT NULL,
    soc DECIMAL(8,3) NOT NULL,
    soh DECIMAL(8,3) NOT NULL COMMENT '监测侧模拟SOH，不等同于容量评估结果',
    power DECIMAL(10,3) NOT NULL,
    cycle_count DECIMAL(12,3) NOT NULL,
    collect_time DATETIME(3) NOT NULL,
    CONSTRAINT fk_data_device FOREIGN KEY (device_id) REFERENCES energy_device (id) ON DELETE RESTRICT,
    INDEX idx_data_device_time (device_id, collect_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS alarm_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    device_id BIGINT NOT NULL,
    alarm_type VARCHAR(32) NOT NULL,
    alarm_level VARCHAR(16) NOT NULL,
    alarm_status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    message VARCHAR(255) NOT NULL,
    threshold_value DECIMAL(12,3) NULL,
    actual_value DECIMAL(12,3) NULL,
    first_triggered_at DATETIME(3) NOT NULL,
    last_triggered_at DATETIME(3) NOT NULL,
    trigger_count INT NOT NULL DEFAULT 1,
    handled_by BIGINT NULL,
    handle_note VARCHAR(500) NULL,
    handled_at DATETIME(3) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    CONSTRAINT fk_alarm_device FOREIGN KEY (device_id) REFERENCES energy_device (id) ON DELETE RESTRICT,
    CONSTRAINT fk_alarm_handler FOREIGN KEY (handled_by) REFERENCES sys_user (id) ON DELETE SET NULL,
    INDEX idx_alarm_device_status_type (device_id, alarm_status, alarm_type),
    INDEX idx_alarm_level_time (alarm_level, last_triggered_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS battery_assessment (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    device_id BIGINT NOT NULL,
    rated_capacity_ah DECIMAL(12,4) NOT NULL,
    actual_capacity_ah DECIMAL(12,4) NOT NULL,
    soh DECIMAL(8,4) NOT NULL,
    cycle_count DECIMAL(12,3) NOT NULL,
    model_name VARCHAR(128) NULL,
    fitted_intercept DECIMAL(14,6) NULL,
    fitted_slope DECIMAL(14,8) NULL,
    fit_r_squared DECIMAL(8,6) NULL,
    predicted_end_cycle DECIMAL(14,3) NULL,
    rul_cycles DECIMAL(14,3) NULL,
    rul_days DECIMAL(14,2) NULL,
    prediction_status VARCHAR(32) NOT NULL,
    note VARCHAR(500) NOT NULL,
    assessed_at DATETIME(3) NOT NULL,
    CONSTRAINT fk_assessment_device FOREIGN KEY (device_id) REFERENCES energy_device (id) ON DELETE RESTRICT,
    INDEX idx_assessment_device_time (device_id, assessed_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS maintenance_order (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_no VARCHAR(64) NOT NULL,
    device_id BIGINT NOT NULL,
    alarm_id BIGINT NULL,
    title VARCHAR(128) NOT NULL,
    description VARCHAR(1000) NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    priority VARCHAR(16) NOT NULL DEFAULT 'MEDIUM',
    assignee_id BIGINT NULL,
    created_by BIGINT NOT NULL,
    completed_at DATETIME(3) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    CONSTRAINT uk_order_no UNIQUE (order_no),
    CONSTRAINT fk_order_device FOREIGN KEY (device_id) REFERENCES energy_device (id) ON DELETE RESTRICT,
    CONSTRAINT fk_order_alarm FOREIGN KEY (alarm_id) REFERENCES alarm_record (id) ON DELETE SET NULL,
    CONSTRAINT fk_order_assignee FOREIGN KEY (assignee_id) REFERENCES sys_user (id) ON DELETE SET NULL,
    CONSTRAINT fk_order_creator FOREIGN KEY (created_by) REFERENCES sys_user (id) ON DELETE RESTRICT,
    INDEX idx_order_device_status (device_id, status),
    INDEX idx_order_assignee (assignee_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS maintenance_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_id BIGINT NOT NULL,
    operator_id BIGINT NOT NULL,
    action_type VARCHAR(32) NOT NULL,
    content VARCHAR(1000) NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    CONSTRAINT fk_record_order FOREIGN KEY (order_id) REFERENCES maintenance_order (id) ON DELETE CASCADE,
    CONSTRAINT fk_record_operator FOREIGN KEY (operator_id) REFERENCES sys_user (id) ON DELETE RESTRICT,
    INDEX idx_record_order (order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
