package view;

import model.DatabaseConnection;
import util.PriceUtil;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;
import java.time.LocalDate;

public class DashboardPanel extends JPanel {
    private JLabel lblDonHomNay;
    private JLabel lblDoanhThuHomNay;
    private JLabel lblDonDangXuLy;
    private JLabel lblDangXuLyStatus;
    private JLabel lblTongKhachHang;
    private JLabel lblLoiNhuanThang;
    private JLabel lblDoanhThuThang;
    private JLabel lblChiPhiThang;
    private JLabel lblDonDaGiao;
    private DefaultTableModel reportModel;
    private JPanel chartPanel; // để repaint biểu đồ

    public DashboardPanel() {
        setLayout(new BorderLayout());
        setBackground(new Color(245, 245, 245));
        setBorder(new EmptyBorder(20, 20, 20, 20));
        initComponents();
        loadData();
    }

    private void initComponents() {
        JPanel statsPanel = new JPanel(new GridLayout(2, 4, 15, 15));
        statsPanel.setBackground(new Color(245, 245, 245));
        statsPanel.setPreferredSize(new Dimension(0, 180));

        lblDonHomNay = createStatCard(statsPanel, "📋", "Tổng Đơn", "0", new Color(66, 139, 202));
        lblDoanhThuHomNay = createStatCard(statsPanel, "💰", "Doanh thu hôm nay", "0đ", new Color(92, 184, 92));
        lblDonDangXuLy = createStatCard(statsPanel, "⏳", "Đơn đang xử lý", "0", new Color(240, 173, 78));
        lblTongKhachHang = createStatCard(statsPanel, "👥", "Tổng khách hàng", "0", new Color(217, 83, 79));
        lblLoiNhuanThang = createStatCard(statsPanel, "📈", "Lợi nhuận tháng", "0đ", new Color(49, 166, 87));
        lblDoanhThuThang = createStatCard(statsPanel, "💵", "Doanh thu tháng này", "0đ", new Color(66, 139, 202));
        lblChiPhiThang = createStatCard(statsPanel, "📉", "Chi phí tháng này", "0đ", new Color(240, 173, 78));
        statsPanel.add(new JPanel());

        add(statsPanel, BorderLayout.NORTH);

        JPanel chartStatusPanel = new JPanel(new GridLayout(1, 2, 15, 0));
        chartStatusPanel.setBackground(new Color(245, 245, 245));
        chartPanel = createChartPanel();
        chartStatusPanel.add(chartPanel);
        chartStatusPanel.add(createStatusPanel());
        add(chartStatusPanel, BorderLayout.CENTER);

        JPanel reportPanel = createReportPanel();
        add(reportPanel, BorderLayout.SOUTH);
    }

