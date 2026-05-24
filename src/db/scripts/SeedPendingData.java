package db.scripts;

import model.BookingModel;
import model.DatabaseConnection;
import model.ThanhToanModel;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class SeedPendingData {

    private static final String[] SERVICE_PRODUCTS = {
            "RedBull", "Revive", "Pocari", "Sting", "Nước suối",
            "Vợt Pickleball", "RedBull", "Revive", "Nước suối", "Vợt Pickleball"
    };

    private static final int[] SERVICE_QUANTITIES = {
            2, 3, 1, 2, 4,
            1, 2, 1, 3, 1
    };

    public static void main(String[] args) throws Exception {
        ensureSchema();
        List<Integer> userIds = getGuestUserIds(5);
        if (userIds.size() < 5) {
            throw new IllegalStateException("Can it nhat 5 tai khoan guest de tao du lieu pending.");
        }

        int createdBookings = createPendingBookings(userIds);
        int createdServices = createPendingServices(userIds);

        System.out.println("Created pending bookings: " + createdBookings);
        System.out.println("Created pending service rows: " + createdServices);
    }

    private static void ensureSchema() throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             Statement st = conn.createStatement()) {
            if (!columnExists(conn, "ThanhToan", "booking_id")) {
                st.executeUpdate("ALTER TABLE ThanhToan ADD COLUMN booking_id INT NULL AFTER user_id");
            }
            if (!tableExists(conn, "LichTuan")) {
                st.executeUpdate("""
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
                            FOREIGN KEY (time_slot_id) REFERENCES KhungGio(id)
                        )
                        """);
            }
            createIndexIfMissing(conn, st, "DatSan", "idx_datsan_status_date",
                    "CREATE INDEX idx_datsan_status_date ON DatSan(status, date)");
            createIndexIfMissing(conn, st, "ThanhToan", "idx_thanhtoan_status_payment_date",
                    "CREATE INDEX idx_thanhtoan_status_payment_date ON ThanhToan(status, payment_date)");
            createIndexIfMissing(conn, st, "ThanhToan", "idx_thanhtoan_user_status",
                    "CREATE INDEX idx_thanhtoan_user_status ON ThanhToan(user_id, status)");

            backfillBookingIds(conn);
        }
    }

    private static List<Integer> getGuestUserIds(int limit) throws SQLException {
        String sql = "SELECT id FROM TaiKhoan WHERE role = 'guest' ORDER BY id LIMIT ?";
        List<Integer> ids = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getInt("id"));
                }
            }
        }
        return ids;
    }

    private static int createPendingBookings(List<Integer> userIds) {
        int created = 0;
        LocalDate baseDate = LocalDate.now().plusDays(14);
        for (int i = 0; i < userIds.size(); i++) {
            int userId = userIds.get(i);
            int courtId = i + 1;
            int timeSlotId = i + 1;
            LocalDate bookingDate = baseDate.plusDays(i);
            boolean ok = BookingModel.bookCourt(userId, courtId, timeSlotId, Date.valueOf(bookingDate));
            if (!ok) {
                throw new IllegalStateException(
                        "Khong tao duoc booking pending cho user " + userId + " ngay " + bookingDate
                );
            }
            created++;
        }
        return created;
    }

    private static int createPendingServices(List<Integer> userIds) {
        int created = 0;
        for (int userIndex = 0; userIndex < userIds.size(); userIndex++) {
            int userId = userIds.get(userIndex);
            for (int itemIndex = 0; itemIndex < SERVICE_PRODUCTS.length; itemIndex++) {
                String product = SERVICE_PRODUCTS[(itemIndex + userIndex) % SERVICE_PRODUCTS.length];
                int quantity = SERVICE_QUANTITIES[itemIndex];
                int total = getUnitPrice(product) * quantity;
                boolean ok = ThanhToanModel.addToCart(userId, product, quantity, total);
                if (!ok) {
                    throw new IllegalStateException(
                            "Khong tao duoc dong pending cho user " + userId + " san pham " + product
                    );
                }
                created++;
            }
        }
        return created;
    }

    private static boolean tableExists(Connection conn, String tableName) throws SQLException {
        String sql = """
                SELECT COUNT(*)
                FROM information_schema.tables
                WHERE table_schema = DATABASE() AND table_name = ?
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tableName);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        }
    }

    private static boolean columnExists(Connection conn, String tableName, String columnName) throws SQLException {
        String sql = """
                SELECT COUNT(*)
                FROM information_schema.columns
                WHERE table_schema = DATABASE() AND table_name = ? AND column_name = ?
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tableName);
            ps.setString(2, columnName);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        }
    }

    private static boolean indexExists(Connection conn, String tableName, String indexName) throws SQLException {
        String sql = """
                SELECT COUNT(*)
                FROM information_schema.statistics
                WHERE table_schema = DATABASE() AND table_name = ? AND index_name = ?
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tableName);
            ps.setString(2, indexName);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        }
    }

    private static void createIndexIfMissing(Connection conn, Statement st, String tableName, String indexName, String ddl)
            throws SQLException {
        if (!indexExists(conn, tableName, indexName)) {
            st.executeUpdate(ddl);
        }
    }

    private static void backfillBookingIds(Connection conn) throws SQLException {
        String sql = """
                UPDATE ThanhToan tt
                JOIN (
                    SELECT
                        tt2.id AS thanh_toan_id,
                        d.id AS booking_id,
                        COUNT(*) OVER (PARTITION BY tt2.id) AS payment_matches,
                        COUNT(*) OVER (PARTITION BY d.id) AS booking_matches
                    FROM ThanhToan tt2
                    JOIN DatSan d
                        ON d.user_id = tt2.user_id
                    JOIN KhungGio kg
                        ON kg.id = d.time_slot_id
                    WHERE tt2.booking_id IS NULL
                      AND tt2.product LIKE 'Sân %'
                      AND (
                          tt2.product = CONCAT('Sân ', d.court_id, ' - ', d.date)
                          OR tt2.product = CONCAT('Sân ', d.court_id, ' - ', DATE_FORMAT(d.date, '%d/%m/%Y'))
                      )
                      AND tt2.amount = CAST(120000 * kg.price_multiplier AS UNSIGNED)
                ) matched
                    ON matched.thanh_toan_id = tt.id
                SET tt.booking_id = matched.booking_id
                WHERE matched.payment_matches = 1
                  AND matched.booking_matches = 1
                """;
        try (Statement st = conn.createStatement()) {
            st.executeUpdate(sql);
        }
    }

    private static int getUnitPrice(String product) {
        return switch (product) {
            case "RedBull" -> 15000;
            case "Revive" -> 12000;
            case "Pocari" -> 13000;
            case "Sting" -> 10000;
            case "Nước suối" -> 8000;
            case "Vợt Pickleball" -> 60000;
            default -> throw new IllegalArgumentException("San pham khong ho tro: " + product);
        };
    }
}
