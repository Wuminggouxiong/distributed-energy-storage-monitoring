-- 默认角色（密码由 BCrypt 加密存储，以下账号仅用于课程演示）
INSERT IGNORE INTO sys_role (id, role_code, role_name, description) VALUES
    (1, 'ADMIN', '管理员', '用户、电站、设备与系统配置管理'),
    (2, 'OPERATOR', '运维人员', '查看设备、处理告警、管理运维工单'),
    (3, 'MANAGER', '管理人员', '查看运行情况、统计分析与寿命评估报告');

-- 默认测试账号：
-- admin / Admin@123
-- operator / Operator@123
-- operator2 / Operator@123
-- manager / Manager@123
INSERT IGNORE INTO sys_user (id, username, password_hash, real_name, phone, email, status) VALUES
    (1, 'admin', '$2a$10$DQug6T2rGlpKxrsNNpXGYOVpUR.i7ZC0FPJ1ABpeUocPUGDd8M0Ou', '系统管理员', '13800000001', 'admin@dess.local', 'ENABLED'),
    (2, 'operator', '$2a$10$RzhYlcf9XkPML7b5u.paB.j/PKWon8A/EWvWsaKC9tXopCaZxl.Ym', '陈运维', '13800000002', 'operator@dess.local', 'ENABLED'),
    (3, 'manager', '$2a$10$gN6jjb16EqMFpUVNaTbt1.y..LwwrNoXabP8LUAimwRexMQGZxT7i', '林管理', '13800000003', 'manager@dess.local', 'ENABLED'),
    (4, 'operator2', '$2a$10$RzhYlcf9XkPML7b5u.paB.j/PKWon8A/EWvWsaKC9tXopCaZxl.Ym', '周运维', '13800000004', 'operator2@dess.local', 'ENABLED');

INSERT IGNORE INTO sys_user_role (user_id, role_id) VALUES
    (1, 1),
    (2, 2),
    (3, 3),
    (4, 2);