    private JLabel createStatCard(JPanel parent, String icon, String title, String value, Color color) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(230, 230, 230)),
                BorderFactory.createEmptyBorder(15, 15, 15, 15)
        ));
        JLabel lblIcon = new JLabel(icon);
        lblIcon.setFont(new Font("Segoe UI", Font.PLAIN, 24));
        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(new Font("Arial", Font.PLAIN, 12));
        lblTitle.setForeground(new Color(100, 100, 100));
        JLabel lblValue = new JLabel(value);
        lblValue.setFont(new Font("Arial", Font.BOLD, 20));
        lblValue.setForeground(color);
        JPanel textPanel = new JPanel(new GridLayout(2, 1));
        textPanel.setBackground(Color.WHITE);
        textPanel.add(lblTitle);
        textPanel.add(lblValue);
        card.add(lblIcon, BorderLayout.WEST);
        card.add(textPanel, BorderLayout.CENTER);
        parent.add(card);
        return lblValue;
    }

    private JPanel createChartPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(230, 230, 230)),
                "Doanh thu tháng " + LocalDate.now().getMonthValue() + "/" + LocalDate.now().getYear(),
                TitledBorder.LEFT, TitledBorder.TOP, new Font("Arial", Font.BOLD, 13)
        ));
        JPanel chart = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                drawChart(g);
            }
        };
        chart.setBackground(Color.WHITE);
        chart.setPreferredSize(new Dimension(0, 250));
        panel.add(chart, BorderLayout.CENTER);
        return panel;
    }

    private void drawChart(Graphics g) {
        Graphics2D g2d = (Graphics2D) g;
        try (Connection conn = DatabaseConnection.getConnection()) {
            LocalDate now = LocalDate.now();
            int currentMonth = now.getMonthValue();
            int currentYear = LocalDate.now().getYear();
            int daysInMonth = now.lengthOfMonth();
            String sql = "SELECT DAY(payment_date) as ngay, SUM(amount - discount) as tong " +
                    "FROM ThanhToan WHERE status = 'paid' AND MONTH(payment_date) = ? AND YEAR(payment_date) = ? " +
                    "GROUP BY DAY(payment_date)";
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setInt(1, currentMonth);
            ps.setInt(2, currentYear);
            ResultSet rs = ps.executeQuery();
            int[] data = new int[daysInMonth];
            int maxRevenue = 0;
            while (rs.next()) {
                int day = rs.getInt("ngay");
                int revenue = rs.getInt("tong");
                if (day >= 1 && day <= daysInMonth) {
                    data[day - 1] = revenue;
                }
                if (revenue > maxRevenue) maxRevenue = revenue;
            }
            int width = getWidth() - 60;
            int height = getHeight() - 40;
            int barWidth = Math.max(8, width / daysInMonth - 2);
            g2d.setColor(new Color(49, 166, 87));
            for (int i = 0; i < daysInMonth; i++) {
                if (data[i] > 0) {
                    int barHeight = (int) (data[i] * (height - 40) / (maxRevenue > 0 ? maxRevenue : 1));
                    int x = 30 + i * (barWidth + 2);
                    int y = getHeight() - 30 - barHeight;
                    g2d.fillRect(x, y, barWidth, barHeight);
                }
            }
            g2d.setColor(Color.BLACK);
            g2d.drawLine(30, getHeight() - 30, getWidth() - 30, getHeight() - 30);
            g2d.drawLine(30, 20, 30, getHeight() - 30);
        } catch (Exception e) { e.printStackTrace(); }
    }

    private JPanel createStatusPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(230, 230, 230)),
                "Trạng thái đơn hàng", TitledBorder.LEFT, TitledBorder.TOP, new Font("Arial", Font.BOLD, 13)
        ));
        JPanel statusContent = new JPanel(new GridLayout(2, 1, 0, 15));
        statusContent.setBackground(Color.WHITE);
        statusContent.setBorder(new EmptyBorder(20, 20, 20, 20));
        JPanel daGiaoPanel = new JPanel(new BorderLayout());
        daGiaoPanel.setBackground(Color.WHITE);
        JLabel lblDaGiaoTitle = new JLabel("Đã thanh toán");
        lblDaGiaoTitle.setFont(new Font("Arial", Font.PLAIN, 14));
        lblDonDaGiao = new JLabel("0");
        lblDonDaGiao.setFont(new Font("Arial", Font.BOLD, 24));
        lblDonDaGiao.setForeground(new Color(49, 166, 87));
        daGiaoPanel.add(lblDaGiaoTitle, BorderLayout.WEST);
        daGiaoPanel.add(lblDonDaGiao, BorderLayout.EAST);
        JPanel dangXuLyPanel = new JPanel(new BorderLayout());
        dangXuLyPanel.setBackground(Color.WHITE);
        JLabel lblDangXuLyTitle = new JLabel("Đang chờ thanh toán");
        lblDangXuLyTitle.setFont(new Font("Arial", Font.PLAIN, 14));
        lblDangXuLyStatus = new JLabel("0");
        lblDangXuLyStatus.setFont(new Font("Arial", Font.BOLD, 24));
        lblDangXuLyStatus.setForeground(new Color(240, 173, 78));
        dangXuLyPanel.add(lblDangXuLyTitle, BorderLayout.WEST);
        dangXuLyPanel.add(lblDangXuLyStatus, BorderLayout.EAST);
        statusContent.add(daGiaoPanel);
        statusContent.add(dangXuLyPanel);
        panel.add(statusContent, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createReportPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(230, 230, 230)),
                "Đơn hàng gần đây", TitledBorder.LEFT, TitledBorder.TOP, new Font("Arial", Font.BOLD, 13)
        ));
        panel.setPreferredSize(new Dimension(0, 300));
        String[] cols = {"MÃ ĐƠN", "KHÁCH HÀNG", "SẢN PHẨM", "DOANH THU", "TRẠNG THÁI", "NGÀY"};
        reportModel = new DefaultTableModel(cols, 0);
        JTable table = new JTable(reportModel);
        table.setRowHeight(40);
        table.getTableHeader().setFont(new Font("Arial", Font.BOLD, 12));
        table.getTableHeader().setBackground(new Color(49, 166, 87));
        table.getTableHeader().setForeground(Color.WHITE);
        JScrollPane scrollPane = new JScrollPane(table);
        panel.add(scrollPane, BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton btnRefresh = new JButton("🔄 Làm mới");
        btnRefresh.addActionListener(e -> refreshData());
        bottomPanel.add(btnRefresh);
        panel.add(bottomPanel, BorderLayout.SOUTH);

        return panel;
    }

    // Phương thức công khai để gọi từ bên ngoài (sau khi thanh toán)
    public void refreshData() {
        loadData();
        if (chartPanel != null) chartPanel.repaint();
    }

    private void loadData() {
        LocalDate today = LocalDate.now();
        LocalDate firstDayOfMonth = today.withDayOfMonth(1);
        Timestamp startOfToday = Timestamp.valueOf(today.atStartOfDay());
        Timestamp startOfTomorrow = Timestamp.valueOf(today.plusDays(1).atStartOfDay());
        Timestamp startOfMonth = Timestamp.valueOf(firstDayOfMonth.atStartOfDay());
        try (Connection conn = DatabaseConnection.getConnection()) {
            // Đơn hôm nay
            String sqlDonHomNay = "SELECT COUNT(*) AS total FROM ThanhToan WHERE created_at >= ? AND created_at < ?";
            PreparedStatement ps = conn.prepareStatement(sqlDonHomNay);
            ps.setTimestamp(1, startOfToday);
            ps.setTimestamp(2, startOfTomorrow);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) lblDonHomNay.setText(String.valueOf(rs.getInt(1)));

            // Doanh thu hôm nay
            String sqlDoanhThuHomNay = "SELECT COALESCE(SUM(amount - discount), 0) " +
                    "FROM ThanhToan WHERE status = 'paid' AND payment_date >= ? AND payment_date < ?";
            ps = conn.prepareStatement(sqlDoanhThuHomNay);
            ps.setTimestamp(1, startOfToday);
            ps.setTimestamp(2, startOfTomorrow);
            rs = ps.executeQuery();
            if (rs.next()) lblDoanhThuHomNay.setText(PriceUtil.formatMoney(rs.getInt(1)));

            // Đơn đang xử lý
            String sqlDonXuLy = "SELECT COUNT(*) AS total FROM ThanhToan WHERE status = 'pending'";
            ps = conn.prepareStatement(sqlDonXuLy);
            rs = ps.executeQuery();
            if (rs.next()) {
                String pendingCount = String.valueOf(rs.getInt(1));
                lblDonDangXuLy.setText(pendingCount);
                if (lblDangXuLyStatus != null) {
                    lblDangXuLyStatus.setText(pendingCount);
                }
            }

            // Tổng khách hàng
            String sqlKhachHang = "SELECT COUNT(*) FROM TaiKhoan WHERE role = 'guest'";
            ps = conn.prepareStatement(sqlKhachHang);
            rs = ps.executeQuery();
            if (rs.next()) lblTongKhachHang.setText(String.valueOf(rs.getInt(1)));

            // Doanh thu tháng, chi phí, lợi nhuận
            String sqlThang = "SELECT COALESCE(SUM(amount - discount), 0) AS total_revenue " +
                    "FROM ThanhToan WHERE status = 'paid' AND payment_date >= ? AND payment_date < ?";
            ps = conn.prepareStatement(sqlThang);
            ps.setTimestamp(1, startOfMonth);
            ps.setTimestamp(2, startOfTomorrow);
            rs = ps.executeQuery();
            if (rs.next()) {
                int total = rs.getInt("total_revenue");
                lblDoanhThuThang.setText(PriceUtil.formatMoney(total));
                int chiPhi = (int)(total * 0.3);
                int loiNhuan = total - chiPhi;
                lblChiPhiThang.setText(PriceUtil.formatMoney(chiPhi));
                lblLoiNhuanThang.setText(PriceUtil.formatMoney(loiNhuan));
            } else {
                lblDoanhThuThang.setText("0 VND");
                lblChiPhiThang.setText("0 VND");
                lblLoiNhuanThang.setText("0 VND");
            }

            // Đơn đã thanh toán
            String sqlDonDaGiao = "SELECT COUNT(*) AS total FROM ThanhToan WHERE status = 'paid'";
            ps = conn.prepareStatement(sqlDonDaGiao);
            rs = ps.executeQuery();
            if (rs.next()) lblDonDaGiao.setText(String.valueOf(rs.getInt(1)));

            loadReportTable();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void loadReportTable() {
        reportModel.setRowCount(0);
        String sql = """
            SELECT CONCAT('#TT', tt.id) AS ma,
                   u.username,
                   tt.product,
                   (tt.amount - tt.discount) AS amount,
                   tt.status,
                   COALESCE(tt.payment_date, tt.created_at) AS ngay
            FROM ThanhToan tt
            JOIN TaiKhoan u ON tt.user_id = u.id
            ORDER BY ngay DESC, tt.id DESC
            LIMIT 10
        """;
        try (Connection conn = DatabaseConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                String ma = rs.getString("ma");
                String khach = rs.getString("username");
                String product = rs.getString("product");
                int doanhThu = rs.getInt("amount");
                String status = rs.getString("status").equals("paid") ? "Đã thanh toán" : "Chờ thanh toán";
                Timestamp ngayTs = rs.getTimestamp("ngay");
                String ngay = ngayTs != null ? ngayTs.toLocalDateTime().toString().replace('T', ' ') : "";
                reportModel.addRow(new Object[]{ma, khach, product, PriceUtil.formatMoney(doanhThu), status, ngay});
            }
        } catch (Exception e) { e.printStackTrace(); }
    }
}
