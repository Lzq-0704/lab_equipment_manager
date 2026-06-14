import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;
import java.util.Vector;

/**
 * 设备管理面板 - 查询/新增/修改/删除设备
 */
public class DevicePanel extends JPanel {
    private User currentUser;
    private JTable table;
    private DefaultTableModel tableModel;
    private JTextField tfSearch;
    private JComboBox<String> cbCategory, cbStatus;
    private JButton btnAdd, btnEdit, btnDelete, btnRefresh;

    public DevicePanel(User user) {
        this.currentUser = user;
        setLayout(new BorderLayout(5, 5));
        initUI();
        refreshTable();
    }

    private void initUI() {
        // 搜索面板
        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        searchPanel.add(new JLabel("设备名称:"));
        tfSearch = new JTextField(15);
        searchPanel.add(tfSearch);

        searchPanel.add(new JLabel("类别:"));
        cbCategory = new JComboBox<>();
        cbCategory.addItem("全部");
        loadCategories();
        searchPanel.add(cbCategory);

        searchPanel.add(new JLabel("状态:"));
        cbStatus = new JComboBox<>(new String[]{"全部", "available", "borrowed", "maintenance"});
        searchPanel.add(cbStatus);

        JButton btnSearch = new JButton("查询");
        btnSearch.addActionListener(e -> refreshTable());
        searchPanel.add(btnSearch);

        add(searchPanel, BorderLayout.NORTH);

        // 表格
        tableModel = new DefaultTableModel() {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        };
        tableModel.setColumnIdentifiers(new String[]{"ID", "名称", "类别", "规格", "状态", "存放地点", "添加时间"});
        table = new JTable(tableModel);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        add(new JScrollPane(table), BorderLayout.CENTER);

        // 按钮面板
        JPanel btnPanel = new JPanel();
        btnRefresh = new JButton("刷新");
        btnAdd = new JButton("新增");
        btnEdit = new JButton("修改");
        btnDelete = new JButton("删除");

        btnRefresh.addActionListener(e -> refreshTable());
        btnAdd.addActionListener(e -> showDeviceDialog(null));
        btnEdit.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row < 0) { JOptionPane.showMessageDialog(this, "请先选择一行"); return; }
            showDeviceDialog(getDeviceFromRow(row));
        });
        btnDelete.addActionListener(e -> deleteDevice());

        btnPanel.add(btnRefresh);
        // 非查询用户才能增删改
        if (currentUser.roleId <= 2) {
            btnPanel.add(btnAdd);
            btnPanel.add(btnEdit);
            btnPanel.add(btnDelete);
        }
        add(btnPanel, BorderLayout.SOUTH);
    }

    private void loadCategories() {
        try (Connection conn = DBConnection.getInstance().getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT cat_name FROM Category ORDER BY cat_id")) {
            while (rs.next()) cbCategory.addItem(rs.getString("cat_name"));
        } catch (SQLException ignored) {}
    }

    private Device getDeviceFromRow(int row) {
        Device d = new Device();
        d.devId = (int) tableModel.getValueAt(row, 0);
        d.devName = (String) tableModel.getValueAt(row, 1);
        d.catName = (String) tableModel.getValueAt(row, 2);
        d.specification = (String) tableModel.getValueAt(row, 3);
        d.status = (String) tableModel.getValueAt(row, 4);
        d.location = (String) tableModel.getValueAt(row, 5);
        return d;
    }

    public void refreshTable() {
        tableModel.setRowCount(0);
        String sql = "SELECT d.*, c.cat_name FROM Device d JOIN Category c ON d.cat_id = c.cat_id WHERE 1=1";
        if (!tfSearch.getText().trim().isEmpty()) {
            sql += " AND d.dev_name LIKE '%" + tfSearch.getText().trim() + "%'";
        }
        if (cbCategory.getSelectedIndex() > 0) {
            sql += " AND c.cat_name = '" + cbCategory.getSelectedItem() + "'";
        }
        if (cbStatus.getSelectedIndex() > 0) {
            sql += " AND d.status = '" + cbStatus.getSelectedItem() + "'";
        }
        sql += " ORDER BY d.dev_id";

        try (Connection conn = DBConnection.getInstance().getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                tableModel.addRow(new Object[]{
                    rs.getInt("dev_id"),
                    rs.getString("dev_name"),
                    rs.getString("cat_name"),
                    rs.getString("specification"),
                    rs.getString("status"),
                    rs.getString("location"),
                    rs.getString("add_time")
                });
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "查询失败: " + ex.getMessage());
        }
    }

    private void showDeviceDialog(Device device) {
        boolean isNew = (device == null);
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this), isNew ? "新增设备" : "修改设备", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setSize(400, 300);
        dialog.setLocationRelativeTo(this);

        JPanel panel = new JPanel(new GridLayout(6, 2, 5, 5));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        panel.add(new JLabel("设备名称:"));
        JTextField tfName = new JTextField(isNew ? "" : device.devName);
        panel.add(tfName);

        panel.add(new JLabel("类别:"));
        JComboBox<String> cbCat = new JComboBox<>();
        loadCategoriesInto(cbCat);
        if (!isNew) cbCat.setSelectedItem(device.catName);
        panel.add(cbCat);

        panel.add(new JLabel("规格型号:"));
        JTextField tfSpec = new JTextField(isNew ? "" : device.specification);
        panel.add(tfSpec);

        panel.add(new JLabel("状态:"));
        JComboBox<String> cbStat = new JComboBox<>(new String[]{"available", "borrowed", "maintenance"});
        if (!isNew) cbStat.setSelectedItem(device.status);
        panel.add(cbStat);

        panel.add(new JLabel("存放地点:"));
        JTextField tfLoc = new JTextField(isNew ? "" : device.location);
        panel.add(tfLoc);

        panel.add(new JLabel(""));
        JButton btnSave = new JButton("保存");
        btnSave.addActionListener(e -> {
            if (isNew) addDevice(tfName.getText(), (String)cbCat.getSelectedItem(), tfSpec.getText(), (String)cbStat.getSelectedItem(), tfLoc.getText(), dialog);
            else updateDevice(device.devId, tfName.getText(), (String)cbCat.getSelectedItem(), tfSpec.getText(), (String)cbStat.getSelectedItem(), tfLoc.getText(), dialog);
        });
        panel.add(btnSave);

        dialog.add(panel);
        dialog.setVisible(true);
    }

    private void loadCategoriesInto(JComboBox<String> cb) {
        try (Connection conn = DBConnection.getInstance().getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT cat_name FROM Category ORDER BY cat_id")) {
            while (rs.next()) cb.addItem(rs.getString("cat_name"));
        } catch (SQLException ignored) {}
    }

    private void addDevice(String name, String catName, String spec, String status, String loc, JDialog dialog) {
        String sql = "INSERT INTO Device (dev_name, cat_id, specification, status, location) VALUES (?, (SELECT cat_id FROM Category WHERE cat_name=?), ?, ?, ?)";
        try (Connection conn = DBConnection.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, catName);
            ps.setString(3, spec);
            ps.setString(4, status);
            ps.setString(5, loc);
            ps.executeUpdate();
            dialog.dispose();
            refreshTable();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(dialog, "新增失败: " + ex.getMessage());
        }
    }

    private void updateDevice(int id, String name, String catName, String spec, String status, String loc, JDialog dialog) {
        String sql = "UPDATE Device SET dev_name=?, cat_id=(SELECT cat_id FROM Category WHERE cat_name=?), specification=?, status=?, location=? WHERE dev_id=?";
        try (Connection conn = DBConnection.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, catName);
            ps.setString(3, spec);
            ps.setString(4, status);
            ps.setString(5, loc);
            ps.setInt(6, id);
            ps.executeUpdate();
            dialog.dispose();
            refreshTable();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(dialog, "修改失败: " + ex.getMessage());
        }
    }

    private void deleteDevice() {
        int row = table.getSelectedRow();
        if (row < 0) { JOptionPane.showMessageDialog(this, "请先选择一行"); return; }
        String name = (String) tableModel.getValueAt(row, 1);
        int confirm = JOptionPane.showConfirmDialog(this, "确认删除设备 \"" + name + "\"?", "删除确认", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;

        int id = (int) tableModel.getValueAt(row, 0);
        try (Connection conn = DBConnection.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM Device WHERE dev_id=?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
            refreshTable();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "删除失败: " + ex.getMessage());
        }
    }
}
