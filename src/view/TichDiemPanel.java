package view;

import model.DatabaseConnection;
import model.ThanhToanModel;
import util.PriceUtil;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;

public class TichDiemPanel extends JPanel {
    private JComboBox<String> cbKhachHang;
    private JLabel lblDiemHienTai;
    private DefaultTableModel historyModel;

    public TichDiemPanel() {
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        initComponents();
    }

    private void initComponents() {
        JLabel title = new JLabel("TÍCH ĐIỂM THƯỞNG");
        title.setFont(new Font("Arial", Font.BOLD, 20));
        add(title, BorderLayout.NORTH);

        JPanel infoPanel = new JPanel(new GridLayout(2, 2, 15, 15));
        infoPanel.setBorder(BorderFactory.createEmptyBorder(20, 100, 20, 100));
        infoPanel.setBackground(Color.WHITE);
        infoPanel.add(new JLabel("Chọn khách hàng:"));
        cbKhachHang = new JComboBox<>();
        loadKhachHang();
        infoPanel.add(cbKhachHang);
        infoPanel.add(new JLabel("Điểm hiện tại:"));
        lblDiemHienTai = new JLabel("0");
        lblDiemHienTai.setFont(new Font("Arial", Font.BOLD, 16));
        lblDiemHienTai.setForeground(new Color(49, 166, 87));
        infoPanel.add(lblDiemHienTai);
        add(infoPanel, BorderLayout.NORTH);

        JPanel rulePanel = new JPanel();
        rulePanel.setBackground(new Color(240, 248, 240));
        rulePanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        JLabel lblRule = new JLabel("📌 Quy tắc tích điểm: Mỗi 100,000 VND được 20 điểm (20% giá trị đơn hàng). Điểm được tự động cộng khi thanh toán.");
        lblRule.setFont(new Font("Arial", Font.PLAIN, 12));
        rulePanel.add(lblRule);
        add(rulePanel, BorderLayout.CENTER);

        String[] cols = {"NGÀY", "ĐIỂM NHẬN", "GIÁ TRỊ ĐƠN HÀNG"};
        historyModel = new DefaultTableModel(cols, 0);
        JTable historyTable = new JTable(historyModel);
        historyTable.setRowHeight(30);
        historyTable.getTableHeader().setFont(new Font("Arial", Font.BOLD, 12));
        historyTable.getTableHeader().setBackground(new Color(49, 166, 87));
        historyTable.getTableHeader().setForeground(Color.WHITE);
        JScrollPane scrollPane = new JScrollPane(historyTable);
        scrollPane.setBorder(BorderFactory.createTitledBorder("Lịch sử tích điểm"));
        add(scrollPane, BorderLayout.SOUTH);

        cbKhachHang.addActionListener(e -> updateCustomerInfo());
    }

    private void loadKhachHang() {
        cbKhachHang.removeAllItems();
        // Lấy tất cả guest (kể cả điểm 0) để hiển thị
        String sql = "SELECT id, username, points FROM TaiKhoan WHERE role = 'guest' ORDER BY points DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                cbKhachHang.addItem(rs.getInt("id") + " - " + rs.getString("username") + " (" + rs.getInt("points") + " điểm)");
            }
        } catch (Exception e) {
            e.printStackTrace();
            cbKhachHang.addItem("1 - Khách hàng 1 (0 điểm)");
        }
    }

    private void updateCustomerInfo() {
        try {
            String selected = (String) cbKhachHang.getSelectedItem();
            if (selected != null && !selected.isEmpty()) {
                int userId = Integer.parseInt(selected.split(" - ")[0]);
                int points = ThanhToanModel.getUserPoints(userId);
                lblDiemHienTai.setText(String.valueOf(points));
                loadPointHistory(userId);
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void loadPointHistory(int userId) {
        historyModel.setRowCount(0);
        String sql = "SELECT points_earned, total_amount, created_at FROM LichSuTichDiem WHERE user_id = ? ORDER BY created_at DESC LIMIT 20";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                historyModel.addRow(new Object[]{
                        rs.getTimestamp("created_at"),
                        rs.getInt("points_earned"),
                        PriceUtil.formatMoney(rs.getInt("total_amount"))
                });
            }
        } catch (SQLException e) { e.printStackTrace(); }
    }
}