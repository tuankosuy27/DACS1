package view;

import model.BookingModel;
import model.DatabaseConnection;
import util.DateUtil;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

public class LichSanPanel extends JPanel {
    private DefaultTableModel model;
    private JLabel lblCurrentDate;
    private LocalDate currentDate;

    public LichSanPanel() {
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        initComponents();
        currentDate = LocalDate.now();
        updateDateDisplay();
        loadData();
    }

    private void initComponents() {
        JLabel lblTitle = new JLabel("LỊCH ĐẶT SÂN THEO NGÀY");
        lblTitle.setFont(new Font("Arial", Font.BOLD, 20));
        add(lblTitle, BorderLayout.NORTH);

        // Panel điều khiển ngày
        JPanel navPanel = new JPanel(new FlowLayout());
        navPanel.setBackground(Color.WHITE);
        JButton btnPrev = new JButton("◄ Ngày trước");
        JButton btnNext = new JButton("Ngày sau ►");
        JButton btnToday = new JButton("Hôm nay");
        lblCurrentDate = new JLabel();
        lblCurrentDate.setFont(new Font("Arial", Font.BOLD, 14));
        JLabel lblJump = new JLabel("  Chọn ngày: ");
        JTextField txtJumpDate = new JTextField(10);
        JButton btnJump = new JButton("Xem");

        btnPrev.addActionListener(e -> {
            currentDate = currentDate.minusDays(1);
            updateDateDisplay();
            loadData();
        });
        btnNext.addActionListener(e -> {
            currentDate = currentDate.plusDays(1);
            updateDateDisplay();
            loadData();
        });
        btnToday.addActionListener(e -> {
            currentDate = LocalDate.now();
            updateDateDisplay();
            loadData();
        });
        btnJump.addActionListener(e -> {
            try {
                LocalDate date = LocalDate.parse(txtJumpDate.getText(), DateTimeFormatter.ofPattern("dd/MM/yyyy"));
                currentDate = date;
                updateDateDisplay();
                loadData();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Nhập ngày theo định dạng dd/MM/yyyy");
            }
        });

        navPanel.add(btnPrev);
        navPanel.add(btnNext);
        navPanel.add(btnToday);
        navPanel.add(lblCurrentDate);
        navPanel.add(lblJump);
        navPanel.add(txtJumpDate);
        navPanel.add(btnJump);
        add(navPanel, BorderLayout.NORTH);

        // Bảng lịch: cột Khung giờ, Sân 1, Sân 2, Sân 3, Sân 4
        String[] cols = {"Khung giờ", "Sân 1", "Sân 2", "Sân 3", "Sân 4"};
        model = new DefaultTableModel(cols, 0);
        JTable table = new JTable(model) {
            @Override
            public Class<?> getColumnClass(int column) {
                return Object.class;
            }
        };
        table.setRowHeight(60);
        table.getTableHeader().setFont(new Font("Arial", Font.BOLD, 12));
        table.getTableHeader().setBackground(new Color(49, 166, 87));
        table.getTableHeader().setForeground(Color.WHITE);
        table.setDefaultRenderer(Object.class, new javax.swing.table.DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                           boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                if (column > 0) { // cột sân
                    String val = (String) value;
                    if (val != null && val.contains("Đã đặt")) {
                        c.setBackground(new Color(144, 238, 144)); // xanh nhạt
                        c.setForeground(Color.BLACK);
                    } else if (val != null && val.contains("Trống")) {
                        c.setBackground(Color.WHITE);
                        c.setForeground(Color.BLACK);
                    } else {
                        c.setBackground(Color.WHITE);
                    }
                } else {
                    c.setBackground(new Color(240, 240, 240));
                }
                return c;
            }
        });
        JScrollPane scrollPane = new JScrollPane(table);
        add(scrollPane, BorderLayout.CENTER);
    }

    private void updateDateDisplay() {
        lblCurrentDate.setText("  Ngày: " + currentDate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
    }

    private void loadData() {
        model.setRowCount(0);
        // Lấy danh sách khung giờ
        String sqlTimeSlots = "SELECT id, start_time, end_time FROM KhungGio WHERE is_active = TRUE ORDER BY start_time";
        // Lấy danh sách đặt sân trong ngày
        String sqlBookings = "SELECT b.time_slot_id, b.court_id, t.username, b.status " +
                "FROM DatSan b JOIN TaiKhoan t ON b.user_id = t.id " +
                "WHERE b.date = ?";

        try (Connection conn = DatabaseConnection.getConnection()) {
            // Map lưu trạng thái: key = timeSlotId_courtId, value = tên khách + status
            Map<String, String> bookingMap = new HashMap<>();
            PreparedStatement psBook = conn.prepareStatement(sqlBookings);
            psBook.setDate(1, java.sql.Date.valueOf(currentDate));
            ResultSet rsBook = psBook.executeQuery();
            while (rsBook.next()) {
                int timeSlotId = rsBook.getInt("time_slot_id");
                int courtId = rsBook.getInt("court_id");
                String username = rsBook.getString("username");
                String status = rsBook.getString("status");
                String display = username + (status.equals("paid") ? " (đã TT)" : " (chờ TT)");
                bookingMap.put(timeSlotId + "_" + courtId, display);
            }

            // Lấy danh sách khung giờ
            Statement st = conn.createStatement();
            ResultSet rsSlot = st.executeQuery(sqlTimeSlots);
            while (rsSlot.next()) {
                int slotId = rsSlot.getInt("id");
                String start = rsSlot.getTime("start_time").toString().substring(0, 5);
                String end = rsSlot.getTime("end_time").toString().substring(0, 5);
                String timeRange = start + " - " + end;
                Object[] row = new Object[5];
                row[0] = timeRange;
                for (int court = 1; court <= 4; court++) {
                    String key = slotId + "_" + court;
                    if (bookingMap.containsKey(key)) {
                        row[court] = "Đã đặt\n" + bookingMap.get(key);
                    } else {
                        row[court] = "Trống";
                    }
                }
                model.addRow(row);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Lỗi tải lịch: " + e.getMessage());
        }
    }
}