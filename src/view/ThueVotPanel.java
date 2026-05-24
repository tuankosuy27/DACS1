package view;

import model.DatabaseConnection;
import model.ThanhToanModel;
import util.PriceUtil;
import javax.swing.*;
import java.awt.*;
import java.sql.*;

public class ThueVotPanel extends JPanel {
    private JComboBox<String> cbKhachHang;
    private JComboBox<String> cbSanPham;
    private JTextField txtSoLuong;
    private JTextField txtThanhTien;

    public ThueVotPanel() {
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        initComponents();
    }

    private void initComponents() {
        JLabel title = new JLabel("THUÊ VỢT & BÓNG PICKLEBALL");
        title.setFont(new Font("Arial", Font.BOLD, 20));
        add(title, BorderLayout.NORTH);

        JPanel formPanel = new JPanel(new GridLayout(5, 2, 15, 15));
        formPanel.setBorder(BorderFactory.createEmptyBorder(30, 100, 30, 100));
        formPanel.setBackground(Color.WHITE);

        formPanel.add(new JLabel("Khách hàng:"));
        cbKhachHang = new JComboBox<>();
        loadKhachHang();
        formPanel.add(cbKhachHang);

        formPanel.add(new JLabel("Sản phẩm:"));
        cbSanPham = new JComboBox<>(new String[]{"Vợt Pickleball", "Bóng Pickleball"});
        formPanel.add(cbSanPham);

        formPanel.add(new JLabel("Số lượng:"));
        txtSoLuong = new JTextField("1");
        formPanel.add(txtSoLuong);

        formPanel.add(new JLabel("Thành tiền:"));
        txtThanhTien = new JTextField();
        txtThanhTien.setEditable(false);
        formPanel.add(txtThanhTien);

        JButton btnThue = new JButton("THUÊ");
        btnThue.setBackground(new Color(49, 166, 87));
        btnThue.setForeground(Color.black);

        cbSanPham.addActionListener(e -> updatePrice());
        txtSoLuong.addActionListener(e -> updatePrice());
        updatePrice();

        btnThue.addActionListener(e -> thue());

        add(formPanel, BorderLayout.CENTER);
        add(btnThue, BorderLayout.SOUTH);
    }

    private void loadKhachHang() {
        cbKhachHang.removeAllItems();
        String sql = "SELECT id, username FROM TaiKhoan WHERE role = 'guest' OR role = 'nhanvien'";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                cbKhachHang.addItem(rs.getInt("id") + " - " + rs.getString("username"));
            }
        } catch (Exception e) {
            e.printStackTrace();
            cbKhachHang.addItem("1 - Khách hàng 1");
        }
    }

    private void updatePrice() {
        String product = (String) cbSanPham.getSelectedItem();
        int price = product.equals("Vợt Pickleball") ? 60000 : 30000;
        try {
            int qty = Integer.parseInt(txtSoLuong.getText());
            txtThanhTien.setText(PriceUtil.formatMoney(price * qty));
        } catch (Exception e) {
            txtThanhTien.setText("");
        }
    }

    private void thue() {
        try {
            String selected = (String) cbKhachHang.getSelectedItem();
            int userId = Integer.parseInt(selected.split(" - ")[0]);
            String product = (String) cbSanPham.getSelectedItem();
            int quantity = Integer.parseInt(txtSoLuong.getText());
            int price = product.equals("Vợt Pickleball") ? 60000 : 30000;
            int total = price * quantity;

            if (ThanhToanModel.addToCart(userId, product, quantity, total)) {
                JOptionPane.showMessageDialog(this, "Đã thêm vào giỏ hàng!");
                txtSoLuong.setText("1");
            } else {
                JOptionPane.showMessageDialog(this, "Thêm vào giỏ thất bại!");
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Lỗi: " + ex.getMessage());
        }
    }
}