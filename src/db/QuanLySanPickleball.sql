-- ======================================================
-- RESET DATABASE QUANLYSANPICKLEBALL
-- ======================================================
DROP DATABASE IF EXISTS QuanLySanPickleball;
CREATE DATABASE QuanLySanPickleball CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE QuanLySanPickleball;

-- ======================================================
-- BẢNG TAIKHOAN
-- ======================================================
CREATE TABLE TaiKhoan (
    id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) UNIQUE NOT NULL,
    password VARCHAR(255) NOT NULL,
    role ENUM('admin', 'nhanvien', 'guest') NOT NULL DEFAULT 'guest',
    points INT DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ======================================================
-- BẢNG KHUNGGIO
-- ======================================================
CREATE TABLE KhungGio (
    id INT AUTO_INCREMENT PRIMARY KEY,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    price_multiplier DECIMAL(3,2) DEFAULT 1.00,
    is_active BOOLEAN DEFAULT TRUE
);

-- ======================================================
-- BẢNG DATSAN
-- ======================================================
CREATE TABLE DatSan (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    court_id INT NOT NULL,
    time_slot_id INT NOT NULL,
    date DATE NOT NULL,
    status ENUM('pending', 'paid', 'cancelled') DEFAULT 'pending',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES TaiKhoan(id) ON DELETE CASCADE,
    FOREIGN KEY (time_slot_id) REFERENCES KhungGio(id),
    INDEX idx_datsan_status_date (status, date)
);

-- ======================================================
-- BẢNG LỊCH TUẦN
-- ======================================================
CREATE TABLE LichTuan (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    court_id INT NOT NULL,
    time_slot_id INT NOT NULL,
    weekday TINYINT NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES TaiKhoan(id) ON DELETE CASCADE,
    FOREIGN KEY (time_slot_id) REFERENCES KhungGio(id),
    INDEX idx_lichtuan_lookup (weekday, start_date, end_date)
);

-- ======================================================
-- BẢNG THANHTOAN
-- ======================================================
CREATE TABLE ThanhToan (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    booking_id INT NULL,
    product VARCHAR(100) NOT NULL,
    quantity INT NOT NULL DEFAULT 1,
    amount INT NOT NULL,
    discount INT DEFAULT 0,
    points_used INT DEFAULT 0,
    status ENUM('pending', 'paid') DEFAULT 'pending',
    payment_date TIMESTAMP NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES TaiKhoan(id) ON DELETE CASCADE,
    FOREIGN KEY (booking_id) REFERENCES DatSan(id) ON DELETE SET NULL,
    UNIQUE KEY uq_thanhtoan_booking_id (booking_id),
    INDEX idx_thanhtoan_status_payment_date (status, payment_date),
    INDEX idx_thanhtoan_user_status (user_id, status)
);

-- ======================================================
-- BẢNG LICHSU TICH DIEM
-- ======================================================
CREATE TABLE LichSuTichDiem (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    points_earned INT NOT NULL,
    total_amount INT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES TaiKhoan(id) ON DELETE CASCADE
);

-- ======================================================
-- THÊM KHUNG GIỜ
-- ======================================================
INSERT INTO KhungGio (start_time, end_time, price_multiplier) VALUES
('06:00:00', '07:00:00', 1.00),
('07:00:00', '08:00:00', 1.00),
('08:00:00', '09:00:00', 1.00),
('09:00:00', '10:00:00', 1.00),
('10:00:00', '11:00:00', 1.00),
('14:00:00', '15:00:00', 1.00),
('15:00:00', '16:00:00', 1.00),
('16:00:00', '17:00:00', 1.00),
('17:00:00', '18:00:00', 1.00),
('18:00:00', '19:00:00', 1.20),
('19:00:00', '20:00:00', 1.20),
('20:00:00', '21:00:00', 1.20),
('21:00:00', '22:00:00', 1.20);

-- ======================================================
-- TÀI KHOẢN MẶC ĐỊNH
-- ======================================================
INSERT INTO TaiKhoan (username, password, role) VALUES
('admin', '8c6976e5b5410415bde908bd4dee15dfb167a9c873fc4bb8a81f6f2ab448a918', 'admin'),
('nhanvien1', '8c6976e5b5410415bde908bd4dee15dfb167a9c873fc4bb8a81f6f2ab448a918', 'nhanvien');

