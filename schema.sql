-- Optional: the app creates all of this automatically on first start.
-- Run manually only if you prefer to set up the database yourself.
CREATE DATABASE IF NOT EXISTS dailynest CHARACTER SET utf8mb4;
USE dailynest;

CREATE TABLE IF NOT EXISTS users (
  id INT AUTO_INCREMENT PRIMARY KEY,
  username VARCHAR(50) NOT NULL UNIQUE,
  full_name VARCHAR(100) NOT NULL,
  role VARCHAR(10) NOT NULL,            -- ADMIN or CASHIER
  salt VARCHAR(40) NOT NULL,
  hash VARCHAR(80) NOT NULL,
  active TINYINT(1) NOT NULL DEFAULT 1
);

CREATE TABLE IF NOT EXISTS products (
  id INT AUTO_INCREMENT PRIMARY KEY,
  code VARCHAR(40) NOT NULL UNIQUE,
  name VARCHAR(120) NOT NULL,
  category VARCHAR(60) NOT NULL,
  price DECIMAL(10,2) NOT NULL,
  stock INT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS sales (
  id INT AUTO_INCREMENT PRIMARY KEY,
  sale_time DATETIME NOT NULL,
  cashier VARCHAR(100) NOT NULL,
  cashier_id INT NULL,
  customer VARCHAR(100) NOT NULL DEFAULT '',
  method VARCHAR(20) NOT NULL,
  subtotal DECIMAL(10,2) NOT NULL,
  discount_label VARCHAR(60) NOT NULL,
  discount_pct DECIMAL(5,2) NOT NULL,
  discount_amt DECIMAL(10,2) NOT NULL,
  total DECIMAL(10,2) NOT NULL,
  payment DECIMAL(10,2) NOT NULL,
  change_amt DECIMAL(10,2) NOT NULL,
  INDEX idx_sale_time (sale_time),
  INDEX idx_sales_cashier_time (cashier_id, sale_time)
);

CREATE TABLE IF NOT EXISTS sale_items (
  id INT AUTO_INCREMENT PRIMARY KEY,
  sale_id INT NOT NULL,
  product_id INT NOT NULL,
  product_name VARCHAR(120) NOT NULL,
  unit_price DECIMAL(10,2) NOT NULL,
  qty INT NOT NULL,
  FOREIGN KEY (sale_id) REFERENCES sales(id) ON DELETE CASCADE
);
