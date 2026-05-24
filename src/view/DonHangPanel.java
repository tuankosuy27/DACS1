package view;

import model.DatabaseConnection;
import util.DateUtil;
import util.PriceUtil;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;

public class DonHangPanel extends JPanel {
    private DefaultTableModel model;
    private JTable table;
    private JButton btnThanhToan;

    public DonHangPanel() {
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        initComponents();
    }

    private void initComponents() {
        JLabel lblTitle = new JLabel("QUẢN LÝ ĐƠN HÀNG (CHƯA THANH TOÁN)");
        lblTitle.setFont(new Font("Arial", Font.BOLD, 20));
        add(lblTitle, BorderLayout.NORTH);

        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        searchPanel.setBackground(Color.WHITE);
        JLabel lblSearch = new JLabel("Tìm kiếm:");
        JTextField txtSearch = new JTextField(20);
        JButton btnSearch = new JButton("Tìm");
        btnSearch.setBackground(new Color(49, 166, 87));
        btnSearch.setForeground(Color.WHITE);
        searchPanel.add(lblSearch);
        searchPanel.add(txtSearch);
        searchPanel.add(btnSearch);
        add(searchPanel, BorderLayout.NORTH);

        String[] cols = {"MÃ ĐƠN", "KHÁCH HÀNG", "SÂN", "Khung giờ", "NGÀY ĐẶT", "THÀNH TIỀN", "TRẠNG THÁI"};
        model = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        table = new JTable(model);
        table.setRowHeight(35);
        table.getTableHeader().setFont(new Font("Arial", Font.BOLD, 12));
        table.getTableHeader().setBackground(new Color(49, 166, 87));
        table.getTableHeader().setForeground(Color.WHITE);
        JScrollPane scrollPane = new JScrollPane(table);
        add(scrollPane, BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottomPanel.setBackground(Color.WHITE);
        btnThanhToan = new JButton("💰 Thanh toán đơn chọn");
        btnThanhToan.setBackground(new Color(49, 166, 87));
        btnThanhToan.setForeground(Color.WHITE);
        btnThanhToan.addActionListener(e -> thanhToanDonChon());

        JButton btnRefresh = new JButton("🔄 Làm mới");
        btnRefresh.addActionListener(e -> loadData(model, null));

        bottomPanel.add(btnThanhToan);
        bottomPanel.add(btnRefresh);
        add(bottomPanel, BorderLayout.SOUTH);

        loadData(model, null);
        btnSearch.addActionListener(e -> {
            String keyword = txtSearch.getText().trim();
            if (keyword.isEmpty()) loadData(model, null);
            else loadData(model, keyword);
        });
    }

    private void loadData(DefaultTableModel model, String keyword) {
        model.setRowCount(0);
        String sql = "SELECT b.id, t.username, b.court_id, b.time_slot_id, b.date, tt.amount " +
                "FROM DatSan b " +
                "JOIN TaiKhoan t ON b.user_id = t.id " +
                "JOIN ThanhToan tt ON tt.booking_id = b.id " +
                "WHERE b.status = 'pending' AND tt.status = 'pending' ";
        if (keyword != null && !keyword.isEmpty()) {
            sql += "AND (t.username LIKE ? OR b.id LIKE ?) ";
        }
        sql += "ORDER BY b.created_at DESC, tt.id DESC";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (keyword != null && !keyword.isEmpty()) {
                ps.setString(1, "%" + keyword + "%");
                ps.setString(2, "%" + keyword + "%");
            }
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                int bookingId = rs.getInt("id");
                String username = rs.getString("username");
                int courtId = rs.getInt("court_id");
                int timeSlotId = rs.getInt("time_slot_id");
                String dateStr = DateUtil.formatDate(rs.getDate("date"));
                int amount = rs.getInt("amount");
                model.addRow(new Object[]{
                        "#PB" + bookingId,
                        username,
                        "Sân " + courtId,
                        "Khung " + timeSlotId,
                        dateStr,
                        PriceUtil.formatMoney(amount),
                        "Chờ thanh toán"
                });
            }
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Lỗi tải dữ liệu: " + e.getMessage());
        }
    }

    private void thanhToanDonChon() {
        int selectedRow = table.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một đơn hàng.");
            return;
        }
        String maDon = (String) model.getValueAt(selectedRow, 0);
        int bookingId = Integer.parseInt(maDon.substring(3));
        try (Connection conn = DatabaseConnection.getConnection()) {
            String sql = "SELECT user_id FROM DatSan WHERE id = ?";
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setInt(1, bookingId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                int userId = rs.getInt("user_id");
                // Mở dialog thanh toán với bookingId cụ thể
                ThanhToanDialog dialog = new ThanhToanDialog((JFrame) SwingUtilities.getWindowAncestor(this), userId, bookingId);
                dialog.setVisible(true);
                loadData(model, null);
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "Lỗi: " + ex.getMessage());
        }
    }
}
