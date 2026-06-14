-- 实验室设备预约与借用管理系统 - 数据库建库建表脚本
-- MySQL 8.4, utf8mb4

CREATE DATABASE IF NOT EXISTS equipment_booking
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;

USE equipment_booking;

-- 角色表
CREATE TABLE Role (
  role_id     INT AUTO_INCREMENT PRIMARY KEY,
  role_name   VARCHAR(20) NOT NULL UNIQUE COMMENT '角色名: super_admin/admin/user',
  description VARCHAR(100) DEFAULT NULL COMMENT '角色描述'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 用户表
CREATE TABLE User (
  user_id    INT AUTO_INCREMENT PRIMARY KEY,
  user_no    VARCHAR(20) NOT NULL UNIQUE COMMENT '学号/工号',
  username   VARCHAR(50) NOT NULL,
  password   VARCHAR(100) NOT NULL,
  role_id    INT NOT NULL DEFAULT 3 COMMENT '外键: Role.role_id',
  phone      VARCHAR(20) DEFAULT NULL,
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_user_role FOREIGN KEY (role_id) REFERENCES Role(role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE INDEX idx_user_role ON User(role_id);
CREATE INDEX idx_user_no ON User(user_no);

-- 设备类别表
CREATE TABLE Category (
  cat_id      INT AUTO_INCREMENT PRIMARY KEY,
  cat_name    VARCHAR(50) NOT NULL UNIQUE COMMENT '类别名',
  description VARCHAR(200) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 设备表
CREATE TABLE Device (
  dev_id        INT AUTO_INCREMENT PRIMARY KEY,
  dev_name      VARCHAR(100) NOT NULL,
  cat_id        INT NOT NULL COMMENT '外键: Category.cat_id',
  specification VARCHAR(200) DEFAULT NULL COMMENT '规格型号',
  status        VARCHAR(20) NOT NULL DEFAULT 'available' COMMENT '状态: available/borrowed/maintenance',
  location      VARCHAR(100) DEFAULT NULL COMMENT '存放地点',
  add_time      DATETIME DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_device_category FOREIGN KEY (cat_id) REFERENCES Category(cat_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE INDEX idx_device_cat ON Device(cat_id);
CREATE INDEX idx_device_status ON Device(status);

-- 预约借用记录表
CREATE TABLE BorrowRecord (
  record_id         INT AUTO_INCREMENT PRIMARY KEY,
  user_id           INT NOT NULL COMMENT '借用人',
  dev_id            INT NOT NULL COMMENT '设备',
  apply_time        DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '申请时间',
  status            VARCHAR(20) NOT NULL DEFAULT 'pending' COMMENT '状态: pending/approved/borrowed/returned/rejected/cancelled',
  borrow_date       DATE DEFAULT NULL COMMENT '计划借用日期',
  return_date       DATE DEFAULT NULL COMMENT '计划归还日期',
  actual_return_time DATETIME DEFAULT NULL COMMENT '实际归还时间',
  approver_id       INT DEFAULT NULL COMMENT '审批人ID',
  CONSTRAINT fk_borrow_user FOREIGN KEY (user_id) REFERENCES User(user_id),
  CONSTRAINT fk_borrow_device FOREIGN KEY (dev_id) REFERENCES Device(dev_id),
  CONSTRAINT fk_borrow_approver FOREIGN KEY (approver_id) REFERENCES User(user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE INDEX idx_borrow_user ON BorrowRecord(user_id);
CREATE INDEX idx_borrow_dev ON BorrowRecord(dev_id);
CREATE INDEX idx_borrow_status ON BorrowRecord(status);
CREATE INDEX idx_borrow_apply ON BorrowRecord(apply_time);
