package view;

import model.BookingModel;
import model.DatabaseConnection;
import util.DateUtil;
import javax.swing.*;
import java.awt.*;
import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class DatSanPanel extends JPanel {
    private JComboBox<String> cbKhachHang;
    private JComboBox<String> cbSan;
    private JComboBox<String> cbGio;
    private JTextField txtNgay;

    public DatSanPanel() {
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        initComponents();
    }

    private void initComponents() {
        JLabel title = new JLabel("ĐẶT SÂN PICKLEBALL MỚI");
        title.setFont(new Font("Arial", Font.BOLD, 16));
        add(title, BorderLayout.NORTH);

        JPanel formPanel = new JPanel(new GridLayout(5, 2, 15, 15));
        formPanel.setBorder(BorderFactory.createEmptyBorder(30, 100, 30, 100));
        formPanel.setBackground(Color.WHITE);

        formPanel.add(new JLabel("Khách hàng:"));
        cbKhachHang = new JComboBox<>();
        loadKhachHang();
        formPanel.add(cbKhachHang);

        formPanel.add(new JLabel("Chọn sân:"));
        cbSan = new JComboBox<>(new String[]{"Sân 1", "Sân 2", "Sân 3", "Sân 4"});
        formPanel.add(cbSan);

        formPanel.add(new JLabel("Khung giờ:"));
        cbGio = new JComboBox<>(getTimeSlots());
        formPanel.add(cbGio);

        formPanel.add(new JLabel("Ngày đặt (dd/MM/yyyy):"));
        txtNgay = new JTextField(LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        formPanel.add(txtNgay);

        JButton btnDatSan = new JButton("ĐẶT SÂN");
        btnDatSan.setBackground(new Color(49, 166, 87));
        btnDatSan.setForeground(Color.black);
        btnDatSan.setFont(new Font("Arial", Font.BOLD, 14));
        btnDatSan.addActionListener(e -> datSan());

        add(formPanel, BorderLayout.CENTER);
        add(btnDatSan, BorderLayout.SOUTH);
    }

    private void loadKhachHang() {
        cbKhachHang.removeAllItems();
        String sql = "SELECT id, username FROM TaiKhoan WHERE role = 'guest' ORDER BY username";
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

    private void datSan() {
        try {
            String selected = (String) cbKhachHang.getSelectedItem();
            int userId = Integer.parseInt(selected.split(" - ")[0]);
            int courtId = cbSan.getSelectedIndex() + 1;
            int timeSlotId = cbGio.getSelectedIndex() + 1;
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
            LocalDate localDate = LocalDate.parse(txtNgay.getText(), formatter);
            Date date = Date.valueOf(localDate);

            // Kiểm tra trùng lặp trước khi đặt
            if (!BookingModel.isCourtAvailable(courtId, timeSlotId, date)) {
                JOptionPane.showMessageDialog(this, "Sân này đã có người đặt vào khung giờ và ngày đã chọn!\nVui lòng chọn khung giờ hoặc ngày khác.");
                return;
            }

            if (BookingModel.bookCourt(userId, courtId, timeSlotId, date)) {
                JOptionPane.showMessageDialog(this, "Đặt sân thành công!");
                txtNgay.setText(LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
            } else {
                JOptionPane.showMessageDialog(this, "Đặt sân thất bại (có thể do lỗi hệ thống)");
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Lỗi: " + ex.getMessage() + "\nVui lòng nhập đúng định dạng dd/MM/yyyy");
        }
    }

    private String[] getTimeSlots() {
        return new String[]{
                "06:00-07:00", "07:00-08:00", "08:00-09:00", "09:00-10:00", "10:00-11:00",
                "14:00-15:00", "15:00-16:00", "16:00-17:00", "17:00-18:00", "18:00-19:00",
                "19:00-20:00", "20:00-21:00", "21:00-22:00"
        };
    }
}