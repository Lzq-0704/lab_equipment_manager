-- 测试数据 + 数据库用户权限分配
USE equipment_booking;

-- ===== 1. 角色数据 =====
INSERT INTO Role (role_id, role_name, description) VALUES
(1, 'super_admin', '超级管理员，拥有所有权限'),
(2, 'admin', '管理员，负责设备和预约审批管理'),
(3, 'user', '普通用户，可查询设备和提交借用申请');

-- ===== 2. 用户数据 =====
-- 密码明文均为 "123456"，此处仅演示用
INSERT INTO User (user_no, username, password, role_id, phone) VALUES
('admin001', '超级管理员', '123456', 1, '13800000001'),
('admin002', '设备管理员', '123456', 2, '13800000002'),
('2024001', '张三', '123456', 3, '13800000003'),
('2024002', '李四', '123456', 3, '13800000004'),
('2024003', '王五', '123456', 3, '13800000005');

-- ===== 3. 设备类别数据 =====
INSERT INTO Category (cat_id, cat_name, description) VALUES
(1, '计算机类', '台式机、笔记本、服务器等'),
(2, '电子仪器类', '示波器、万用表、信号发生器等'),
(3, '机械类', '3D打印机、激光切割机、数控机床等'),
(4, '实验耗材类', '实验器材、试剂、零件等');

-- ===== 4. 设备数据 =====
INSERT INTO Device (dev_name, cat_id, specification, status, location) VALUES
('联想ThinkStation P360', 1, 'i7-13700/32GB/512GB+2TB', 'available', '实验楼A201'),
('Apple MacBook Pro 14', 1, 'M3 Pro/18GB/512GB', 'available', '实验楼A201'),
('戴尔PowerEdge R740', 1, 'Xeon Silver/64GB/4TB', 'available', '机房B101'),
('数字示波器DS1104Z', 2, '100MHz 4通道', 'available', '实验楼B302'),
('函数信号发生器', 2, 'SDG2042X 40MHz', 'borrowed', '实验楼B302'),
('万用表Fluke 17B+', 2, '数字万用表', 'available', '实验楼B302'),
('3D打印机Ender 3 V2', 3, '220x220x250mm PLA', 'maintenance', '工程中心C105'),
('激光切割机', 3, 'CO2 80W 600x400mm', 'available', '工程中心C105'),
('Arduino开发套件', 2, 'Uno R3 基础套装', 'available', '实验楼A203'),
('树莓派5套装', 1, '8GB版 含官方配件', 'available', '实验楼A203');

-- ===== 5. 预约借用数据 =====
INSERT INTO BorrowRecord (user_id, dev_id, status, borrow_date, return_date, actual_return_time, approver_id) VALUES
(3, 5, 'borrowed', '2026-05-20', '2026-05-30', NULL, 2),
(4, 1, 'returned', '2026-05-10', '2026-05-17', '2026-05-16 15:30:00', 2),
(5, 2, 'approved', '2026-05-25', '2026-06-01', NULL, 2),
(3, 7, 'returned', '2026-05-05', '2026-05-12', '2026-05-11 17:00:00', 2),
(4, 9, 'pending', '2026-05-28', '2026-06-04', NULL, NULL),
(5, 10, 'cancelled', '2026-05-15', '2026-05-20', NULL, NULL);

-- ===== 6. 创建数据库用户并分配权限 =====
-- 查询级用户：仅拥有 SELECT 权限
CREATE USER IF NOT EXISTS 'query_user'@'localhost' IDENTIFIED BY 'query123';
GRANT SELECT ON equipment_booking.* TO 'query_user'@'localhost';

-- 数据修改级用户：拥有 INSERT, UPDATE, DELETE, SELECT 权限
CREATE USER IF NOT EXISTS 'data_user'@'localhost' IDENTIFIED BY 'data123';
GRANT SELECT, INSERT, UPDATE, DELETE ON equipment_booking.* TO 'data_user'@'localhost';

FLUSH PRIVILEGES;
