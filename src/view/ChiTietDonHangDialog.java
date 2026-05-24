package view;

import model.DatabaseConnection;
import model.ThanhToanModel;
import util.PriceUtil;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;

public class ChiTietDonHangDialog extends JDialog {
    private int userId;
    private String username;
    private DefaultTableModel model;
    private JLabel lblTotal;

    public ChiTietDonHangDialog(JFrame parent, int userId, String username) {
        super(parent, "Chi tiết đơn hàng - " + username, true);
        this.userId = userId;
        this.username = username;

        setSize(600, 500);
        setLocationRelativeTo(parent);
        setLayout(new BorderLayout());

        initComponents();
        loadData();
    }

    private void initComponents() {
        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setBackground(new Color(49, 166, 87));
        topPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JLabel lblTitle = new JLabel("ĐƠN HÀNG CỦA " + username.toUpperCase());
        lblTitle.setFont(new Font("Arial", Font.BOLD, 16));
        lblTitle.setForeground(Color.WHITE);
        topPanel.add(lblTitle, BorderLayout.WEST);

        add(topPanel, BorderLayout.NORTH);

        String[] cols = {"STT", "SẢN PHẨM", "SỐ LƯỢNG", "THÀNH TIỀN", "TRẠNG THÁI"};
        model = new DefaultTableModel(cols, 0);
        JTable table = new JTable(model);
        table.setRowHeight(35);
        table.getTableHeader().setFont(new Font("Arial", Font.BOLD, 12));
        table.getTableHeader().setBackground(new Color(49, 166, 87));
        table.getTableHeader().setForeground(Color.WHITE);

        JScrollPane scrollPane = new JScrollPane(table);
        add(scrollPane, BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel(new BorderLayout());
        bottomPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        lblTotal = new JLabel("Tổng tiền chưa thanh toán: 0 VND");
        lblTotal.setFont(new Font("Arial", Font.BOLD, 14));

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton btnAddItem = new JButton("Thêm sản phẩm");
        JButton btnClose = new JButton("Đóng");

        btnAddItem.setBackground(new Color(49, 166, 87));
        btnAddItem.setForeground(Color.WHITE);
        btnAddItem.addActionListener(e -> addNewItem());

        btnClose.addActionListener(e -> dispose());

        btnPanel.add(btnAddItem);
        btnPanel.add(btnClose);

        bottomPanel.add(lblTotal, BorderLayout.WEST);
        bottomPanel.add(btnPanel, BorderLayout.EAST);

        add(bottomPanel, BorderLayout.SOUTH);
    }

    private void loadData() {
        model.setRowCount(0);
        int total = 0;
        int stt = 1;

        String sql = "SELECT id, product, quantity, amount, status FROM ThanhToan WHERE user_id = ? ORDER BY created_at DESC";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                int amount = rs.getInt("amount");
                String status = rs.getString("status");
                String statusText = status.equals("paid") ? "Đã thanh toán" : "Chờ thanh toán";

                model.addRow(new Object[]{
                        stt++,
                        rs.getString("product"),
                        rs.getInt("quantity"),
                        PriceUtil.formatMoney(amount),
                        statusText
                });

                if (status.equals("pending")) {
                    total += amount;
                }
            }

            lblTotal.setText("Tổng tiền chưa thanh toán: " + PriceUtil.formatMoney(total));

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void addNewItem() {
        String[] options = {"Thuê vợt/bóng", "Mua nước"};
        int choice = JOptionPane.showOptionDialog(this,
                "Chọn loại sản phẩm muốn thêm:",
                "Thêm sản phẩm",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.QUESTION_MESSAGE,
                null,
                options,
                options[0]);

        if (choice == 0) {
            addRentalItem();
        } else if (choice == 1) {
            addDrinkItem();
        }
    }

    private void addRentalItem() {
        String[] products = {"Vợt Pickleball", "Bóng Pickleball"};
        String product = (String) JOptionPane.showInputDialog(this,
                "Chọn sản phẩm:",
                "Thuê vợt/bóng",
                JOptionPane.QUESTION_MESSAGE,
                null,
                products,
                products[0]);

        if (product != null) {
            String qtyStr = JOptionPane.showInputDialog(this, "Nhập số lượng:");
            if (qtyStr != null) {
                try {
                    int quantity = Integer.parseInt(qtyStr);
                    int price = product.equals("Vợt Pickleball") ? 60000 : 30000;
                    int total = price * quantity;

                    if (ThanhToanModel.addToCart(userId, product, quantity, total)) {
                        JOptionPane.showMessageDialog(this, "Đã thêm vào đơn hàng!");
                        loadData();
                    } else {
                        JOptionPane.showMessageDialog(this, "Thêm thất bại!");
                    }
                } catch (NumberFormatException e) {
                    JOptionPane.showMessageDialog(this, "Số lượng không hợp lệ!");
                }
            }
        }
    }

    private void addDrinkItem() {
        String[] products = {"RedBull", "Revive", "Pocari", "Sting", "Nước suối"};
        String product = (String) JOptionPane.showInputDialog(this,
                "Chọn sản phẩm:",
                "Mua nước",
                JOptionPane.QUESTION_MESSAGE,
                null,
                products,
                products[0]);

        if (product != null) {
            String qtyStr = JOptionPane.showInputDialog(this, "Nhập số lượng:");
            if (qtyStr != null) {
                try {
                    int quantity = Integer.parseInt(qtyStr);
                    int price = getDrinkPrice(product);
                    int total = price * quantity;

                    if (ThanhToanModel.addToCart(userId, product, quantity, total)) {
                        JOptionPane.showMessageDialog(this, "Đã thêm vào đơn hàng!");
                        loadData();
                    } else {
                        JOptionPane.showMessageDialog(this, "Thêm thất bại!");
                    }
                } catch (NumberFormatException e) {
                    JOptionPane.showMessageDialog(this, "Số lượng không hợp lệ!");
                }
            }
        }
    }

    private int getDrinkPrice(String product) {
        switch (product) {
            case "RedBull": return 15000;
            case "Revive": return 12000;
            case "Pocari": return 13000;
            case "Sting": return 10000;
            case "Nước suối": return 8000;
            default: return 0;
        }
    }
}