SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS used_car_trade
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE used_car_trade;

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
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT 'User primary key',
  username VARCHAR(50) NOT NULL COMMENT 'Login username',
  password VARCHAR(255) NOT NULL COMMENT 'BCrypt password hash',
  nickname VARCHAR(50) NOT NULL COMMENT 'Display name',
  phone VARCHAR(20) NOT NULL COMMENT 'Phone number',
  email VARCHAR(100) DEFAULT NULL COMMENT 'Email address',
  role VARCHAR(20) NOT NULL COMMENT 'Role: ADMIN or USER',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Creation time',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Update time',
  UNIQUE KEY uk_user_username (username),
  KEY idx_user_email (email),
  KEY idx_user_role (role)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='System users';

CREATE TABLE car (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT 'Car primary key',
  seller_id BIGINT NOT NULL COMMENT 'Seller user id',
  title VARCHAR(100) NOT NULL COMMENT 'Listing title',
  brand VARCHAR(50) NOT NULL COMMENT 'Brand',
  model VARCHAR(80) NOT NULL COMMENT 'Model',
  reg_year INT NOT NULL COMMENT 'Registration year',
  mileage INT NOT NULL COMMENT 'Mileage in kilometers',
  price DECIMAL(10,2) NOT NULL COMMENT 'Listing price',
  gearbox VARCHAR(20) NOT NULL COMMENT 'Gearbox type',
  fuel_type VARCHAR(20) NOT NULL COMMENT 'Fuel type',
  city VARCHAR(30) NOT NULL COMMENT 'City',
  color VARCHAR(30) NOT NULL COMMENT 'Color',
  description TEXT NOT NULL COMMENT 'Car description',
  condition_info VARCHAR(255) DEFAULT NULL COMMENT 'Condition summary',
  contact_phone VARCHAR(20) DEFAULT NULL COMMENT 'Seller contact phone',
  status VARCHAR(20) NOT NULL COMMENT 'Status: PENDING, ON_SALE, OFF_SHELF, SOLD, REJECTED',
  cover_image VARCHAR(255) DEFAULT NULL COMMENT 'Cover image path',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Creation time',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Update time',
  KEY idx_car_seller_id (seller_id),
  KEY idx_car_brand_model (brand, model),
  KEY idx_car_status_created_at (status, created_at),
  CONSTRAINT fk_car_seller_id FOREIGN KEY (seller_id) REFERENCES `user` (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Car listings';

CREATE TABLE car_image (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT 'Image primary key',
  car_id BIGINT NOT NULL COMMENT 'Car id',
  image_url VARCHAR(255) NOT NULL COMMENT 'Image url',
  sort_order INT NOT NULL COMMENT 'Display order',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Creation time',
  UNIQUE KEY uk_car_image_car_id_sort_order (car_id, sort_order),
  KEY idx_car_image_car_id (car_id),
  CONSTRAINT fk_car_image_car_id FOREIGN KEY (car_id) REFERENCES car (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Car images';

CREATE TABLE favorite (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT 'Favorite primary key',
  user_id BIGINT NOT NULL COMMENT 'User id',
  car_id BIGINT NOT NULL COMMENT 'Car id',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Creation time',
  UNIQUE KEY uk_favorite_user_id_car_id (user_id, car_id),
  KEY idx_favorite_car_id (car_id),
  CONSTRAINT fk_favorite_user_id FOREIGN KEY (user_id) REFERENCES `user` (id) ON DELETE CASCADE,
  CONSTRAINT fk_favorite_car_id FOREIGN KEY (car_id) REFERENCES car (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Favorite cars';

CREATE TABLE inquiry_order (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT 'Inquiry primary key',
  car_id BIGINT NOT NULL COMMENT 'Car id',
  buyer_id BIGINT NOT NULL COMMENT 'Buyer id',
  seller_id BIGINT NOT NULL COMMENT 'Seller id',
  message VARCHAR(255) NOT NULL COMMENT 'Inquiry message',
  status VARCHAR(20) NOT NULL COMMENT 'Status: INIT, CONTACTED, CLOSED',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Creation time',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Update time',
  KEY idx_inquiry_order_car_id (car_id),
  KEY idx_inquiry_order_buyer_id (buyer_id),
  KEY idx_inquiry_order_seller_id (seller_id),
  KEY idx_inquiry_order_status (status),
  CONSTRAINT fk_inquiry_order_car_id FOREIGN KEY (car_id) REFERENCES car (id) ON DELETE CASCADE,
  CONSTRAINT fk_inquiry_order_buyer_id FOREIGN KEY (buyer_id) REFERENCES `user` (id),
  CONSTRAINT fk_inquiry_order_seller_id FOREIGN KEY (seller_id) REFERENCES `user` (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Inquiry orders';

CREATE TABLE trade_record (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT 'Trade record primary key',
  car_id BIGINT NOT NULL COMMENT 'Car id',
  buyer_id BIGINT NOT NULL COMMENT 'Buyer id',
  seller_id BIGINT NOT NULL COMMENT 'Seller id',
  deal_price DECIMAL(10,2) NOT NULL COMMENT 'Deal price',
  deal_time DATETIME NOT NULL COMMENT 'Deal time',
  status VARCHAR(20) NOT NULL COMMENT 'Trade status',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Creation time',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Update time',
  KEY idx_trade_record_car_id (car_id),
  KEY idx_trade_record_buyer_id (buyer_id),
  KEY idx_trade_record_seller_id (seller_id),
  KEY idx_trade_record_deal_time (deal_time),
  CONSTRAINT fk_trade_record_car_id FOREIGN KEY (car_id) REFERENCES car (id),
  CONSTRAINT fk_trade_record_buyer_id FOREIGN KEY (buyer_id) REFERENCES `user` (id),
  CONSTRAINT fk_trade_record_seller_id FOREIGN KEY (seller_id) REFERENCES `user` (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Trade records';

CREATE TABLE browse_log (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT 'Browse log primary key',
  user_id BIGINT NOT NULL COMMENT 'User id',
  car_id BIGINT NOT NULL COMMENT 'Car id',
  behavior_type VARCHAR(30) NOT NULL COMMENT 'Behavior type',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Creation time',
  KEY idx_browse_log_user_id (user_id),
  KEY idx_browse_log_car_id (car_id),
  KEY idx_browse_log_behavior_type_created_at (behavior_type, created_at),
  CONSTRAINT fk_browse_log_user_id FOREIGN KEY (user_id) REFERENCES `user` (id) ON DELETE CASCADE,
  CONSTRAINT fk_browse_log_car_id FOREIGN KEY (car_id) REFERENCES car (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Browse logs';

CREATE TABLE audit_log (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT 'Audit log primary key',
  car_id BIGINT NOT NULL COMMENT 'Car id',
  admin_id BIGINT NOT NULL COMMENT 'Admin id',
  action VARCHAR(20) NOT NULL COMMENT 'Action',
  comment VARCHAR(255) NOT NULL COMMENT 'Audit comment',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Creation time',
  KEY idx_audit_log_car_id (car_id),
  KEY idx_audit_log_admin_id (admin_id),
  KEY idx_audit_log_action_created_at (action, created_at),
  CONSTRAINT fk_audit_log_car_id FOREIGN KEY (car_id) REFERENCES car (id) ON DELETE CASCADE,
  CONSTRAINT fk_audit_log_admin_id FOREIGN KEY (admin_id) REFERENCES `user` (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Audit logs';

CREATE TABLE price_prediction (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT 'Prediction primary key',
  car_id BIGINT DEFAULT NULL COMMENT 'Car id',
  brand VARCHAR(50) NOT NULL COMMENT 'Brand',
  model VARCHAR(80) NOT NULL COMMENT 'Model',
  reg_year INT NOT NULL COMMENT 'Registration year',
  mileage INT NOT NULL COMMENT 'Mileage',
  predicted_price DECIMAL(10,2) NOT NULL COMMENT 'Predicted price',
  confidence_score DECIMAL(4,2) NOT NULL COMMENT 'Confidence score',
  source VARCHAR(50) NOT NULL COMMENT 'Prediction source',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Creation time',
  KEY idx_price_prediction_car_id (car_id),
  KEY idx_price_prediction_brand_model (brand, model),
  KEY idx_price_prediction_source_created_at (source, created_at),
  CONSTRAINT fk_price_prediction_car_id FOREIGN KEY (car_id) REFERENCES car (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Price predictions';

CREATE TABLE analytics_brand_distribution (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT 'Brand distribution primary key',
  batch_no VARCHAR(20) NOT NULL COMMENT 'Analytics batch number',
  brand VARCHAR(50) NOT NULL COMMENT 'Brand name',
  vehicle_count BIGINT NOT NULL COMMENT 'Vehicle count',
  sort_order INT NOT NULL COMMENT 'Display order',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Creation time',
  KEY idx_analytics_brand_batch (batch_no),
  KEY idx_analytics_brand_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Brand distribution analytics';

CREATE TABLE analytics_price_bucket (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT 'Price bucket primary key',
  batch_no VARCHAR(20) NOT NULL COMMENT 'Analytics batch number',
  bucket_label VARCHAR(30) NOT NULL COMMENT 'Bucket label',
  min_price DECIMAL(12,2) NOT NULL COMMENT 'Minimum price',
  max_price DECIMAL(12,2) DEFAULT NULL COMMENT 'Maximum price',
  vehicle_count BIGINT NOT NULL COMMENT 'Vehicle count',
  sort_order INT NOT NULL COMMENT 'Display order',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Creation time',
  KEY idx_analytics_price_batch (batch_no),
  KEY idx_analytics_price_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Price bucket analytics';

CREATE TABLE analytics_year_trend (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT 'Year trend primary key',
  batch_no VARCHAR(20) NOT NULL COMMENT 'Analytics batch number',
  reg_year INT NOT NULL COMMENT 'Registration year',
  vehicle_count BIGINT NOT NULL COMMENT 'Vehicle count',
  avg_price DECIMAL(12,2) NOT NULL COMMENT 'Average price',
  sort_order INT NOT NULL COMMENT 'Display order',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Creation time',
  KEY idx_analytics_year_batch (batch_no),
  KEY idx_analytics_year_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Year trend analytics';

CREATE TABLE analytics_mileage_scatter (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT 'Mileage scatter primary key',
  batch_no VARCHAR(20) NOT NULL COMMENT 'Analytics batch number',
  title VARCHAR(200) NOT NULL COMMENT 'Vehicle title',
  brand VARCHAR(50) NOT NULL COMMENT 'Brand name',
  mileage INT NOT NULL COMMENT 'Mileage in kilometers',
  price DECIMAL(12,2) NOT NULL COMMENT 'Vehicle price',
  fuel_type INT NOT NULL COMMENT 'Fuel type code',
  city VARCHAR(30) NOT NULL COMMENT 'City',
  sort_order INT NOT NULL COMMENT 'Display order',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Creation time',
  KEY idx_analytics_scatter_batch (batch_no),
  KEY idx_analytics_scatter_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Mileage scatter analytics';

INSERT INTO `user` (id, username, password, nickname, phone, email, role, created_at, updated_at) VALUES
(1, 'admin', '$2a$10$y9.2OXxn7uJg1UP0JfCGCOaBlkfZHS8qin.hjulPu4aUbm7YHOk..', '系统管理员', '13800000000', 'admin@example.com', 'ADMIN', NOW(), NOW()),
(2, 'seller01', '$2a$10$y9.2OXxn7uJg1UP0JfCGCOaBlkfZHS8qin.hjulPu4aUbm7YHOk..', '阿程车行', '13800000001', 'seller01@example.com', 'USER', NOW(), NOW()),
(3, 'seller02', '$2a$10$y9.2OXxn7uJg1UP0JfCGCOaBlkfZHS8qin.hjulPu4aUbm7YHOk..', '沪上名车', '13800000002', 'seller02@example.com', 'USER', NOW(), NOW()),
(4, 'buyer01', '$2a$10$y9.2OXxn7uJg1UP0JfCGCOaBlkfZHS8qin.hjulPu4aUbm7YHOk..', '小周', '13800000003', 'buyer01@example.com', 'USER', NOW(), NOW()),
(5, 'buyer02', '$2a$10$y9.2OXxn7uJg1UP0JfCGCOaBlkfZHS8qin.hjulPu4aUbm7YHOk..', '林同学', '13800000004', 'buyer02@example.com', 'USER', NOW(), NOW()),
(6, 'seller03', '$2a$10$y9.2OXxn7uJg1UP0JfCGCOaBlkfZHS8qin.hjulPu4aUbm7YHOk..', '江城严选', '13800000005', 'seller03@example.com', 'USER', NOW(), NOW());

INSERT INTO car (id, seller_id, title, brand, model, reg_year, mileage, price, gearbox, fuel_type, city, color, description, condition_info, contact_phone, status, cover_image, created_at, updated_at) VALUES
(1, 2, '2019 本田雅阁 260TURBO 豪华版', '本田', '雅阁', 2019, 68000, 128000.00, '自动', '汽油', '上海', '白色', '全程 4S 店保养，车况透明，适合家用通勤。', '无重大事故，支持第三方检测。', '13800000001', 'ON_SALE', '/uploads/seed-cars/honda-accord-sedan/01-EsVrwFuIZNI-a-beige-sedan-parked-against-a-green-hedge.jpg', NOW(), NOW()),
(2, 2, '2020 丰田凯美瑞 2.0G 豪华版', '丰田', '凯美瑞', 2020, 54000, 145000.00, '自动', '汽油', '杭州', '黑色', '单手家用车，维保记录完整，车况稳定。', '原版原漆面较多，家用代步优选。', '13800000001', 'ON_SALE', '/uploads/seed-cars/toyota-camry-sedan/01-97PU3_2nRK0-a-black-and-white-photo-of-a-car-parked-in-a-par.jpg', NOW(), NOW()),
(3, 2, '2018 大众迈腾 330TSI DSG', '大众', '迈腾', 2018, 82000, 118000.00, '自动', '汽油', '南京', '灰色', '底盘扎实，空间宽敞，兼顾商务与家用。', '支持验车，发动机工况正常。', '13800000001', 'ON_SALE', '/uploads/seed-cars/volkswagen-passat-sedan/01-J-BX8WmkSVo-dark-blue-cars-rear-with-passat-emblem.jpg', NOW(), NOW()),
(4, 3, '2021 比亚迪秦PLUS DM-i 55KM', '比亚迪', '秦PLUS', 2021, 36000, 98000.00, '自动', '混动', '苏州', '蓝色', '省油通勤利器，电池状态良好，适合城市代步。', '电池健康度良好，保养记录完整。', '13800000002', 'ON_SALE', '/uploads/seed-cars/byd-qin-plus-electric-sedan/01-CPTtfc2pfcs-a-close-up-of-the-front-of-a-blue-and-white-car.jpg', NOW(), NOW()),
(5, 3, '2022 特斯拉 Model 3 后驱版', '特斯拉', 'Model 3', 2022, 42000, 189000.00, '自动', '纯电', '上海', '白色', '辅助驾驶功能齐全，日常通勤与短途出游都很合适。', '三电系统正常，支持官方检测。', '13800000002', 'ON_SALE', '/uploads/seed-cars/tesla-model-3/01-hNaAwdHDcdI-a-white-car-parked-in-front-of-a-graffiti-covere.jpg', NOW(), NOW()),
(6, 3, '2017 宝马3系 320Li 时尚型', '宝马', '3系', 2017, 93000, 132000.00, '自动', '汽油', '宁波', '黑色', '操控扎实，驾驶质感突出，适合年轻用户。', '内饰整洁，底盘无异响。', '13800000002', 'ON_SALE', '/uploads/seed-cars/bmw-3-series-sedan/01--KL2LpQzlog-a-couple-of-cars-parked-next-to-each-other.jpg', NOW(), NOW()),
(7, 6, '2019 奥迪A4L 40 TFSI 时尚型', '奥迪', 'A4L', 2019, 71000, 168000.00, '自动', '汽油', '无锡', '灰色', '内饰干净，动力平顺，家用和商务都合适。', '维保正常，支持上架前复检。', '13800000005', 'ON_SALE', '/uploads/seed-cars/audi-a4-sedan/01-38VALJeTSiQ-dark-sedan-with-custom-wheels-at-gas-station.jpg', NOW(), NOW()),
(8, 6, '2018 别克GL8 ES 28T 豪华型', '别克', 'GL8', 2018, 106000, 156000.00, '自动', '汽油', '合肥', '香槟色', '七座商务家用兼顾，空间表现出色。', '变速箱平顺，适合接待和多人出行。', '13800000005', 'ON_SALE', '/uploads/seed-cars/buick-gl8-minivan/01-um4EcPVl9EM-a-close-up-of-the-front-end-of-a-classic-car.jpg', NOW(), NOW()),
(9, 6, '2020 吉利星越L 2.0T 两驱豪华型', '吉利', '星越L', 2020, 47000, 112000.00, '自动', '汽油', '武汉', '墨绿色', '智能配置丰富，空间宽裕，适合家庭出行。', '支持试驾，车机功能正常。', '13800000005', 'ON_SALE', '/uploads/seed-cars/geely-xingyue-l-suv/01-8kcsgLDAETg-hyundai-palisade-standing-on-the-road-in-the-sun.jpg', NOW(), NOW()),
(10, 2, '2019 奔驰C260L 运动版', '奔驰', 'C级', 2019, 69000, 198000.00, '自动', '汽油', '成都', '黑色', '品牌辨识度高，车身姿态漂亮，适合城市通勤。', '底盘工整，外观件无明显损伤。', '13800000001', 'ON_SALE', '/uploads/seed-cars/mercedes-c-class-sedan/01-CQLcWInyV18-black-mercedes-c-class-driving-on-highway-at-sun.jpg', NOW(), NOW()),
(11, 2, '2020 红旗H5 1.8T 智联御动版', '红旗', 'H5', 2020, 61000, 109000.00, '自动', '汽油', '郑州', '黑色', '配置丰富，商务风格明显，当前等待管理员审核。', '资料齐全，待审核上架。', '13800000001', 'PENDING', '/uploads/seed-cars/hongqi-h5-sedan/01-bg9L4-NRczo-hongqi-e-hs9-electric.jpg', NOW(), NOW()),
(12, 3, '2021 小鹏P7 后驱智享版', '小鹏', 'P7', 2021, 35000, 169000.00, '自动', '纯电', '深圳', '银色', '智能座舱完整，续航稳定，已完成成交。', '三电状态正常，近期已成交。', '13800000002', 'SOLD', '/uploads/seed-cars/xpeng-p7-electric-sedan/01-tpNYDmEeY4w-future-ev-car-concept.jpg', NOW(), NOW());

INSERT INTO car_image (car_id, image_url, sort_order, created_at) VALUES
(1, '/uploads/seed-cars/honda-accord-sedan/01-EsVrwFuIZNI-a-beige-sedan-parked-against-a-green-hedge.jpg', 1, NOW()),
(2, '/uploads/seed-cars/toyota-camry-sedan/01-97PU3_2nRK0-a-black-and-white-photo-of-a-car-parked-in-a-par.jpg', 1, NOW()),
(3, '/uploads/seed-cars/volkswagen-passat-sedan/01-J-BX8WmkSVo-dark-blue-cars-rear-with-passat-emblem.jpg', 1, NOW()),
(4, '/uploads/seed-cars/byd-qin-plus-electric-sedan/01-CPTtfc2pfcs-a-close-up-of-the-front-of-a-blue-and-white-car.jpg', 1, NOW()),
(5, '/uploads/seed-cars/tesla-model-3/01-hNaAwdHDcdI-a-white-car-parked-in-front-of-a-graffiti-covere.jpg', 1, NOW()),
(6, '/uploads/seed-cars/bmw-3-series-sedan/01--KL2LpQzlog-a-couple-of-cars-parked-next-to-each-other.jpg', 1, NOW()),
(7, '/uploads/seed-cars/audi-a4-sedan/01-38VALJeTSiQ-dark-sedan-with-custom-wheels-at-gas-station.jpg', 1, NOW()),
(8, '/uploads/seed-cars/buick-gl8-minivan/01-um4EcPVl9EM-a-close-up-of-the-front-end-of-a-classic-car.jpg', 1, NOW()),
(9, '/uploads/seed-cars/geely-xingyue-l-suv/01-8kcsgLDAETg-hyundai-palisade-standing-on-the-road-in-the-sun.jpg', 1, NOW()),
(10, '/uploads/seed-cars/mercedes-c-class-sedan/01-CQLcWInyV18-black-mercedes-c-class-driving-on-highway-at-sun.jpg', 1, NOW()),
(11, '/uploads/seed-cars/hongqi-h5-sedan/01-bg9L4-NRczo-hongqi-e-hs9-electric.jpg', 1, NOW()),
(12, '/uploads/seed-cars/xpeng-p7-electric-sedan/01-tpNYDmEeY4w-future-ev-car-concept.jpg', 1, NOW());

INSERT INTO favorite (user_id, car_id, created_at) VALUES
(4, 1, NOW()),
(4, 5, NOW()),
(5, 2, NOW()),
(5, 9, NOW());

INSERT INTO inquiry_order (car_id, buyer_id, seller_id, message, status, created_at, updated_at) VALUES
(1, 4, 2, '这台雅阁支持本周末预约看车吗？', 'INIT', NOW(), NOW()),
(5, 5, 3, '想了解一下电池健康度和最近一次保养时间。', 'CONTACTED', NOW(), NOW()),
(9, 4, 6, '请问星越L是否支持第三方检测？', 'CLOSED', NOW(), NOW());

INSERT INTO trade_record (id, car_id, buyer_id, seller_id, deal_price, deal_time, status, created_at, updated_at) VALUES
(1, 12, 4, 3, 166000.00, NOW(), 'SUCCESS', NOW(), NOW());

INSERT INTO browse_log (user_id, car_id, behavior_type, created_at) VALUES
(4, 1, 'DETAIL', NOW()),
(4, 1, 'FAVORITE', NOW()),
(4, 5, 'DETAIL', NOW()),
(5, 2, 'DETAIL', NOW()),
(5, 9, 'DETAIL', NOW()),
(5, 9, 'FAVORITE', NOW());

INSERT INTO audit_log (car_id, admin_id, action, comment, created_at) VALUES
(11, 1, 'PENDING', '资料完整，等待人工终审。', NOW());

INSERT INTO price_prediction (car_id, brand, model, reg_year, mileage, predicted_price, confidence_score, source, created_at) VALUES
(1, '本田', '雅阁', 2019, 68000, 126500.00, 0.82, 'spark_mllib', NOW()),
(2, '丰田', '凯美瑞', 2020, 54000, 143800.00, 0.84, 'spark_mllib', NOW()),
(4, '比亚迪', '秦PLUS', 2021, 36000, 100200.00, 0.79, 'spark_mllib', NOW()),
(5, '特斯拉', 'Model 3', 2022, 42000, 186500.00, 0.86, 'spark_mllib', NOW()),
(6, '宝马', '3系', 2017, 93000, 130500.00, 0.78, 'spark_mllib', NOW()),
(7, '奥迪', 'A4L', 2019, 71000, 166800.00, 0.80, 'spark_mllib', NOW()),
(9, '吉利', '星越L', 2020, 47000, 114000.00, 0.77, 'spark_mllib', NOW()),
(10, '奔驰', 'C级', 2019, 69000, 195000.00, 0.78, 'spark_mllib', NOW());