-- ======================================================
-- TẠO 30 KHÁCH HÀNG GUEST
-- ======================================================
INSERT INTO TaiKhoan (username, password, role, points, created_at)
SELECT
    CONCAT('khach', seq),
    SHA2(CONCAT('pass', seq), 256),
    'guest',
    0,
    DATE_SUB(NOW(), INTERVAL FLOOR(RAND() * 730) DAY)
FROM (
    SELECT @row := @row + 1 AS seq
    FROM (SELECT 1 UNION SELECT 2 UNION SELECT 3 UNION SELECT 4 UNION SELECT 5) t1,
         (SELECT 1 UNION SELECT 2 UNION SELECT 3 UNION SELECT 4 UNION SELECT 5) t2,
         (SELECT @row := 0) r
    LIMIT 30
) t;

-- ======================================================
-- TẠO 500 ĐƠN ĐẶT SÂN
-- ======================================================
INSERT INTO DatSan (user_id, court_id, time_slot_id, date, status, created_at)
SELECT
    tk.id,
    FLOOR(1 + RAND() * 4),
    FLOOR(1 + RAND() * 13),
    DATE_ADD('2024-01-01', INTERVAL FLOOR(RAND() * 1095) DAY),
    IF(RAND() > 0.2, 'paid', 'pending'),
    DATE_ADD('2024-01-01', INTERVAL FLOOR(RAND() * 1095) DAY)
FROM TaiKhoan tk
CROSS JOIN (SELECT 1 UNION SELECT 2 UNION SELECT 3 UNION SELECT 4 UNION SELECT 5) t1
CROSS JOIN (SELECT 1 UNION SELECT 2 UNION SELECT 3 UNION SELECT 4 UNION SELECT 5) t2
CROSS JOIN (SELECT 1 UNION SELECT 2 UNION SELECT 3 UNION SELECT 4 UNION SELECT 5) t3
CROSS JOIN (SELECT 1 UNION SELECT 2) t4
WHERE tk.role = 'guest'
LIMIT 500;

-- ======================================================
-- TẠO THANH TOÁN CHO TỪNG ĐƠN SÂN
-- ======================================================
INSERT INTO ThanhToan (user_id, booking_id, product, quantity, amount, discount, points_used, status, payment_date, created_at)
SELECT
    d.user_id,
    d.id,
    CONCAT('Sân ', d.court_id, ' - ', d.date),
    1,
    CAST(120000 * kg.price_multiplier AS UNSIGNED),
    0,
    0,
    d.status,
    CASE WHEN d.status = 'paid' THEN TIMESTAMP(d.date, kg.start_time) ELSE NULL END,
    d.created_at
FROM DatSan d
JOIN KhungGio kg ON d.time_slot_id = kg.id;

-- ======================================================
-- TẠO 1000 GIAO DỊCH DỊCH VỤ ĐÃ THANH TOÁN
-- ======================================================
INSERT INTO ThanhToan (user_id, booking_id, product, quantity, amount, discount, points_used, status, payment_date, created_at)
SELECT
    random_data.user_id,
    NULL,
    random_data.product_name,
    random_data.quantity,
    random_data.price * random_data.quantity,
    0,
    0,
    'paid',
    random_data.payment_date,
    random_data.payment_date
FROM (
    SELECT
        tk.id AS user_id,
        CASE FLOOR(RAND() * 7)
            WHEN 0 THEN 'RedBull'
            WHEN 1 THEN 'Revive'
            WHEN 2 THEN 'Pocari'
            WHEN 3 THEN 'Sting'
            WHEN 4 THEN 'Nước suối'
            WHEN 5 THEN 'Vợt Pickleball'
            ELSE 'Bóng Pickleball'
        END AS product_name,
        FLOOR(1 + RAND() * 5) AS quantity,
        CASE FLOOR(RAND() * 7)
            WHEN 0 THEN 15000
            WHEN 1 THEN 12000
            WHEN 2 THEN 13000
            WHEN 3 THEN 10000
            WHEN 4 THEN 8000
            WHEN 5 THEN 60000
            ELSE 30000
        END AS price,
        TIMESTAMP(DATE_ADD('2024-01-01', INTERVAL FLOOR(RAND() * 1095) DAY), MAKETIME(FLOOR(RAND() * 14) + 8, 0, 0)) AS payment_date
    FROM TaiKhoan tk
    CROSS JOIN (SELECT 1 UNION SELECT 2 UNION SELECT 3 UNION SELECT 4 UNION SELECT 5) t1
    CROSS JOIN (SELECT 1 UNION SELECT 2 UNION SELECT 3 UNION SELECT 4) t2
    WHERE tk.role = 'guest'
    LIMIT 1000
) AS random_data;

