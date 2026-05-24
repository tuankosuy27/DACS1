//package model;
//
//import java.sql.Connection;
//import java.sql.DriverManager;
//import java.sql.SQLException;
//
//public class DatabaseConnection {
//    private static final String URL = "jdbc:mysql://localhost:3306/QuanLySanPickleball?useSSL=false&serverTimezone=Asia/Ho_Chi_Minh";
//    private static final String USER = "root";
//    private static final String PASSWORD = "12345678";
//
//    private static Connection connection = null;
//
//    public static Connection getConnection() {
//        try {
//            if (connection == null || connection.isClosed()) {
//                Class.forName("com.mysql.cj.jdbc.Driver");
//                connection = DriverManager.getConnection(URL, USER, PASSWORD);
//                System.out.println("✅ Kết nối MySQL thành công!");
//                System.out.println("📊 Database: QuanLySanPickleball");
//            }
//            return connection;
//        } catch (ClassNotFoundException e) {
//            System.out.println("❌ Không tìm thấy driver MySQL!");
//            System.out.println("   Vui lòng thêm mysql-connector-java vào project");
//            e.printStackTrace();
//            return null;
//        } catch (SQLException e) {
//            System.out.println("❌ Kết nối thất bại!");
//            System.out.println("   URL: " + URL);
//            System.out.println("   USER: " + USER);
//            System.out.println("   Lỗi: " + e.getMessage());
//            e.printStackTrace();
//            return null;
//        }
//    }
//
//    public static void closeConnection() {
//        try {
//            if (connection != null && !connection.isClosed()) {
//                connection.close();
//                System.out.println("🔌 Đã đóng kết nối database");
//            }
//        } catch (SQLException e) {
//            e.printStackTrace();
//        }
//    }
//
//    // Kiểm tra kết nối
//    public static boolean testConnection() {
//        try (Connection conn = getConnection()) {
//            return conn != null && !conn.isClosed();
//        } catch (SQLException e) {
//            return false;
//        }
//    }
//}

package model;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseConnection {
    private static final String URL = "jdbc:mysql://localhost:3306/QuanLySanPickleball?useSSL=false&serverTimezone=Asia/Ho_Chi_Minh";
    private static final String USER = "root";
    private static final String PASSWORD = "12345678";
    private static volatile boolean schemaEnsured = false;

    public static Connection getConnection() throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            Connection conn = DriverManager.getConnection(URL, USER, PASSWORD);
            ensureSchema(conn);
            return conn;
        } catch (ClassNotFoundException e) {
            throw new SQLException("MySQL Driver not found", e);
        }
    }

    public static void closeConnection(Connection conn) {
        if (conn != null) {
            try { conn.close(); } catch (SQLException e) { e.printStackTrace(); }
        }
    }

    private static void ensureSchema(Connection conn) throws SQLException {
        if (schemaEnsured) {
            return;
        }
        synchronized (DatabaseConnection.class) {
            if (schemaEnsured) {
                return;
            }

            try (Statement st = conn.createStatement()) {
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
            }

            backfillBookingIds(conn);
            schemaEnsured = true;
        }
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
}
