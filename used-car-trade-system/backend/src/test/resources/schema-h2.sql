DROP TABLE IF EXISTS analytics_mileage_scatter;
DROP TABLE IF EXISTS analytics_year_trend;
DROP TABLE IF EXISTS analytics_price_bucket;
DROP TABLE IF EXISTS analytics_brand_distribution;
DROP TABLE IF EXISTS price_prediction;
DROP TABLE IF EXISTS audit_log;
DROP TABLE IF EXISTS browse_log;
DROP TABLE IF EXISTS trade_record;
DROP TABLE IF EXISTS inquiry_order;
DROP TABLE IF EXISTS favorite;
DROP TABLE IF EXISTS car_image;
DROP TABLE IF EXISTS car;
DROP TABLE IF EXISTS `user`;

CREATE TABLE `user` (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  username VARCHAR(50) NOT NULL UNIQUE,
  password VARCHAR(255) NOT NULL,
  nickname VARCHAR(50) NOT NULL,
  phone VARCHAR(20) NOT NULL,
  email VARCHAR(100),
  role VARCHAR(20) NOT NULL,
  created_at TIMESTAMP,
  updated_at TIMESTAMP
);

CREATE TABLE car (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  seller_id BIGINT NOT NULL,
  title VARCHAR(100) NOT NULL,
  brand VARCHAR(50) NOT NULL,
  model VARCHAR(80) NOT NULL,
  reg_year INT NOT NULL,
  mileage INT NOT NULL,
  price DECIMAL(10,2) NOT NULL,
  gearbox VARCHAR(20) NOT NULL,
  fuel_type VARCHAR(20) NOT NULL,
  city VARCHAR(30) NOT NULL,
  color VARCHAR(30) NOT NULL,
  description CLOB NOT NULL,
  condition_info VARCHAR(255),
  contact_phone VARCHAR(20),
  status VARCHAR(20) NOT NULL,
  cover_image VARCHAR(255),
  created_at TIMESTAMP,
  updated_at TIMESTAMP
);

CREATE TABLE car_image (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  car_id BIGINT NOT NULL,
  image_url VARCHAR(255) NOT NULL,
  sort_order INT NOT NULL,
  created_at TIMESTAMP
);

CREATE TABLE favorite (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  car_id BIGINT NOT NULL,
  created_at TIMESTAMP
);

CREATE TABLE inquiry_order (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  car_id BIGINT NOT NULL,
  buyer_id BIGINT NOT NULL,
  seller_id BIGINT NOT NULL,
  message VARCHAR(255) NOT NULL,
  status VARCHAR(20) NOT NULL,
  created_at TIMESTAMP,
  updated_at TIMESTAMP
);

CREATE TABLE trade_record (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  car_id BIGINT NOT NULL,
  buyer_id BIGINT NOT NULL,
  seller_id BIGINT NOT NULL,
  deal_price DECIMAL(10,2) NOT NULL,
  deal_time TIMESTAMP NOT NULL,
  status VARCHAR(20) NOT NULL,
  created_at TIMESTAMP,
  updated_at TIMESTAMP
);

CREATE TABLE browse_log (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  car_id BIGINT NOT NULL,
  behavior_type VARCHAR(30) NOT NULL,
  created_at TIMESTAMP
);

CREATE TABLE audit_log (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  car_id BIGINT NOT NULL,
  admin_id BIGINT NOT NULL,
  action VARCHAR(20) NOT NULL,
  comment VARCHAR(255) NOT NULL,
  created_at TIMESTAMP
);

CREATE TABLE price_prediction (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  car_id BIGINT,
  brand VARCHAR(50) NOT NULL,
  model VARCHAR(80) NOT NULL,
  reg_year INT NOT NULL,
  mileage INT NOT NULL,
  predicted_price DECIMAL(10,2) NOT NULL,
  confidence_score DECIMAL(4,2) NOT NULL,
  source VARCHAR(50) NOT NULL,
  created_at TIMESTAMP
);

CREATE TABLE analytics_brand_distribution (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  batch_no VARCHAR(20) NOT NULL,
  brand VARCHAR(50) NOT NULL,
  vehicle_count BIGINT NOT NULL,
  sort_order INT NOT NULL,
  created_at TIMESTAMP
);

CREATE TABLE analytics_price_bucket (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  batch_no VARCHAR(20) NOT NULL,
  bucket_label VARCHAR(30) NOT NULL,
  min_price DECIMAL(12,2) NOT NULL,
  max_price DECIMAL(12,2),
  vehicle_count BIGINT NOT NULL,
  sort_order INT NOT NULL,
  created_at TIMESTAMP
);

CREATE TABLE analytics_year_trend (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  batch_no VARCHAR(20) NOT NULL,
  reg_year INT NOT NULL,
  vehicle_count BIGINT NOT NULL,
  avg_price DECIMAL(12,2) NOT NULL,
  sort_order INT NOT NULL,
  created_at TIMESTAMP
);

CREATE TABLE analytics_mileage_scatter (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  batch_no VARCHAR(20) NOT NULL,
  title VARCHAR(200) NOT NULL,
  brand VARCHAR(50) NOT NULL,
  mileage INT NOT NULL,
  price DECIMAL(12,2) NOT NULL,
  fuel_type INT NOT NULL,
  city VARCHAR(30) NOT NULL,
  sort_order INT NOT NULL,
  created_at TIMESTAMP
);
