package view;

import model.DatabaseConnection;
import model.ThanhToanModel;
import util.PriceUtil;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class ThanhToanDialog extends JDialog {
    private final int userId;
    private final int bookingId;
    private final String username;
    private DefaultTableModel payModel;
    private JLabel lblTotal;
    private JLabel lblPoints;
    private JCheckBox chkUsePoints;
    private int currentPendingTotal;

    public ThanhToanDialog(JFrame parent, int userId, int bookingId) {
        super(parent, "Thanh toán đơn sân", true);
        this.userId = userId;
        this.bookingId = bookingId;
        this.username = getUsername(userId);
        setSize(700, 500);
        setLocationRelativeTo(parent);
        initComponents();
        loadGioHang();
    }

    private String getUsername(int userId) {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT username FROM TaiKhoan WHERE id = ?")) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("username");
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return "Khách hàng";
    }

    private void initComponents() {
        setLayout(new BorderLayout());

        JLabel title = new JLabel("Thanh toán đơn sân cho: " + username);
        title.setFont(new Font("Arial", Font.BOLD, 16));
        add(title, BorderLayout.NORTH);

        String[] cols = {"STT", "SẢN PHẨM", "SỐ LƯỢNG", "THÀNH TIỀN"};
        payModel = new DefaultTableModel(cols, 0);
        JTable table = new JTable(payModel);
        table.getTableHeader().setBackground(new Color(49, 166, 87));
        table.getTableHeader().setForeground(Color.WHITE);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout());
        JPanel infoPanel = new JPanel(new GridLayout(3, 1));
        lblTotal = new JLabel("Tổng tiền: 0 VND");
        lblTotal.setFont(new Font("Arial", Font.BOLD, 14));
        lblPoints = new JLabel("Điểm hiện có: " + ThanhToanModel.getUserPoints(userId));
        chkUsePoints = new JCheckBox("Sử dụng điểm (1 điểm = 1 VND)");
        infoPanel.add(lblTotal);
        infoPanel.add(lblPoints);
        infoPanel.add(chkUsePoints);
        bottom.add(infoPanel, BorderLayout.CENTER);

        JPanel btnPanel = new JPanel();
        JButton btnPay = new JButton("THANH TOÁN");
        btnPay.setBackground(new Color(49, 166, 87));
        btnPay.addActionListener(e -> thanhToan());
        JButton btnCancel = new JButton("Hủy");
        btnCancel.addActionListener(e -> dispose());
        btnPanel.add(btnPay);
        btnPanel.add(btnCancel);
        bottom.add(btnPanel, BorderLayout.SOUTH);

        add(bottom, BorderLayout.SOUTH);
    }

    private void loadGioHang() {
        payModel.setRowCount(0);
        currentPendingTotal = 0;
        int stt = 1;

        for (Object[] payment : ThanhToanModel.getPendingPaymentsForBooking(userId, bookingId)) {
            int amount = (int) payment[3];
            currentPendingTotal += amount;
            payModel.addRow(new Object[]{stt++, payment[1], payment[2], PriceUtil.formatMoney(amount)});
        }

        lblTotal.setText("Tổng tiền: " + PriceUtil.formatMoney(currentPendingTotal));
        lblPoints.setText("Điểm hiện có: " + ThanhToanModel.getUserPoints(userId));
    }

    private void thanhToan() {
        if (payModel.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "Không có sản phẩm cần thanh toán!");
            return;
        }

        int pointsToUse = 0;
        int totalAmount = getCurrentPendingTotal();
        if (chkUsePoints.isSelected()) {
            int currentPoints = ThanhToanModel.getUserPoints(userId);
            String input = JOptionPane.showInputDialog(
                    this,
                    "Bạn có " + currentPoints + " điểm. Nhập số điểm muốn dùng (1 điểm = 1 VND):"
            );
            if (input == null || input.isEmpty()) {
                return;
            }
            try {
                pointsToUse = Integer.parseInt(input);
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Vui lòng nhập số nguyên.");
                return;
            }
            if (pointsToUse > currentPoints) {
                JOptionPane.showMessageDialog(this, "Không đủ điểm!");
                return;
            }
            if (pointsToUse > totalAmount) {
                JOptionPane.showMessageDialog(this, "Điểm sử dụng không được vượt quá tổng tiền của đơn sân.");
                return;
            }
        }

        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Xác nhận thanh toán đơn sân này?",
                "Xác nhận",
                JOptionPane.YES_NO_OPTION
        );
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        boolean success = ThanhToanModel.processPaymentForBooking(userId, bookingId, pointsToUse);
        if (!success) {
            JOptionPane.showMessageDialog(this, "Thanh toán thất bại!");
            return;
        }

        JOptionPane.showMessageDialog(this, "Thanh toán thành công! Điểm thưởng đã được cộng.");
        JFrame mainFrame = (JFrame) SwingUtilities.getWindowAncestor(this);
        if (mainFrame instanceof MainMenu) {
            DashboardPanel dashboard = ((MainMenu) mainFrame).getDashboardPanel();
            if (dashboard != null) {
                dashboard.refreshData();
            }
        }
        dispose();
    }

    private int getCurrentPendingTotal() {
        return currentPendingTotal;
    }
}
