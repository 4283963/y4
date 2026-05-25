-- bike-manager 数据库初始化脚本
-- 用法: mysql -u root -p < schema.sql

CREATE DATABASE IF NOT EXISTS bike_manager
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;

USE bike_manager;

CREATE TABLE IF NOT EXISTS docks (
  dock_id VARCHAR(20) PRIMARY KEY,
  battery DOUBLE NOT NULL,
  lock_open BOOLEAN NOT NULL,
  stuck BOOLEAN NOT NULL DEFAULT FALSE,
  last_report DATETIME NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE INDEX idx_docks_battery ON docks(battery);
CREATE INDEX idx_docks_stuck ON docks(stuck);
