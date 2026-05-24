package view;

import model.DatabaseConnection;
import util.PriceUtil;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;

public class LichSuThanhToanPanel extends JPanel {

    public LichSuThanhToanPanel() {
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        initComponents();
    }

    private void initComponents() {
        JLabel lblTitle = new JLabel("LỊCH SỬ THANH TOÁN");
        lblTitle.setFont(new Font("Arial", Font.BOLD, 20));
        add(lblTitle, BorderLayout.NORTH);

        String[] cols = {"MÃ GD", "KHÁCH HÀNG", "SẢN PHẨM", "SỐ LƯỢNG", "THÀNH TIỀN", "GIẢM GIÁ", "NGÀY TT"};
        DefaultTableModel model = new DefaultTableModel(cols, 0);
        JTable table = new JTable(model);
        table.setRowHeight(35);
        table.getTableHeader().setFont(new Font("Arial", Font.BOLD, 12));
        table.getTableHeader().setBackground(new Color(49, 166, 87));
        table.getTableHeader().setForeground(Color.WHITE);

        JScrollPane scrollPane = new JScrollPane(table);
        add(scrollPane, BorderLayout.CENTER);

        loadData(model);
    }

    private void loadData(DefaultTableModel model) {
        String sql = "SELECT t.id, u.username, t.product, t.quantity, t.amount, t.discount, t.payment_date " +
                "FROM ThanhToan t JOIN TaiKhoan u ON t.user_id = u.id " +
                "WHERE t.status = 'paid' ORDER BY t.payment_date DESC LIMIT 50";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                model.addRow(new Object[]{
                        "#TT" + rs.getInt("id"),
                        rs.getString("username"),
                        rs.getString("product"),
                        rs.getInt("quantity"),
                        PriceUtil.formatMoney(rs.getInt("amount")),
                        PriceUtil.formatMoney(rs.getInt("discount")),
                        rs.getTimestamp("payment_date")
                });
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}