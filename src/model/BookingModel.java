package model;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class BookingModel {

    public static List<Object[]> getAllBookings() {
        List<Object[]> list = new ArrayList<>();
        String sql = "SELECT b.id, t.username, b.court_id, b.time_slot_id, b.date, b.status, tt.id AS payment_id " +
                "FROM DatSan b " +
                "JOIN TaiKhoan t ON b.user_id = t.id " +
                "LEFT JOIN ThanhToan tt ON tt.booking_id = b.id " +
                "ORDER BY b.created_at DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Object[]{
                        rs.getInt("id"), rs.getString("username"), rs.getInt("court_id"),
                        rs.getInt("time_slot_id"), rs.getDate("date"), rs.getString("status"),
                        rs.getObject("payment_id") != null ? rs.getInt("payment_id") : null
                });
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public static List<Object[]> getTimeSlots() {
        List<Object[]> list = new ArrayList<>();
        String sql = "SELECT id, start_time, end_time, price_multiplier FROM KhungGio WHERE is_active = TRUE ORDER BY start_time";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Object[]{
                        rs.getInt("id"),
                        rs.getTime("start_time").toLocalTime(),
                        rs.getTime("end_time").toLocalTime(),
                        rs.getDouble("price_multiplier")
                });
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public static List<Object[]> getWeeklySchedule(LocalDate startDate) {
        List<Object[]> list = new ArrayList<>();
        LocalDate endDate = startDate.plusDays(6);
        String sql = "SELECT b.id, t.username, b.court_id, b.time_slot_id, b.date, b.status, k.start_time, k.end_time " +
                "FROM DatSan b JOIN TaiKhoan t ON b.user_id = t.id JOIN KhungGio k ON b.time_slot_id = k.id " +
                "WHERE b.date BETWEEN ? AND ? ORDER BY b.date, b.time_slot_id";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(startDate));
            ps.setDate(2, Date.valueOf(endDate));
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(new Object[]{
                        rs.getInt("id"), rs.getString("username"), rs.getInt("court_id"),
                        rs.getInt("time_slot_id"), rs.getDate("date"), rs.getString("status"),
                        rs.getTime("start_time"), rs.getTime("end_time")
                });
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    // Kiểm tra sân trống - dùng connection truyền vào
    private static boolean isCourtAvailable(Connection conn, int courtId, int timeSlotId, Date date) throws SQLException {
        String sql = "SELECT COUNT(*) FROM DatSan WHERE court_id = ? AND time_slot_id = ? AND date = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, courtId);
            ps.setInt(2, timeSlotId);
            ps.setDate(3, date);
            ResultSet rs = ps.executeQuery();
            rs.next();
            return rs.getInt(1) == 0;
        }
    }

    // Kiểm tra sân trống - phiên bản tĩnh dùng connection riêng (gọi từ bên ngoài)
    public static boolean isCourtAvailable(int courtId, int timeSlotId, Date date) {
        String sql = "SELECT COUNT(*) FROM DatSan WHERE court_id = ? AND time_slot_id = ? AND date = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, courtId);
            ps.setInt(2, timeSlotId);
            ps.setDate(3, date);
            ResultSet rs = ps.executeQuery();
            rs.next();
            return rs.getInt(1) == 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // Lấy giá sân dựa trên khung giờ - dùng connection truyền vào
    private static int getCourtPrice(Connection conn, int timeSlotId) throws SQLException {
        String sql = "SELECT price_multiplier FROM KhungGio WHERE id = ?";
        int basePrice = 120000;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, timeSlotId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return (int) (basePrice * rs.getDouble("price_multiplier"));
            }
        }
        return basePrice;
    }

    // Phương thức đặt sân chính
    public static boolean bookCourt(int userId, int courtId, int timeSlotId, Date date) {
        String insertBookingSql = "INSERT INTO DatSan (user_id, court_id, time_slot_id, date, status) VALUES (?, ?, ?, ?, 'pending')";
        String insertPaymentSql = "INSERT INTO ThanhToan (user_id, product, quantity, amount, status, booking_id) VALUES (?, ?, ?, ?, 'pending', ?)";

        try (Connection conn = DatabaseConnection.getConnection()) {
            if (!isCourtAvailable(conn, courtId, timeSlotId, date)) {
                return false;
            }
            int price = getCourtPrice(conn, timeSlotId);
            String product = "Sân " + courtId + " - " + date.toString();

            conn.setAutoCommit(false);
            try (PreparedStatement psBooking = conn.prepareStatement(insertBookingSql, Statement.RETURN_GENERATED_KEYS);
                 PreparedStatement psPayment = conn.prepareStatement(insertPaymentSql)) {

                psBooking.setInt(1, userId);
                psBooking.setInt(2, courtId);
                psBooking.setInt(3, timeSlotId);
                psBooking.setDate(4, date);
                if (psBooking.executeUpdate() == 0) {
                    conn.rollback();
                    return false;
                }

                int bookingId;
                try (ResultSet generatedKeys = psBooking.getGeneratedKeys()) {
                    if (!generatedKeys.next()) {
                        conn.rollback();
                        return false;
                    }
                    bookingId = generatedKeys.getInt(1);
                }

                psPayment.setInt(1, userId);
                psPayment.setString(2, product);
                psPayment.setInt(3, 1);
                psPayment.setInt(4, price);
                psPayment.setInt(5, bookingId);
                if (psPayment.executeUpdate() == 0) {
                    conn.rollback();
                    return false;
                }

                conn.commit();
                return true;
            } catch (SQLException e) {
                conn.rollback();
                e.printStackTrace();
                return false;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public static boolean cancelBooking(int bookingId) {
        String deletePaymentSql = "DELETE FROM ThanhToan WHERE booking_id = ? AND status = 'pending'";
        String deleteBookingSql = "DELETE FROM DatSan WHERE id = ? AND status = 'pending'";
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement psPayment = conn.prepareStatement(deletePaymentSql);
                 PreparedStatement psBooking = conn.prepareStatement(deleteBookingSql)) {
                psPayment.setInt(1, bookingId);
                psPayment.executeUpdate();

                psBooking.setInt(1, bookingId);
                boolean deleted = psBooking.executeUpdate() > 0;
                conn.commit();
                return deleted;
            } catch (SQLException e) {
                conn.rollback();
                e.printStackTrace();
                return false;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public static boolean bookWeeklySchedule(int userId, int courtId, int timeSlotId, Date startDate, Date endDate, int weekday) {
        String sql = "INSERT INTO LichTuan (user_id, court_id, time_slot_id, weekday, start_date, end_date) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, courtId);
            ps.setInt(3, timeSlotId);
            ps.setInt(4, weekday);
            ps.setDate(5, startDate);
            ps.setDate(6, endDate);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
}
