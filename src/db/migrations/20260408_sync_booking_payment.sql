USE QuanLySanPickleball;

SET @revenue_before := (
    SELECT COALESCE(SUM(amount - discount), 0)
    FROM ThanhToan
    WHERE status = 'paid'
);

ALTER TABLE ThanhToan
    ADD COLUMN IF NOT EXISTS booking_id INT NULL AFTER user_id;

ALTER TABLE DatSan
    ADD INDEX idx_datsan_status_date (status, date);

ALTER TABLE ThanhToan
    ADD INDEX idx_thanhtoan_status_payment_date (status, payment_date),
    ADD INDEX idx_thanhtoan_user_status (user_id, status);

CREATE TABLE IF NOT EXISTS LichTuan (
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

CREATE TEMPORARY TABLE tmp_booking_payment_candidates AS
SELECT
    tt.id AS thanh_toan_id,
    d.id AS booking_id,
    COUNT(*) OVER (PARTITION BY tt.id) AS payment_matches,
    COUNT(*) OVER (PARTITION BY d.id) AS booking_matches
FROM ThanhToan tt
JOIN DatSan d
    ON d.user_id = tt.user_id
JOIN KhungGio kg
    ON kg.id = d.time_slot_id
WHERE tt.booking_id IS NULL
  AND tt.product LIKE 'Sân %'
  AND (
      tt.product = CONCAT('Sân ', d.court_id, ' - ', d.date)
      OR tt.product = CONCAT('Sân ', d.court_id, ' - ', DATE_FORMAT(d.date, '%d/%m/%Y'))
  )
  AND tt.amount = CAST(120000 * kg.price_multiplier AS UNSIGNED);

UPDATE ThanhToan tt
JOIN tmp_booking_payment_candidates c
    ON c.thanh_toan_id = tt.id
SET tt.booking_id = c.booking_id
WHERE c.payment_matches = 1
  AND c.booking_matches = 1;

DROP TEMPORARY TABLE IF EXISTS tmp_booking_payment_candidates;

DELETE tt_dup
FROM ThanhToan tt_dup
JOIN (
    SELECT booking_id, MIN(id) AS keep_id
    FROM ThanhToan
    WHERE booking_id IS NOT NULL
    GROUP BY booking_id
    HAVING COUNT(*) > 1
) dup
    ON dup.booking_id = tt_dup.booking_id
WHERE tt_dup.id <> dup.keep_id
  AND tt_dup.status = 'pending';

ALTER TABLE ThanhToan
    ADD CONSTRAINT fk_thanhtoan_booking
        FOREIGN KEY (booking_id) REFERENCES DatSan(id) ON DELETE SET NULL,
    ADD UNIQUE KEY uq_thanhtoan_booking_id (booking_id);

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

SET @revenue_after := (
    SELECT COALESCE(SUM(amount - discount), 0)
    FROM ThanhToan
    WHERE status = 'paid'
);

SELECT
    @revenue_before AS revenue_before,
    @revenue_after AS revenue_after,
    (@revenue_after - @revenue_before) AS revenue_diff;

SELECT
    tt.id,
    tt.user_id,
    tt.product,
    tt.amount,
    tt.status,
    tt.payment_date
FROM ThanhToan tt
WHERE tt.booking_id IS NULL
  AND tt.product LIKE 'Sân %'
ORDER BY tt.user_id, tt.id;
