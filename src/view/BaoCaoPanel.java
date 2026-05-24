package view;

import model.DatabaseConnection;
import util.PriceUtil;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;
import java.time.LocalDate;

public class BaoCaoPanel extends JPanel {
    // Components cho báo cáo tháng
    private JComboBox<Integer> cbNamThang;
    private JComboBox<String> cbThang;
    private JLabel lblDoanhThu, lblChiPhi, lblLoiNhuan, lblSoDon, lblSoKhach;
    private DefaultTableModel reportModel;
    private DefaultTableModel modelCourt, modelTimeSlot, modelDrink, modelRacket;

    // Components cho báo cáo quý
    private JComboBox<Integer> cbNamQuy;
    private JComboBox<String> cbQuy;
    private JLabel lblQuyDoanhThu, lblQuyChiPhi, lblQuyLoiNhuan, lblQuySoDon;
    private JPanel quarterlyChartPanel;  // để repaint biểu đồ

    public BaoCaoPanel() {
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        initComponents();
    }

    private void initComponents() {
        JLabel title = new JLabel("BÁO CÁO DOANH THU");
        title.setFont(new Font("Arial", Font.BOLD, 20));
        add(title, BorderLayout.NORTH);

        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.addTab("Báo cáo theo tháng", createMonthlyReportPanel());
        tabbedPane.addTab("Báo cáo theo quý", createQuarterlyReportPanel());
        add(tabbedPane, BorderLayout.CENTER);
    }

