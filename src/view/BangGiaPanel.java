package view;

import util.PriceUtil;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

public class BangGiaPanel extends JPanel {

    public BangGiaPanel() {
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        initComponents();
    }

    private void initComponents() {
        JLabel lblTitle = new JLabel("BẢNG GIÁ DỊCH VỤ PICKLEBALL");
        lblTitle.setFont(new Font("Arial", Font.BOLD, 20));
        add(lblTitle, BorderLayout.NORTH);

        String[] cols = {"DỊCH VỤ", "ĐƠN VỊ", "GIÁ", "GHI CHÚ"};
        DefaultTableModel model = new DefaultTableModel(cols, 0);

        model.addRow(new Object[]{"Thuê sân Pickleball", "1 giờ", PriceUtil.formatMoney(120000), "Giờ vàng: 18h-22h +20%"});
        model.addRow(new Object[]{"Thuê vợt Pickleball", "1 cái/giờ", PriceUtil.formatMoney(60000), "Đặt cọc 200,000đ"});
        model.addRow(new Object[]{"Thuê bóng Pickleball", "1 quả/giờ", PriceUtil.formatMoney(30000), "Bao gồm 3 quả"});
        model.addRow(new Object[]{"RedBull", "1 lon", PriceUtil.formatMoney(15000), ""});
        model.addRow(new Object[]{"Revive", "1 chai", PriceUtil.formatMoney(12000), ""});
        model.addRow(new Object[]{"Pocari", "1 chai", PriceUtil.formatMoney(13000), ""});
        model.addRow(new Object[]{"Sting", "1 chai", PriceUtil.formatMoney(10000), ""});
        model.addRow(new Object[]{"Nước suối", "1 chai", PriceUtil.formatMoney(8000), ""});

        JTable table = new JTable(model);
        table.setRowHeight(35);
        table.getTableHeader().setFont(new Font("Arial", Font.BOLD, 12));
        table.getTableHeader().setBackground(new Color(49, 166, 87));
        table.getTableHeader().setForeground(Color.WHITE);

        JScrollPane scrollPane = new JScrollPane(table);
        add(scrollPane, BorderLayout.CENTER);
    }
}