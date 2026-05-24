package view;

import model.DatabaseConnection;
import model.ThanhToanModel;
import util.PriceUtil;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class ThanhToanPanel extends JPanel {
    private JComboBox<String> cbKhachHang;
    private DefaultTableModel payModel;
    private JLabel lblTotal;
    private JCheckBox chkUsePoints;
    private JLabel lblCurrentPoints;
    private int currentPendingTotal;

    public ThanhToanPanel() {
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        initComponents();
    }

    private void initComponents() {
        JLabel title = new JLabel("THANH TOÁN");
        title.setFont(new Font("Arial", Font.BOLD, 20));
        add(title, BorderLayout.NORTH);

        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        topPanel.setBackground(Color.WHITE);
        topPanel.add(new JLabel("Chọn khách hàng:"));
        cbKhachHang = new JComboBox<>();
        loadKhachHang();
        JButton btnLoad = new JButton("Xem giỏ hàng");
        JButton btnPay = new JButton("THANH TOÁN");
        btnPay.setBackground(new Color(49, 166, 87));
        topPanel.add(cbKhachHang);
        topPanel.add(btnLoad);
        topPanel.add(btnPay);
        add(topPanel, BorderLayout.NORTH);

        String[] cols = {"STT", "SẢN PHẨM", "SỐ LƯỢNG", "THÀNH TIỀN"};
        payModel = new DefaultTableModel(cols, 0);
        JTable table = new JTable(payModel);
        table.getTableHeader().setBackground(new Color(49, 166, 87));
        table.getTableHeader().setForeground(Color.WHITE);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout());
        JPanel infoPanel = new JPanel(new GridLayout(2, 1));
        lblTotal = new JLabel("Tổng tiền: 0 VND");
        lblTotal.setFont(new Font("Arial", Font.BOLD, 14));
        chkUsePoints = new JCheckBox("Sử dụng điểm tích lũy");
        lblCurrentPoints = new JLabel("");
        infoPanel.add(lblTotal);
        infoPanel.add(chkUsePoints);
        infoPanel.add(lblCurrentPoints);
        bottom.add(infoPanel, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);

        btnLoad.addActionListener(e -> loadGioHang());
        btnPay.addActionListener(e -> thanhToan());
        cbKhachHang.addActionListener(e -> updatePointsDisplay());
    }

    private void loadKhachHang() {
        cbKhachHang.removeAllItems();
        String sql = "SELECT id, username FROM TaiKhoan WHERE role = 'guest' OR role = 'nhanvien'";
        try (java.sql.Connection conn = DatabaseConnection.getConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(sql);
             java.sql.ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                cbKhachHang.addItem(rs.getInt("id") + " - " + rs.getString("username"));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void updatePointsDisplay() {
        String selected = (String) cbKhachHang.getSelectedItem();
        if (selected != null) {
            int userId = Integer.parseInt(selected.split(" - ")[0]);
            int points = ThanhToanModel.getUserPoints(userId);
            lblCurrentPoints.setText("Điểm hiện có: " + points);
        }
    }

    private void loadGioHang() {
        String selected = (String) cbKhachHang.getSelectedItem();
        if (selected == null) {
            currentPendingTotal = 0;
            return;
        }
        int userId = Integer.parseInt(selected.split(" - ")[0]);
        List<Object[]> payments = ThanhToanModel.getPendingPayments(userId);
        payModel.setRowCount(0);
        currentPendingTotal = 0;
        int stt = 1;
        for (Object[] p : payments) {
            int amount = (int) p[3];
            currentPendingTotal += amount;
            payModel.addRow(new Object[]{stt++, p[1], p[2], PriceUtil.formatMoney(amount)});
        }
        lblTotal.setText("Tổng tiền: " + PriceUtil.formatMoney(currentPendingTotal));
    }

    private void thanhToan() {
        String selected = (String) cbKhachHang.getSelectedItem();
        if (selected == null) return;
        int userId = Integer.parseInt(selected.split(" - ")[0]);
        if (payModel.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "Không có sản phẩm cần thanh toán!");
            return;
        }
        boolean usePoints = chkUsePoints.isSelected();
        int pointsToUse = 0;
        int totalAmount = getCurrentPendingTotal();
        if (usePoints) {
            int currentPoints = ThanhToanModel.getUserPoints(userId);
            String input = JOptionPane.showInputDialog(this,
                    "Bạn có " + currentPoints + " điểm. Nhập số điểm muốn dùng:");
            if (input != null && !input.isEmpty()) {
                try {
                    pointsToUse = Integer.parseInt(input);
                    if (pointsToUse > currentPoints) {
                        JOptionPane.showMessageDialog(this, "Không đủ điểm!");
                        return;
                    }
                    if (pointsToUse > totalAmount) {
                        JOptionPane.showMessageDialog(this, "Điểm sử dụng không được vượt quá tổng tiền cần thanh toán.");
                        return;
                    }
                } catch (NumberFormatException ex) {
                    JOptionPane.showMessageDialog(this, "Nhập số nguyên.");
                    return;
                }
            } else return;
        }
        int confirm = JOptionPane.showConfirmDialog(this, "Xác nhận thanh toán?", "Xác nhận", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            boolean success;
            if (usePoints && pointsToUse > 0) {
                success = ThanhToanModel.processPaymentWithPoints(userId, pointsToUse);
            } else {
                success = ThanhToanModel.processPayment(userId);
            }
            if (success) {
                JOptionPane.showMessageDialog(this, "Thanh toán thành công! Điểm đã được cộng.");
                JFrame mainFrame = (JFrame) SwingUtilities.getWindowAncestor(this);
                if (mainFrame instanceof MainMenu) {
                    DashboardPanel dashboard = ((MainMenu) mainFrame).getDashboardPanel();
                    if (dashboard != null) dashboard.refreshData();
                }
                loadGioHang();
                updatePointsDisplay();
            } else {
                JOptionPane.showMessageDialog(this, "Thanh toán thất bại!");
            }
        }

    }

    private int getCurrentPendingTotal() {
        return currentPendingTotal;
    }
}
