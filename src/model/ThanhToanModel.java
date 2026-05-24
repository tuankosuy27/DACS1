package model;

import java.sql.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class ThanhToanModel {

    private static final String PAID_STATUS = "paid";
    private static final String PENDING_STATUS = "pending";

    private static class PendingPayment {
        private final int id;
        private final int amount;
        private final Integer bookingId;

        private PendingPayment(int id, int amount, Integer bookingId) {
            this.id = id;
            this.amount = amount;
            this.bookingId = bookingId;
        }
    }

    private static class BookingContext {
        private final int courtId;
        private final Date bookingDate;
        private final int expectedAmount;

        private BookingContext(int courtId, Date bookingDate, int expectedAmount) {
            this.courtId = courtId;
            this.bookingDate = bookingDate;
            this.expectedAmount = expectedAmount;
        }
    }

    private static class AllocationPart {
        private final int index;
        private final long remainder;
        private final int amount;

        private AllocationPart(int index, long remainder, int amount) {
            this.index = index;
            this.remainder = remainder;
            this.amount = amount;
        }
    }

    public static boolean addToCart(int userId, String product, int quantity, int amount) {
        String sql = "INSERT INTO ThanhToan (user_id, product, quantity, amount, status, booking_id) VALUES (?, ?, ?, ?, ?, NULL)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setString(2, product);
            ps.setInt(3, quantity);
            ps.setInt(4, amount);
            ps.setString(5, PENDING_STATUS);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public static List<Object[]> getPendingPayments(int userId) {
        List<Object[]> list = new ArrayList<>();
        String sql = "SELECT id, product, quantity, amount, booking_id " +
                "FROM ThanhToan WHERE user_id = ? AND status = ? ORDER BY created_at, id";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setString(2, PENDING_STATUS);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(new Object[]{
                        rs.getInt("id"),
                        rs.getString("product"),
                        rs.getInt("quantity"),
                        rs.getInt("amount"),
                        rs.getObject("booking_id") != null ? rs.getInt("booking_id") : null
                });
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public static List<Object[]> getPendingPaymentsForBooking(int userId, int bookingId) {
        List<Object[]> list = new ArrayList<>();
        String sql = "SELECT id, product, quantity, amount, booking_id " +
                "FROM ThanhToan WHERE user_id = ? AND booking_id = ? AND status = ? ORDER BY created_at, id";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, bookingId);
            ps.setString(3, PENDING_STATUS);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(new Object[]{
                        rs.getInt("id"),
                        rs.getString("product"),
                        rs.getInt("quantity"),
                        rs.getInt("amount"),
                        rs.getInt("booking_id")
                });
            }
            if (!list.isEmpty()) {
                return list;
            }
            for (PendingPayment payment : findLegacyBookingPayments(conn, userId, bookingId)) {
                list.add(new Object[]{payment.id, buildBookingProductLabel(bookingId), 1, payment.amount, payment.bookingId});
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public static boolean processPayment(int userId) {
        return processPaymentSelection(userId, 0, null, null);
    }

    public static boolean processPaymentWithPoints(int userId, int pointsToUse) {
        return processPaymentSelection(userId, pointsToUse, null, null);
    }

    public static int getUserPoints(int userId) {
        String sql = "SELECT points FROM TaiKhoan WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt("points");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    public static List<Object[]> getPointHistory(int userId) {
        List<Object[]> list = new ArrayList<>();
        String sql = "SELECT id, points_earned, total_amount, created_at " +
                "FROM LichSuTichDiem WHERE user_id = ? ORDER BY created_at DESC LIMIT 20";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(new Object[]{
                        rs.getInt("id"),
                        rs.getInt("points_earned"),
                        rs.getInt("total_amount"),
                        rs.getTimestamp("created_at")
                });
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public static long[] getRevenue(Date fromDate, Date toDate) {
        long san = 0;
        long dv = 0;
        Timestamp from = Timestamp.valueOf(fromDate.toLocalDate().atStartOfDay());
        Timestamp toExclusive = Timestamp.valueOf(toDate.toLocalDate().plusDays(1).atStartOfDay());
        String sql = "SELECT product, amount, discount FROM ThanhToan " +
                "WHERE status = ? AND payment_date >= ? AND payment_date < ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, PAID_STATUS);
            ps.setTimestamp(2, from);
            ps.setTimestamp(3, toExclusive);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                long netAmount = rs.getLong("amount") - rs.getLong("discount");
                if (rs.getString("product").contains("Sân")) {
                    san += netAmount;
                } else {
                    dv += netAmount;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return new long[]{san, dv, san + dv};
    }

    public static List<Object[]> getPaymentDetails(Date fromDate, Date toDate) {
        List<Object[]> list = new ArrayList<>();
        Timestamp from = Timestamp.valueOf(fromDate.toLocalDate().atStartOfDay());
        Timestamp toExclusive = Timestamp.valueOf(toDate.toLocalDate().plusDays(1).atStartOfDay());
        String sql = "SELECT t.user_id, u.username, t.product, t.quantity, t.amount, t.discount, t.payment_date " +
                "FROM ThanhToan t JOIN TaiKhoan u ON t.user_id = u.id " +
                "WHERE t.status = ? AND t.payment_date >= ? AND t.payment_date < ? ORDER BY t.payment_date DESC, t.id DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, PAID_STATUS);
            ps.setTimestamp(2, from);
            ps.setTimestamp(3, toExclusive);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(new Object[]{
                        rs.getInt("user_id"),
                        rs.getString("username"),
                        rs.getString("product"),
                        rs.getInt("quantity"),
                        rs.getInt("amount"),
                        rs.getInt("discount"),
                        rs.getTimestamp("payment_date")
                });
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public static boolean processPaymentWithFilter(int userId, int pointsToUse, String productFilter) {
        return processPaymentSelection(userId, pointsToUse, productFilter, null);
    }

    public static boolean processPaymentForBooking(int userId, int bookingId, int pointsToUse) {
        return processPaymentSelection(userId, pointsToUse, null, bookingId);
    }

    private static boolean processPaymentSelection(int userId, int pointsToUse, String productFilter, Integer bookingId) {
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);

            List<PendingPayment> payments = getPendingPaymentsForProcessing(conn, userId, productFilter, bookingId);
            if (payments.isEmpty()) {
                conn.rollback();
                return false;
            }

            int totalAmount = payments.stream().mapToInt(payment -> payment.amount).sum();
            if (pointsToUse < 0 || pointsToUse > totalAmount) {
                conn.rollback();
                return false;
            }

            int currentPoints = getUserPoints(conn, userId);
            if (pointsToUse > currentPoints) {
                conn.rollback();
                return false;
            }

            List<Integer> discounts = allocateDiscounts(payments, pointsToUse);
            updatePayments(conn, payments, discounts);
            updateUserPoints(conn, userId, pointsToUse);
            updateRelatedBookings(conn, payments);

            conn.commit();
            return true;
        } catch (SQLException e) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    rollbackEx.printStackTrace();
                }
            }
            e.printStackTrace();
            return false;
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
        }
    }

    private static List<PendingPayment> getPendingPaymentsForProcessing(
            Connection conn, int userId, String productFilter, Integer bookingId
    ) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT id, amount, booking_id FROM ThanhToan WHERE user_id = ? AND status = ?"
        );
        if (productFilter != null && !productFilter.isBlank()) {
            sql.append(" AND product LIKE ?");
        }
        if (bookingId != null) {
            sql.append(" AND booking_id = ?");
        }
        sql.append(" ORDER BY created_at, id");

        try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            int index = 1;
            ps.setInt(index++, userId);
            ps.setString(index++, PENDING_STATUS);
            if (productFilter != null && !productFilter.isBlank()) {
                ps.setString(index++, "%" + productFilter + "%");
            }
            if (bookingId != null) {
                ps.setInt(index, bookingId);
            }

            List<PendingPayment> payments = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    payments.add(new PendingPayment(
                            rs.getInt("id"),
                            rs.getInt("amount"),
                            rs.getObject("booking_id") != null ? rs.getInt("booking_id") : null
                    ));
                }
            }
            if (payments.isEmpty() && bookingId != null) {
                return findLegacyBookingPayments(conn, userId, bookingId);
            }
            return payments;
        }
    }

    private static List<PendingPayment> findLegacyBookingPayments(Connection conn, int userId, int bookingId)
            throws SQLException {
        BookingContext context = getBookingContext(conn, userId, bookingId);
        if (context == null) {
            return List.of();
        }

        String sql = """
                SELECT id, amount
                FROM ThanhToan
                WHERE user_id = ?
                  AND status = ?
                  AND booking_id IS NULL
                  AND amount = ?
                  AND (
                      product = ?
                      OR product = ?
                  )
                ORDER BY created_at, id
                """;
        List<PendingPayment> payments = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setString(2, PENDING_STATUS);
            ps.setInt(3, context.expectedAmount);
            ps.setString(4, "Sân " + context.courtId + " - " + context.bookingDate);
            ps.setString(5, "Sân " + context.courtId + " - " + formatLegacyDate(context.bookingDate));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    payments.add(new PendingPayment(rs.getInt("id"), rs.getInt("amount"), bookingId));
                }
            }
        }

        if (payments.size() == 1) {
            bindBookingIdIfMissing(conn, payments.get(0).id, bookingId);
            return payments;
        }
        return List.of();
    }

    private static BookingContext getBookingContext(Connection conn, int userId, int bookingId) throws SQLException {
        String sql = """
                SELECT d.court_id, d.date, CAST(120000 * kg.price_multiplier AS UNSIGNED) AS expected_amount
                FROM DatSan d
                JOIN KhungGio kg ON kg.id = d.time_slot_id
                WHERE d.id = ? AND d.user_id = ?
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bookingId);
            ps.setInt(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return new BookingContext(
                        rs.getInt("court_id"),
                        rs.getDate("date"),
                        rs.getInt("expected_amount")
                );
            }
        }
    }

    private static void bindBookingIdIfMissing(Connection conn, int paymentId, int bookingId) throws SQLException {
        String sql = "UPDATE ThanhToan SET booking_id = ? WHERE id = ? AND booking_id IS NULL";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bookingId);
            ps.setInt(2, paymentId);
            ps.executeUpdate();
        }
    }

    private static String formatLegacyDate(Date bookingDate) {
        return String.format(
                "%02d/%02d/%04d",
                bookingDate.toLocalDate().getDayOfMonth(),
                bookingDate.toLocalDate().getMonthValue(),
                bookingDate.toLocalDate().getYear()
        );
    }

    private static String buildBookingProductLabel(int bookingId) {
        return "Sân - booking #" + bookingId;
    }

    private static int getUserPoints(Connection conn, int userId) throws SQLException {
        String sql = "SELECT points FROM TaiKhoan WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("points");
                }
                return 0;
            }
        }
    }

    private static List<Integer> allocateDiscounts(List<PendingPayment> payments, int totalDiscount) {
        List<Integer> discounts = new ArrayList<>();
        for (int i = 0; i < payments.size(); i++) {
            discounts.add(0);
        }
        if (totalDiscount == 0) {
            return discounts;
        }

        int totalAmount = payments.stream().mapToInt(payment -> payment.amount).sum();
        int assigned = 0;
        List<AllocationPart> parts = new ArrayList<>();

        for (int i = 0; i < payments.size(); i++) {
            PendingPayment payment = payments.get(i);
            long weighted = (long) payment.amount * totalDiscount;
            int baseDiscount = (int) (weighted / totalAmount);
            discounts.set(i, baseDiscount);
            assigned += baseDiscount;
            parts.add(new AllocationPart(i, weighted % totalAmount, payment.amount));
        }

        int remaining = totalDiscount - assigned;
        parts.sort(Comparator
                .comparingLong((AllocationPart part) -> part.remainder).reversed()
                .thenComparingInt((AllocationPart part) -> part.amount).reversed()
                .thenComparingInt(part -> part.index));

        for (int i = 0; i < remaining; i++) {
            AllocationPart part = parts.get(i);
            discounts.set(part.index, discounts.get(part.index) + 1);
        }

        return discounts;
    }

    private static void updatePayments(Connection conn, List<PendingPayment> payments, List<Integer> discounts)
            throws SQLException {
        String sql = "UPDATE ThanhToan SET status = ?, payment_date = NOW(), discount = ?, points_used = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < payments.size(); i++) {
                PendingPayment payment = payments.get(i);
                int discount = discounts.get(i);
                ps.setString(1, PAID_STATUS);
                ps.setInt(2, discount);
                ps.setInt(3, discount);
                ps.setInt(4, payment.id);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private static void updateUserPoints(Connection conn, int userId, int pointsToUse) throws SQLException {
        if (pointsToUse <= 0) {
            return;
        }
        String sql = "UPDATE TaiKhoan SET points = points - ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, pointsToUse);
            ps.setInt(2, userId);
            ps.executeUpdate();
        }
    }

    private static void updateRelatedBookings(Connection conn, List<PendingPayment> payments) throws SQLException {
        String sql = "UPDATE DatSan SET status = ? WHERE id = ? AND status = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (PendingPayment payment : payments) {
                if (payment.bookingId == null) {
                    continue;
                }
                ps.setString(1, PAID_STATUS);
                ps.setInt(2, payment.bookingId);
                ps.setString(3, PENDING_STATUS);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }
}
