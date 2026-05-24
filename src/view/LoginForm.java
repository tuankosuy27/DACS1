package view;

import controller.TaiKhoanController;
import javax.swing.*;
import java.awt.*;

public class LoginForm extends JFrame {
    private JTextField txtUsername;
    private JPasswordField txtPassword;
    private TaiKhoanController controller;

    public LoginForm() {
        controller = new TaiKhoanController();

        setTitle("Đăng nhập - Quản lý sân Pickleball");
        setSize(400, 300);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setResizable(false);

        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(null);
        mainPanel.setBackground(new Color(49, 166, 87));

        JLabel lblTitle = new JLabel("HỆ THỐNG QUẢN LÝ SÂN PICKLEBALL", SwingConstants.CENTER);
        lblTitle.setBounds(20, 20, 360, 30);
        lblTitle.setFont(new Font("Arial", Font.BOLD, 14));
        lblTitle.setForeground(Color.WHITE);
        mainPanel.add(lblTitle);

        JPanel formPanel = new JPanel();
        formPanel.setBounds(50, 70, 300, 100);
        formPanel.setLayout(new GridLayout(2, 2, 10, 10));
        formPanel.setBackground(Color.WHITE);
        formPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        formPanel.add(new JLabel("Tên đăng nhập:"));
        txtUsername = new JTextField();
        formPanel.add(txtUsername);

        formPanel.add(new JLabel("Mật khẩu:"));
        txtPassword = new JPasswordField();
        formPanel.add(txtPassword);

        mainPanel.add(formPanel);

        JPanel btnPanel = new JPanel();
        btnPanel.setBounds(50, 190, 300, 60);
        btnPanel.setLayout(new GridLayout(2, 2, 10, 5));
        btnPanel.setBackground(new Color(49, 166, 87));

        JButton btnLogin = new JButton("Đăng nhập");
        JButton btnRegister = new JButton("Đăng ký");
        JButton btnExit = new JButton("Thoát");

        btnLogin.setBackground(new Color(0, 120, 0));
        btnLogin.setForeground(Color.BLACK);
        btnRegister.setBackground(new Color(0, 100, 0));
        btnRegister.setForeground(Color.black);
        btnExit.setBackground(new Color(150, 0, 0));
        btnExit.setForeground(Color.black);

        btnPanel.add(btnLogin);
        btnPanel.add(btnRegister);
        btnPanel.add(btnExit);

        mainPanel.add(btnPanel);
        add(mainPanel);

        btnLogin.addActionListener(e -> login());
        btnRegister.addActionListener(e -> {
            new RegisterForm().setVisible(true);
            dispose();
        });
        btnExit.addActionListener(e -> System.exit(0));
    }

    private void login() {
        String username = txtUsername.getText().trim();
        String password = new String(txtPassword.getPassword());

        if (username.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Vui lòng nhập đầy đủ thông tin!");
            return;
        }

        if (controller.login(username, password)) {
            JOptionPane.showMessageDialog(this, "Đăng nhập thành công!");
            new MainMenu().setVisible(true);
            dispose();
        } else {
            JOptionPane.showMessageDialog(this,
                    "Sai tên đăng nhập, mật khẩu hoặc tài khoản không có quyền truy cập!\n(Chỉ admin và nhân viên mới được đăng nhập)");
        }
    }
}