import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;

/**
 * 统计查询面板 - 按设备类别统计 + 按用户借用频率统计
 */
public class StatsPanel extends JPanel {
    private JTable table;
    private DefaultTableModel tableModel;
    private JComboBox<String> cbStatsType;
    private JPanel chartPanel;

    public StatsPanel() {
        setLayout(new BorderLayout(5, 5));
        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        topPanel.add(new JLabel("统计维度:"));
        cbStatsType = new JComboBox<>(new String[]{"按设备类别统计借用次数", "按用户统计借用频率"});
        JButton btnQuery = new JButton("查询");
        btnQuery.addActionListener(e -> refreshData());
        topPanel.add(cbStatsType);
        topPanel.add(btnQuery);
        add(topPanel, BorderLayout.NORTH);

        tableModel = new DefaultTableModel() {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        };
        table = new JTable(tableModel);
        table.setFillsViewportHeight(true);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, new JScrollPane(table), new JPanel());
        split.setResizeWeight(0.6);

        chartPanel = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                drawChart(g);
            }
        };
        chartPanel.setPreferredSize(new Dimension(800, 200));
        split.setBottomComponent(new JScrollPane(chartPanel));

        add(split, BorderLayout.CENTER);
        refreshData();
    }

    public void refreshData() {
        String selected = (String) cbStatsType.getSelectedItem();
        if (selected == null) return;
        if (selected.contains("设备类别")) {
            loadCategoryStats();
        } else {
            loadUserStats();
        }
        chartPanel.repaint();
    }

    private void loadCategoryStats() {
        tableModel.setRowCount(0);
        tableModel.setColumnIdentifiers(new String[]{"设备类别", "借用次数", "涉及设备数"});
        String sql = "SELECT c.cat_name, COUNT(br.record_id) AS cnt, COUNT(DISTINCT br.dev_id) AS dev_cnt " +
                     "FROM Category c " +
                     "LEFT JOIN Device d ON c.cat_id = d.cat_id " +
                     "LEFT JOIN BorrowRecord br ON d.dev_id = br.dev_id " +
                     "GROUP BY c.cat_id, c.cat_name ORDER BY cnt DESC";
        try (Connection conn = DBConnection.getInstance().getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                tableModel.addRow(new Object[]{
                    rs.getString("cat_name"),
                    rs.getInt("cnt"),
                    rs.getInt("dev_cnt")
                });
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "统计失败: " + ex.getMessage());
        }
    }

    private void loadUserStats() {
        tableModel.setRowCount(0);
        tableModel.setColumnIdentifiers(new String[]{"用户名", "借用次数", "学号/工号"});
        String sql = "SELECT u.username, u.user_no, COUNT(br.record_id) AS cnt " +
                     "FROM User u LEFT JOIN BorrowRecord br ON u.user_id = br.user_id " +
                     "GROUP BY u.user_id, u.username, u.user_no ORDER BY cnt DESC";
        try (Connection conn = DBConnection.getInstance().getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                tableModel.addRow(new Object[]{
                    rs.getString("username"),
                    rs.getInt("cnt"),
                    rs.getString("user_no")
                });
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "统计失败: " + ex.getMessage());
        }
    }

    private void drawChart(Graphics g) {
        Graphics2D g2 = (Graphics2D) g;
        int w = chartPanel.getWidth() - 40;
        int h = chartPanel.getHeight() - 40;
        if (w < 50 || h < 30) return;

        g2.setColor(Color.WHITE);
        g2.fillRect(0, 0, chartPanel.getWidth(), chartPanel.getHeight());

        int rows = tableModel.getRowCount();
        if (rows == 0) {
            g2.setColor(Color.GRAY);
            g2.drawString("暂无数据", 20, 30);
            return;
        }

        // 找最大值
        double maxVal = 0;
        for (int i = 0; i < rows; i++) {
            double val = ((Number) tableModel.getValueAt(i, 1)).doubleValue();
            if (val > maxVal) maxVal = val;
        }
        if (maxVal == 0) maxVal = 1;

        int barWidth = Math.min(60, w / rows - 5);
        int x0 = 30;
        int y0 = h;

        g2.setColor(Color.BLACK);
        // Y轴
        g2.drawLine(x0, 10, x0, y0);
        // X轴
        g2.drawLine(x0, y0, x0 + w, y0);

        g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
        for (int i = 0; i < rows && i < 10; i++) {
            double val = ((Number) tableModel.getValueAt(i, 1)).doubleValue();
            int barH = (int) (val / maxVal * (h - 30));
            int x = x0 + 10 + i * (barWidth + 10);

            // 渐变柱状图
            g2.setColor(new Color(66, 133, 244));
            g2.fillRect(x, y0 - barH, barWidth, barH);
            g2.setColor(new Color(30, 30, 30));
            g2.drawRect(x, y0 - barH, barWidth, barH);

            // 标签
            String label = tableModel.getValueAt(i, 0).toString();
            if (label.length() > 6) label = label.substring(0, 6) + "..";
            g2.drawString(label, x, y0 + 15);
            g2.drawString(String.valueOf((int) val), x + barWidth / 2 - 5, y0 - barH - 3);
        }
    }
}
