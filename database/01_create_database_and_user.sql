-- Run ONCE as the MySQL root user (MySQL Workbench: open this file, then press the lightning-bolt button).
-- CHANGE 'change_me' to your own password, and use the same password in db.properties.

CREATE DATABASE IF NOT EXISTS savanna_mart
    CHARACTER SET utf8mb4;

CREATE USER 'savanna_app'@'localhost' IDENTIFIED 'change-me';

-- The app only needs to read and write rows, not to create or drop tables
GRANT SELECT, INSERT, UPDATE, DELETE ON savanna_mart.* TO 'savanna_app'@'localhost';
