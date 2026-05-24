package view;

import javax.swing.*;
import java.awt.*;

public class TaoDonMoiPanel extends JPanel {
    public TaoDonMoiPanel() {
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JLabel title = new JLabel("TẠO ĐƠN MỚI / DỊCH VỤ");
        title.setFont(new Font("Arial", Font.BOLD, 20));
        add(title, BorderLayout.NORTH);

        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.addTab("🎾 Đặt sân mới", new DatSanPanel());
        tabbedPane.addTab("🏸 Thuê vợt/bóng", new ThueVotPanel());
        tabbedPane.addTab("🥤 Mua nước giải khát", new MuaNuocPanel());

        add(tabbedPane, BorderLayout.CENTER);
    }
}