package db.scripts;

import model.DatabaseConnection;
import model.ThanhToanModel;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public class TestPaymentFlow {

    public static void main(String[] args) throws Exception {
        Integer userId = findUserWithPending();
        if (userId == null) {
            System.out.println("No pending payments found.");
            return;
        }

        int beforePending = countPayments(userId, "pending");
        int beforePaid = countPayments(userId, "paid");
        System.out.println("Testing user_id=" + userId);
        System.out.println("Before pending=" + beforePending + ", paid=" + beforePaid);

        boolean ok = ThanhToanModel.processPayment(userId);
        System.out.println("processPayment result=" + ok);

        int afterPending = countPayments(userId, "pending");
        int afterPaid = countPayments(userId, "paid");
        System.out.println("After pending=" + afterPending + ", paid=" + afterPaid);

        Integer bookingId = findPendingBooking();
        if (bookingId == null) {
            System.out.println("No booking-specific pending payment found.");
            return;
        }
        int bookingUserId = findBookingUserId(bookingId);
        System.out.println("Testing booking_id=" + bookingId + ", user_id=" + bookingUserId);
        boolean bookingOk = ThanhToanModel.processPaymentForBooking(bookingUserId, bookingId, 0);
        System.out.println("processPaymentForBooking result=" + bookingOk);
    }

    private static Integer findUserWithPending() throws Exception {
        String sql = "SELECT user_id FROM ThanhToan WHERE status = 'pending' GROUP BY user_id ORDER BY user_id LIMIT 1";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
            return null;
        }
    }

    private static int countPayments(int userId, String status) throws Exception {
        String sql = "SELECT COUNT(*) FROM ThanhToan WHERE user_id = ? AND status = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setString(2, status);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private static Integer findPendingBooking() throws Exception {
        String sql = "SELECT booking_id FROM ThanhToan WHERE status = 'pending' AND booking_id IS NOT NULL ORDER BY booking_id LIMIT 1";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
            return null;
        }
    }

    private static int findBookingUserId(int bookingId) throws Exception {
        String sql = "SELECT user_id FROM DatSan WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bookingId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }
}
