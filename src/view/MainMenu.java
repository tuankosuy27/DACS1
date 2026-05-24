package view;

import controller.TaiKhoanController;
import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class MainMenu extends JFrame {
    private JPanel rightPanel;
    private CardLayout cardLayout;

    public MainMenu() {
        setTitle("Quản lý sân Pickleball - " + TaiKhoanController.Session.currentUsername);
        setSize(1300, 800);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        initComponents();
    }

    private void initComponents() {
        // Header
        JPanel headerPanel = createHeader();
        add(headerPanel, BorderLayout.NORTH);

        // Left Menu
        JPanel leftMenu = createLeftMenu();
        add(leftMenu, BorderLayout.WEST);

        // Right Content with CardLayout
        rightPanel = new JPanel();
        cardLayout = new CardLayout();
        rightPanel.setLayout(cardLayout);
        rightPanel.setBackground(new Color(245, 245, 245));

        // Thêm các panel (chỉ giữ những panel cần thiết)
        rightPanel.add(new DashboardPanel(), "dashboard");
        rightPanel.add(new DonHangPanel(), "donhang");
        rightPanel.add(new TaoDonMoiPanel(), "taodon");          // Đã gộp đặt sân, thuê vợt, mua nước
        rightPanel.add(new KhachHangPanel(), "khachhang");
        rightPanel.add(new TichDiemPanel(), "tichdiem");
        rightPanel.add(new BangGiaPanel(), "banggia");
        rightPanel.add(new LichSanPanel(), "lichsan");
        rightPanel.add(new ThanhToanPanel(), "thanhtoan");
        rightPanel.add(new LichSuThanhToanPanel(), "lichsuthanhtoan");
        rightPanel.add(new BaoCaoPanel(), "baocao");

        add(rightPanel, BorderLayout.CENTER);

        cardLayout.show(rightPanel, "dashboard");
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(new Color(49, 166, 87));
        header.setPreferredSize(new Dimension(1300, 70));
        header.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));

        JLabel lblTitle = new JLabel("🏸 HỆ THỐNG QUẢN LÝ SÂN PICKLEBALL");
        lblTitle.setFont(new Font("Arial", Font.BOLD, 18));
        lblTitle.setForeground(Color.WHITE);

        JPanel rightHeaderPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        rightHeaderPanel.setBackground(new Color(49, 166, 87));

        LocalDate today = LocalDate.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("EEEE, dd/MM/yyyy");
        JLabel lblDate = new JLabel(today.format(formatter));
        lblDate.setForeground(Color.WHITE);
        lblDate.setFont(new Font("Arial", Font.PLAIN, 12));

        JLabel lblUser = new JLabel("👤 " + TaiKhoanController.Session.currentUsername);
        lblUser.setForeground(Color.WHITE);
        lblUser.setFont(new Font("Arial", Font.BOLD, 12));

        JButton btnLogout = new JButton("Đăng xuất");
        btnLogout.setBackground(Color.WHITE);
        btnLogout.setForeground(new Color(49, 166, 87));
        btnLogout.setBorderPainted(false);
        btnLogout.addActionListener(e -> logout());

        rightHeaderPanel.add(lblDate);
        rightHeaderPanel.add(Box.createRigidArea(new Dimension(20, 0)));
        rightHeaderPanel.add(lblUser);
        rightHeaderPanel.add(Box.createRigidArea(new Dimension(10, 0)));
        rightHeaderPanel.add(btnLogout);

        header.add(lblTitle, BorderLayout.WEST);
        header.add(rightHeaderPanel, BorderLayout.EAST);

        return header;
    }

    private JPanel createLeftMenu() {
        JPanel menuPanel = new JPanel();
        menuPanel.setPreferredSize(new Dimension(260, 800));
        menuPanel.setBackground(Color.WHITE);
        menuPanel.setLayout(new BoxLayout(menuPanel, BoxLayout.Y_AXIS));
        menuPanel.setBorder(BorderFactory.createEmptyBorder(20, 15, 20, 15));

        JLabel lblWelcome = new JLabel("Xin chào, " + TaiKhoanController.Session.currentUsername + " 🎉");
        lblWelcome.setFont(new Font("Arial", Font.BOLD, 18));
        lblWelcome.setAlignmentX(Component.LEFT_ALIGNMENT);
        menuPanel.add(lblWelcome);
        menuPanel.add(Box.createRigidArea(new Dimension(0, 20)));

        // TỔNG QUAN & BÁO CÁO
        addMenuSection(menuPanel, "TỔNG QUAN & BÁO CÁO", new String[][]{
                {"📊", "Dashboard", "dashboard"},
//                {"📦", "Quản lý đơn ", "donhang"},
                {"➕", "Tạo đơn mới (Sân/Vợt/Nước)", "taodon"},
                {"📈", "Báo cáo doanh thu", "baocao"}
        });

        // KHÁCH HÀNG
        addMenuSection(menuPanel, "KHÁCH HÀNG", new String[][]{
                {"👥", "Danh sách khách hàng", "khachhang"},
                {"⭐", "Tích điểm thưởng", "tichdiem"}
        });

        // DỊCH VỤ & BẢNG GIÁ
        addMenuSection(menuPanel, "DỊCH VỤ & BẢNG GIÁ", new String[][]{
                {"💰", "Bảng giá dịch vụ", "banggia"}
        });

        // ĐẶT SÂN
        addMenuSection(menuPanel, "ĐẶT SÂN", new String[][]{
                {"📅", "Lịch đặt sân", "lichsan"}
        });

        // THANH TOÁN
        addMenuSection(menuPanel, "THANH TOÁN", new String[][]{
                {"💳", "Thanh toán", "thanhtoan"},
                {"📋", "Lịch sử thanh toán", "lichsuthanhtoan"}
        });

        return menuPanel;
    }
    public DashboardPanel getDashboardPanel() {
        for (Component comp : rightPanel.getComponents()) {
            if (comp instanceof DashboardPanel) {
                return (DashboardPanel) comp;
            }
        }
        return null;
    }

    private void addMenuSection(JPanel panel, String title, String[][] items) {
        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(new Font("Arial", Font.BOLD, 13));
        lblTitle.setForeground(new Color(49, 166, 87));
        lblTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(lblTitle);
        panel.add(Box.createRigidArea(new Dimension(0, 10)));

        for (String[] item : items) {
            JButton menuBtn = new JButton(item[0] + " " + item[1]);
            menuBtn.setMaximumSize(new Dimension(230, 35));
            menuBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
            menuBtn.setBackground(Color.WHITE);
            menuBtn.setFocusPainted(false);
            menuBtn.setBorderPainted(false);
            menuBtn.setHorizontalAlignment(SwingConstants.LEFT);
            menuBtn.setFont(new Font("Arial", Font.PLAIN, 13));
            menuBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            menuBtn.addActionListener(e -> cardLayout.show(rightPanel, item[2]));
            panel.add(menuBtn);
            panel.add(Box.createRigidArea(new Dimension(0, 5)));
        }

        panel.add(Box.createRigidArea(new Dimension(0, 20)));
    }

    private void logout() {
        int confirm = JOptionPane.showConfirmDialog(this,
                "Bạn có chắc muốn đăng xuất?", "Đăng xuất", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            TaiKhoanController.Session.clear();
            new LoginForm().setVisible(true);
            dispose();
        }
    }
}