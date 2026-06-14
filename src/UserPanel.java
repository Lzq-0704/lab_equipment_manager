import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;

/**
 * 用户管理面板 - 查看用户、提升/降级角色
 */
public class UserPanel extends JPanel {
    private User currentUser;
    private JTable table;
    private DefaultTableModel tableModel;
    private JButton btnPromote, btnDemote, btnRefresh;

    public UserPanel(User user) {
        this.currentUser = user;
        setLayout(new BorderLayout(5, 5));
        initUI();
        refreshTable();
    }

    private void initUI() {
        tableModel = new DefaultTableModel() {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        };
        tableModel.setColumnIdentifiers(new String[]{"ID", "学号", "姓名", "角色", "电话", "创建时间"});
        table = new JTable(tableModel);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel btnPanel = new JPanel();
        btnRefresh = new JButton("刷新");
        btnRefresh.addActionListener(e -> refreshTable());
        btnPanel.add(btnRefresh);

        // 只有 super_admin 可以操作角色
        if (currentUser.roleId == 1) {
            btnPromote = new JButton("提升为管理员");
            btnDemote = new JButton("降级为普通用户");
            btnPromote.addActionListener(e -> changeRole(2, "admin"));
            btnDemote.addActionListener(e -> changeRole(3, "user"));
            btnPanel.add(btnPromote);
            btnPanel.add(btnDemote);
        }

        add(btnPanel, BorderLayout.SOUTH);
    }

    public void refreshTable() {
        tableModel.setRowCount(0);
        String sql = "SELECT u.*, r.role_name FROM User u JOIN Role r ON u.role_id = r.role_id ORDER BY u.user_id";
        try (Connection conn = DBConnection.getInstance().getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                tableModel.addRow(new Object[]{
                    rs.getInt("user_id"),
                    rs.getString("user_no"),
                    rs.getString("username"),
                    rs.getString("role_name"),
                    rs.getString("phone"),
                    rs.getString("created_at")
                });
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "查询失败: " + ex.getMessage());
        }
    }

    private void changeRole(int newRoleId, String roleName) {
        int row = table.getSelectedRow();
        if (row < 0) { JOptionPane.showMessageDialog(this, "请先选择一行"); return; }
        int userId = (int) tableModel.getValueAt(row, 0);
        String username = (String) tableModel.getValueAt(row, 2);

        // 不能操作自己
        if (userId == currentUser.userId) {
            JOptionPane.showMessageDialog(this, "不能更改自己的角色");
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this, "确认将 \"" + username + "\" 的角色改为 " + roleName + "?", "角色变更", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;

        String sql = "UPDATE User SET role_id=? WHERE user_id=?";
        try (Connection conn = DBConnection.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, newRoleId);
            ps.setInt(2, userId);
            ps.executeUpdate();
            refreshTable();
            JOptionPane.showMessageDialog(this, "角色已更新");
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "操作失败: " + ex.getMessage());
        }
    }
}
