package controller;

import model.DatabaseConnection;
import util.PasswordUtil;
import java.sql.*;

public class TaiKhoanController {

    public boolean login(String username, String password) {
        String sql = "SELECT id, username, role FROM TaiKhoan WHERE username = ? AND password = ?";
        String hashedPassword = PasswordUtil.hashPassword(password);

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, username);
            ps.setString(2, hashedPassword);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                String role = rs.getString("role");
                // Chỉ cho phép admin hoặc nhân viên đăng nhập
                if ("admin".equals(role) || "nhanvien".equals(role)) {
                    Session.currentUserId = rs.getInt("id");
                    Session.currentUsername = rs.getString("username");
                    Session.currentRole = role;
                    return true;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean register(String username, String password) {
        String checkSql = "SELECT COUNT(*) FROM TaiKhoan WHERE username = ?";
        String insertSql = "INSERT INTO TaiKhoan (username, password, role) VALUES (?, ?, 'nhanvien')";
        String hashedPassword = PasswordUtil.hashPassword(password);

        try (Connection conn = DatabaseConnection.getConnection()) {
            PreparedStatement checkPs = conn.prepareStatement(checkSql);
            checkPs.setString(1, username);
            ResultSet rs = checkPs.executeQuery();
            rs.next();
            if (rs.getInt(1) > 0) {
                return false;
            }

            PreparedStatement ps = conn.prepareStatement(insertSql);
            ps.setString(1, username);
            ps.setString(2, hashedPassword);
            ps.executeUpdate();
            return true;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public static ResultSet getAllAccounts() {
        String sql = "SELECT id, username, role, created_at FROM TaiKhoan ORDER BY id";
        try {
            Connection conn = DatabaseConnection.getConnection();
            PreparedStatement ps = conn.prepareStatement(sql);
            return ps.executeQuery();
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }

    public static boolean deleteAccount(int userId) {
        String sql = "DELETE FROM TaiKhoan WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public static class Session {
        public static int currentUserId = -1;
        public static String currentUsername = "";
        public static String currentRole = "";

        public static void clear() {
            currentUserId = -1;
            currentUsername = "";
            currentRole = "";
        }

        public static boolean isLoggedIn() {
            return currentUserId != -1;
        }

        public static boolean isAdmin() {
            return "admin".equals(currentRole);
        }
    }
}