INSERT INTO `user` (id, username, password, nickname, phone, email, role, created_at, updated_at) VALUES
(1, 'admin', '$2a$10$y9.2OXxn7uJg1UP0JfCGCOaBlkfZHS8qin.hjulPu4aUbm7YHOk..', 'Admin User', '13800000000', 'admin@example.com', 'ADMIN', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(2, 'seller01', '$2a$10$y9.2OXxn7uJg1UP0JfCGCOaBlkfZHS8qin.hjulPu4aUbm7YHOk..', 'Seller One', '13800000001', 'seller01@example.com', 'USER', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(3, 'buyer01', '$2a$10$y9.2OXxn7uJg1UP0JfCGCOaBlkfZHS8qin.hjulPu4aUbm7YHOk..', 'Buyer One', '13800000002', 'buyer01@example.com', 'USER', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO car (id, seller_id, title, brand, model, reg_year, mileage, price, gearbox, fuel_type, city, color, description, condition_info, contact_phone, status, cover_image, created_at, updated_at) VALUES
(1, 2, '2019 Honda Accord Premium', 'Honda', 'Accord', 2019, 68000, 128000.00, '自动', '汽油', 'Shanghai', 'White', 'Well maintained and available for inspection.', 'No major accidents, inspection supported.', '13800000001', 'ON_SALE', '/uploads/demo-sedan.svg', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(2, 2, '2020 Toyota Camry 2.0G', 'Toyota', 'Camry', 2020, 54000, 145000.00, '自动', '汽油', 'Hangzhou', 'Black', 'Single-owner family car with complete maintenance records.', 'Original paint on most panels.', '13800000001', 'PENDING', '/uploads/demo-business.svg', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO car_image (car_id, image_url, sort_order, created_at) VALUES
(1, '/uploads/demo-sedan.svg', 1, CURRENT_TIMESTAMP),
(2, '/uploads/demo-business.svg', 1, CURRENT_TIMESTAMP);

INSERT INTO price_prediction (brand, model, reg_year, mileage, predicted_price, confidence_score, source, created_at) VALUES
('Honda', 'Accord', 2018, 92000, 112000.00, 0.77, 'spark_mllib', CURRENT_TIMESTAMP),
('Honda', 'Accord', 2019, 68000, 126500.00, 0.82, 'spark_mllib', CURRENT_TIMESTAMP),
('Honda', 'Accord', 2021, 41000, 151800.00, 0.85, 'spark_mllib', CURRENT_TIMESTAMP),
('Honda', 'Civic', 2017, 98000, 89800.00, 0.75, 'spark_mllib', CURRENT_TIMESTAMP),
('Honda', 'Civic', 2020, 52000, 116000.00, 0.81, 'spark_mllib', CURRENT_TIMESTAMP),
('Toyota', 'Camry', 2020, 54000, 143800.00, 0.84, 'spark_mllib', CURRENT_TIMESTAMP);
