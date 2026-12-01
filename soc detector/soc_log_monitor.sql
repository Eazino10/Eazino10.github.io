CREATE DATABASE IF NOT EXISTS soc_log_monitor;
USE soc_log_monitor;

CREATE TABLE IF NOT EXISTS security_alerts (
    alert_id INT AUTO_INCREMENT PRIMARY KEY,
    detected_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    source_ip VARCHAR(45) NOT NULL,
    target_user VARCHAR(64) NOT NULL,
    service_name VARCHAR(32) NOT NULL,
    severity ENUM('MEDIUM', 'HIGH', 'CRITICAL') NOT NULL,
    attempt_count INT NOT NULL,
    firewall_rule VARCHAR(128) NOT NULL
);

CREATE TABLE IF NOT EXISTS blocked_ips (
    ip_address VARCHAR(45) PRIMARY KEY,
    blocked_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    reason VARCHAR(128) NOT NULL,
    status ENUM('ACTIVE_BLOCK', 'RELEASED') DEFAULT 'ACTIVE_BLOCK'
);