    // ================== BÁO CÁO THEO THÁNG ==================
    private JPanel createMonthlyReportPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Color.WHITE);
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(Color.WHITE);

        // Panel chọn tháng
        JPanel selectPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        selectPanel.setBackground(Color.WHITE);
        selectPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        selectPanel.add(new JLabel("Chọn năm:"));
        cbNamThang = new JComboBox<>();
        for (int i = 2024; i <= 2027; i++) cbNamThang.addItem(i);
        cbNamThang.setSelectedItem(LocalDate.now().getYear());
        selectPanel.add(cbNamThang);

        selectPanel.add(new JLabel("Chọn tháng:"));
        cbThang = new JComboBox<>();
        for (int i = 1; i <= 12; i++) cbThang.addItem(String.format("%02d", i));
        cbThang.setSelectedItem(String.format("%02d", LocalDate.now().getMonthValue()));
        selectPanel.add(cbThang);

        JButton btnXem = new JButton("Xem báo cáo");
        btnXem.setBackground(new Color(49, 166, 87));
        btnXem.setForeground(Color.black);
        btnXem.addActionListener(e -> loadMonthlyReport());
        selectPanel.add(btnXem);

        headerPanel.add(selectPanel, BorderLayout.NORTH);

        // Panel tóm tắt
        JPanel summaryPanel = new JPanel(new GridLayout(1, 5, 15, 15));
        summaryPanel.setBackground(Color.WHITE);
        summaryPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        lblDoanhThu = createSummaryCard(summaryPanel, "Tổng doanh thu", "0đ", new Color(66, 139, 202));
        lblChiPhi = createSummaryCard(summaryPanel, "Chi phí (30%)", "0đ", new Color(240, 173, 78));
        lblLoiNhuan = createSummaryCard(summaryPanel, "Lợi nhuận", "0đ", new Color(49, 166, 87));
        lblSoDon = createSummaryCard(summaryPanel, "Số đơn hàng", "0", new Color(92, 184, 92));
        lblSoKhach = createSummaryCard(summaryPanel, "Số khách hàng", "0", new Color(217, 83, 79));
        headerPanel.add(summaryPanel, BorderLayout.CENTER);
        panel.add(headerPanel, BorderLayout.NORTH);

        // Bảng chi tiết giao dịch
        JPanel tablePanel = new JPanel(new BorderLayout());
        tablePanel.setBackground(Color.WHITE);
        tablePanel.setBorder(BorderFactory.createTitledBorder("Chi tiết giao dịch trong tháng"));
        String[] cols = {"MÃ KH", "KHÁCH HÀNG", "SẢN PHẨM", "SỐ LƯỢNG", "THÀNH TIỀN", "GIẢM GIÁ", "NGÀY TT"};
        reportModel = new DefaultTableModel(cols, 0);
        JTable table = new JTable(reportModel);
        table.setRowHeight(35);
        table.getTableHeader().setFont(new Font("Arial", Font.BOLD, 12));
        table.getTableHeader().setBackground(new Color(49, 166, 87));
        table.getTableHeader().setForeground(Color.WHITE);
        JScrollPane scrollPane = new JScrollPane(table);
        tablePanel.add(scrollPane, BorderLayout.CENTER);
        panel.add(tablePanel, BorderLayout.CENTER);

        // Thống kê nâng cao
        JPanel statsAdvanced = new JPanel(new GridLayout(2, 2, 10, 10));
        statsAdvanced.setBorder(BorderFactory.createTitledBorder("📊 Thống kê nâng cao"));
        statsAdvanced.setPreferredSize(new Dimension(0, 250));

        JPanel courtPanel = createStatSubPanel("Sân thuê nhiều nhất");
        modelCourt = new DefaultTableModel(new String[]{"Sân", "Số lần"}, 0);
        courtPanel.add(new JScrollPane(new JTable(modelCourt)), BorderLayout.CENTER);
        statsAdvanced.add(courtPanel);

        JPanel timeSlotPanel = createStatSubPanel("Khung giờ cao điểm");
        modelTimeSlot = new DefaultTableModel(new String[]{"Khung giờ", "Số lần"}, 0);
        timeSlotPanel.add(new JScrollPane(new JTable(modelTimeSlot)), BorderLayout.CENTER);
        statsAdvanced.add(timeSlotPanel);

        JPanel drinkPanel = createStatSubPanel("Nước uống bán chạy");
        modelDrink = new DefaultTableModel(new String[]{"Sản phẩm", "Số lượng"}, 0);
        drinkPanel.add(new JScrollPane(new JTable(modelDrink)), BorderLayout.CENTER);
        statsAdvanced.add(drinkPanel);

        JPanel racketPanel = createStatSubPanel("Vợt thuê nhiều nhất");
        modelRacket = new DefaultTableModel(new String[]{"Sản phẩm", "Số lượng"}, 0);
        racketPanel.add(new JScrollPane(new JTable(modelRacket)), BorderLayout.CENTER);
        statsAdvanced.add(racketPanel);

        panel.add(statsAdvanced, BorderLayout.SOUTH);
        return panel;
    }

    // ================== BÁO CÁO THEO QUÝ ==================
    private JPanel createQuarterlyReportPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Color.WHITE);

        JPanel selectPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        selectPanel.setBackground(Color.WHITE);
        selectPanel.add(new JLabel("Năm:"));
        cbNamQuy = new JComboBox<>();
        for (int i = 2024; i <= 2027; i++) cbNamQuy.addItem(i);
        cbNamQuy.setSelectedItem(LocalDate.now().getYear());
        selectPanel.add(cbNamQuy);

        selectPanel.add(new JLabel("Quý:"));
        cbQuy = new JComboBox<>();
        for (int i = 1; i <= 4; i++) cbQuy.addItem("Q" + i);
        int currentQuarter = (LocalDate.now().getMonthValue() - 1) / 3 + 1;
        cbQuy.setSelectedItem("Q" + currentQuarter);
        selectPanel.add(cbQuy);

        JButton btnXem = new JButton("Xem báo cáo");
        btnXem.setBackground(new Color(49, 166, 87));
        btnXem.setForeground(Color.WHITE);
        btnXem.addActionListener(e -> {
            loadQuarterlyReport();
            if (quarterlyChartPanel != null) quarterlyChartPanel.repaint();
        });
        selectPanel.add(btnXem);

        panel.add(selectPanel, BorderLayout.NORTH);

        JPanel summaryPanel = new JPanel(new GridLayout(1, 4, 15, 15));
        summaryPanel.setBackground(Color.WHITE);
        summaryPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        lblQuyDoanhThu = createSummaryCard(summaryPanel, "Tổng doanh thu quý", "0đ", new Color(66, 139, 202));
        lblQuyChiPhi = createSummaryCard(summaryPanel, "Chi phí quý", "0đ", new Color(240, 173, 78));
        lblQuyLoiNhuan = createSummaryCard(summaryPanel, "Lợi nhuận quý", "0đ", new Color(49, 166, 87));
        lblQuySoDon = createSummaryCard(summaryPanel, "Tổng đơn hàng", "0", new Color(92, 184, 92));
        panel.add(summaryPanel, BorderLayout.CENTER);

        quarterlyChartPanel = createQuarterlyChartPanel();
        panel.add(quarterlyChartPanel, BorderLayout.SOUTH);
        return panel;
    }

    // Helper: tạo card thống kê
    private JLabel createSummaryCard(JPanel parent, String title, String value, Color color) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(230, 230, 230)),
                BorderFactory.createEmptyBorder(15, 15, 15, 15)
        ));
        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(new Font("Arial", Font.PLAIN, 12));
        lblTitle.setForeground(new Color(100, 100, 100));
        JLabel lblValue = new JLabel(value);
        lblValue.setFont(new Font("Arial", Font.BOLD, 20));
        lblValue.setForeground(color);
        card.add(lblTitle, BorderLayout.NORTH);
        card.add(lblValue, BorderLayout.CENTER);
        parent.add(card);
        return lblValue;
    }

    private JPanel createStatSubPanel(String title) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder(title));
        panel.setBackground(Color.WHITE);
        return panel;
    }

    // ================== XỬ LÝ BÁO CÁO THÁNG ==================
    private void loadMonthlyReport() {
        int year = (int) cbNamThang.getSelectedItem();
        int month = Integer.parseInt((String) cbThang.getSelectedItem());

        LocalDate startDate = LocalDate.of(year, month, 1);
        LocalDate endDate = startDate.withDayOfMonth(startDate.lengthOfMonth());
        java.sql.Date fromDate = java.sql.Date.valueOf(startDate);
        java.sql.Date toDate = java.sql.Date.valueOf(endDate);
        Timestamp fromTs = Timestamp.valueOf(startDate.atStartOfDay());
        Timestamp toExclusiveTs = Timestamp.valueOf(endDate.plusDays(1).atStartOfDay());

        // 1. Tổng quan doanh thu
        String sqlSummary = "SELECT COALESCE(SUM(amount - discount), 0) AS total_revenue, " +
                "COALESCE(SUM(amount - discount) * 0.3, 0) AS total_cost, " +
                "COALESCE(SUM(amount - discount) * 0.7, 0) AS total_profit, " +
                "COUNT(DISTINCT user_id) AS total_customers, " +
                "COUNT(*) AS total_transactions " +
                "FROM ThanhToan WHERE status = 'paid' AND payment_date >= ? AND payment_date < ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sqlSummary)) {
            ps.setTimestamp(1, fromTs);
            ps.setTimestamp(2, toExclusiveTs);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                int doanhThu = rs.getInt("total_revenue");
                int chiPhi = rs.getInt("total_cost");
                int loiNhuan = rs.getInt("total_profit");
                int soKhach = rs.getInt("total_customers");
                int soDon = rs.getInt("total_transactions");
                lblDoanhThu.setText(PriceUtil.formatMoney(doanhThu));
                lblChiPhi.setText(PriceUtil.formatMoney(chiPhi));
                lblLoiNhuan.setText(PriceUtil.formatMoney(loiNhuan));
                lblSoDon.setText(String.valueOf(soDon));
                lblSoKhach.setText(String.valueOf(soKhach));
                if (soDon == 0) {
                    JOptionPane.showMessageDialog(this, "Không có giao dịch trong tháng " + month + "/" + year);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Lỗi tổng hợp: " + e.getMessage());
        }

        // 2. Chi tiết giao dịch
        loadTransactionDetails(fromTs, toExclusiveTs);

        // 3. Thống kê nâng cao
        loadAdvancedStats(fromDate, toDate);
    }

    private void loadTransactionDetails(Timestamp fromTs, Timestamp toExclusiveTs) {
        reportModel.setRowCount(0);
        String sql = "SELECT t.user_id, u.username, t.product, t.quantity, t.amount, t.discount, t.payment_date " +
                "FROM ThanhToan t JOIN TaiKhoan u ON t.user_id = u.id " +
                "WHERE t.status = 'paid' AND t.payment_date >= ? AND t.payment_date < ? " +
                "ORDER BY t.payment_date DESC, t.id DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, fromTs);
            ps.setTimestamp(2, toExclusiveTs);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                reportModel.addRow(new Object[]{
                        rs.getInt("user_id"),
                        rs.getString("username"),
                        rs.getString("product"),
                        rs.getInt("quantity"),
                        PriceUtil.formatMoney(rs.getInt("amount")),
                        PriceUtil.formatMoney(rs.getInt("discount")),
                        rs.getTimestamp("payment_date")
                });
            }
        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Lỗi chi tiết: " + e.getMessage());
        }
    }

    private void loadAdvancedStats(java.sql.Date fromDate, java.sql.Date toDate) {
        // Sân thuê nhiều nhất
        modelCourt.setRowCount(0);
        String sqlCourt = "SELECT court_id, COUNT(*) AS so_lan FROM DatSan " +
                "WHERE status = 'paid' AND date BETWEEN ? AND ? GROUP BY court_id ORDER BY so_lan DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sqlCourt)) {
            ps.setDate(1, fromDate);
            ps.setDate(2, toDate);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                modelCourt.addRow(new Object[]{"Sân " + rs.getInt("court_id"), rs.getInt("so_lan")});
            }
        } catch (SQLException e) { e.printStackTrace(); }

        // Khung giờ cao điểm
        modelTimeSlot.setRowCount(0);
        String sqlTimeSlot = "SELECT kg.start_time, kg.end_time, COUNT(*) AS so_lan " +
                "FROM DatSan ds JOIN KhungGio kg ON ds.time_slot_id = kg.id " +
                "WHERE ds.status = 'paid' AND ds.date BETWEEN ? AND ? GROUP BY ds.time_slot_id ORDER BY so_lan DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sqlTimeSlot)) {
            ps.setDate(1, fromDate);
            ps.setDate(2, toDate);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                String timeRange = rs.getTime("start_time").toString().substring(0,5) + "-" +
                        rs.getTime("end_time").toString().substring(0,5);
                modelTimeSlot.addRow(new Object[]{timeRange, rs.getInt("so_lan")});
            }
        } catch (SQLException e) { e.printStackTrace(); }

        // Nước uống bán chạy (tất cả các loại nước)
        modelDrink.setRowCount(0);
        String sqlDrink = "SELECT product, SUM(quantity) AS tong_sl FROM ThanhToan " +
                "WHERE status = 'paid' AND payment_date >= ? AND payment_date < ? " +
                "AND product IN ('RedBull','Revive','Pocari','Sting','Nước suối') " +
                "GROUP BY product ORDER BY tong_sl DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sqlDrink)) {
            ps.setTimestamp(1, Timestamp.valueOf(fromDate.toLocalDate().atStartOfDay()));
            ps.setTimestamp(2, Timestamp.valueOf(toDate.toLocalDate().plusDays(1).atStartOfDay()));
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                modelDrink.addRow(new Object[]{rs.getString("product"), rs.getInt("tong_sl")});
            }
        } catch (SQLException e) { e.printStackTrace(); }

        // Vợt thuê nhiều nhất (có thể có nhiều loại vợt, ở đây chỉ có "Vợt Pickleball")
        modelRacket.setRowCount(0);
        String sqlRacket = "SELECT product, SUM(quantity) AS tong_sl FROM ThanhToan " +
                "WHERE status = 'paid' AND payment_date >= ? AND payment_date < ? " +
                "AND product LIKE '%Vợt%' GROUP BY product ORDER BY tong_sl DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sqlRacket)) {
            ps.setTimestamp(1, Timestamp.valueOf(fromDate.toLocalDate().atStartOfDay()));
            ps.setTimestamp(2, Timestamp.valueOf(toDate.toLocalDate().plusDays(1).atStartOfDay()));
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                modelRacket.addRow(new Object[]{rs.getString("product"), rs.getInt("tong_sl")});
            }
            if (modelRacket.getRowCount() == 0) {
                modelRacket.addRow(new Object[]{"Không có dữ liệu", 0});
            }
        } catch (SQLException e) { e.printStackTrace(); }
    }

    // ================== XỬ LÝ BÁO CÁO QUÝ ==================
    private void loadQuarterlyReport() {
        int year = (int) cbNamQuy.getSelectedItem();
        String quarterStr = (String) cbQuy.getSelectedItem();
        int quarter = Integer.parseInt(quarterStr.substring(1));
        LocalDate startDate = LocalDate.of(year, (quarter-1)*3+1, 1);
        LocalDate endDate = startDate.plusMonths(3).minusDays(1);
        Timestamp fromTs = Timestamp.valueOf(startDate.atStartOfDay());
        Timestamp toExclusiveTs = Timestamp.valueOf(endDate.plusDays(1).atStartOfDay());

        String sql = "SELECT COALESCE(SUM(amount - discount), 0) AS total_revenue, " +
                "COALESCE(SUM(amount - discount) * 0.3, 0) AS total_cost, " +
                "COALESCE(SUM(amount - discount) * 0.7, 0) AS total_profit, " +
                "COUNT(*) AS total_transactions " +
                "FROM ThanhToan WHERE status = 'paid' AND payment_date >= ? AND payment_date < ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, fromTs);
            ps.setTimestamp(2, toExclusiveTs);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                lblQuyDoanhThu.setText(PriceUtil.formatMoney(rs.getInt("total_revenue")));
                lblQuyChiPhi.setText(PriceUtil.formatMoney(rs.getInt("total_cost")));
                lblQuyLoiNhuan.setText(PriceUtil.formatMoney(rs.getInt("total_profit")));
                lblQuySoDon.setText(String.valueOf(rs.getInt("total_transactions")));
            }
        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Lỗi báo cáo quý: " + e.getMessage());
        }
    }

    // ================== BIỂU ĐỒ QUÝ ==================
    private JPanel createQuarterlyChartPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createTitledBorder("Biểu đồ doanh thu theo quý trong năm"));
        panel.setPreferredSize(new Dimension(0, 300));
        JPanel chart = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                drawQuarterlyChart(g);
            }
        };
        chart.setBackground(Color.WHITE);
        panel.add(chart, BorderLayout.CENTER);
        return panel;
    }

    private void drawQuarterlyChart(Graphics g) {
        Graphics2D g2d = (Graphics2D) g;
        int width = getWidth() - 60;
        int height = getHeight() - 40;
        int currentYear = (int) cbNamQuy.getSelectedItem();
        long[] quarterlyRevenue = new long[4];
        for (int q = 1; q <= 4; q++) {
            LocalDate start = LocalDate.of(currentYear, (q-1)*3+1, 1);
            LocalDate end = start.plusMonths(3).minusDays(1);
            String sql = "SELECT COALESCE(SUM(amount - discount), 0) AS total FROM ThanhToan " +
                    "WHERE status='paid' AND payment_date >= ? AND payment_date < ?";
            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setTimestamp(1, Timestamp.valueOf(start.atStartOfDay()));
                ps.setTimestamp(2, Timestamp.valueOf(end.plusDays(1).atStartOfDay()));
                ResultSet rs = ps.executeQuery();
                if (rs.next()) quarterlyRevenue[q-1] = rs.getLong("total");
            } catch (SQLException e) { e.printStackTrace(); }
        }
        long maxRevenue = 0;
        for (long rev : quarterlyRevenue) if (rev > maxRevenue) maxRevenue = rev;
        if (maxRevenue == 0) maxRevenue = 1; // tránh chia cho 0
        int barWidth = (width - 40) / 4 - 10;
        g2d.setColor(new Color(49, 166, 87));
        for (int i = 0; i < 4; i++) {
            int barHeight = (int) (quarterlyRevenue[i] * (height - 40) / maxRevenue);
            int x = 40 + i * (barWidth + 15);
            int y = getHeight() - 40 - barHeight;
            g2d.fillRect(x, y, barWidth, barHeight);
            g2d.setColor(Color.BLACK);
            g2d.drawString("Q" + (i+1), x + barWidth/2 - 5, getHeight() - 25);
            if (quarterlyRevenue[i] > 0) {
                g2d.drawString(PriceUtil.formatMoney((int) quarterlyRevenue[i]), x + barWidth/2 - 30, y - 5);
            }
        }
        g2d.setColor(Color.BLACK);
        g2d.drawLine(30, getHeight() - 40, getWidth() - 30, getHeight() - 40);
        g2d.drawLine(30, 20, 30, getHeight() - 40);
    }
}
