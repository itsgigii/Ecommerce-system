-- OPTIONAL: empties all four tables so the demo starts fresh (stock is restored on the next run).
-- Run as root in MySQL Workbench. Child tables first because of the foreign keys.
USE savanna_mart;
SET SQL_SAFE_UPDATES = 0;   -- Workbench blocks DELETE without a WHERE otherwise
DELETE FROM order_items;
DELETE FROM orders;
DELETE FROM customers;
DELETE FROM products;
SET SQL_SAFE_UPDATES = 1;