-- ======================================================
-- TẠO 200 GIAO DỊCH DỊCH VỤ CHỜ THANH TOÁN
-- ======================================================
INSERT INTO ThanhToan (user_id, booking_id, product, quantity, amount, discount, points_used, status, payment_date, created_at)
SELECT
    pending_data.user_id,
    NULL,
    pending_data.product_name,
    pending_data.quantity,
    pending_data.price * pending_data.quantity,
    0,
    0,
    'pending',
    NULL,
    NOW()
FROM (
    SELECT
        tk.id AS user_id,
        CASE FLOOR(RAND() * 5)
            WHEN 0 THEN 'RedBull'
            WHEN 1 THEN 'Revive'
            WHEN 2 THEN 'Vợt Pickleball'
            WHEN 3 THEN 'Bóng Pickleball'
            ELSE 'Nước suối'
        END AS product_name,
        FLOOR(1 + RAND() * 3) AS quantity,
        CASE FLOOR(RAND() * 5)
            WHEN 0 THEN 15000
            WHEN 1 THEN 12000
            WHEN 2 THEN 60000
            WHEN 3 THEN 30000
            ELSE 8000
        END AS price
    FROM TaiKhoan tk
    CROSS JOIN (SELECT 1 UNION SELECT 2 UNION SELECT 3) t1
    WHERE tk.role = 'guest'
    LIMIT 200
) AS pending_data;

-- ======================================================
-- TRIGGER TỰ ĐỘNG CỘNG ĐIỂM
-- ======================================================
DROP TRIGGER IF EXISTS after_payment_update_points;
DELIMITER //
CREATE TRIGGER after_payment_update_points
AFTER UPDATE ON ThanhToan
FOR EACH ROW
BEGIN
    DECLARE points_earned INT;
    DECLARE actual_amount INT;

    IF NEW.status = 'paid' AND OLD.status <> 'paid' THEN
        SET actual_amount = NEW.amount - NEW.discount;
        IF actual_amount < 0 THEN
            SET actual_amount = 0;
        END IF;

        SET points_earned = FLOOR(actual_amount / 100000) * 20;
        IF points_earned > 0 THEN
            UPDATE TaiKhoan
            SET points = points + points_earned
            WHERE id = NEW.user_id;

            INSERT INTO LichSuTichDiem (user_id, points_earned, total_amount, created_at)
            VALUES (NEW.user_id, points_earned, actual_amount, COALESCE(NEW.payment_date, NOW()));
        END IF;
    END IF;
END//
DELIMITER ;

-- ======================================================
-- ĐỒNG BỘ ĐIỂM VÀ LỊCH SỬ CHO DỮ LIỆU SEED ĐÃ PAID
-- ======================================================
UPDATE TaiKhoan tk
SET points = (
    SELECT COALESCE(SUM(FLOOR((tt.amount - tt.discount) / 100000) * 20), 0)
    FROM ThanhToan tt
    WHERE tt.user_id = tk.id AND tt.status = 'paid'
);

INSERT IGNORE INTO LichSuTichDiem (user_id, points_earned, total_amount, created_at)
SELECT
    tt.user_id,
    FLOOR((tt.amount - tt.discount) / 100000) * 20,
    tt.amount - tt.discount,
    tt.payment_date
FROM ThanhToan tt
WHERE tt.status = 'paid'
  AND FLOOR((tt.amount - tt.discount) / 100000) * 20 > 0
  AND NOT EXISTS (
      SELECT 1
      FROM LichSuTichDiem ls
      WHERE ls.user_id = tt.user_id
        AND ls.total_amount = (tt.amount - tt.discount)
        AND ls.created_at = tt.payment_date
  );

-- ======================================================
-- KIỂM TRA DỮ LIỆU
-- ======================================================
SELECT 'Khách guest' AS loai, COUNT(*) AS sl FROM TaiKhoan WHERE role = 'guest'
UNION ALL
SELECT 'Đơn sân paid', COUNT(*) FROM DatSan WHERE status = 'paid'
UNION ALL
SELECT 'Giao dịch paid', COUNT(*) FROM ThanhToan WHERE status = 'paid'
UNION ALL
SELECT 'Giao dịch pending', COUNT(*) FROM ThanhToan WHERE status = 'pending'
UNION ALL
SELECT 'Thanh toán sân đã liên kết', COUNT(*) FROM ThanhToan WHERE booking_id IS NOT NULL;
