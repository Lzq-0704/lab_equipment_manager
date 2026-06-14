import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;
import java.text.SimpleDateFormat;

/**
 * 预约管理面板 - 申请/审批/借出/归还
 */
public class BookingPanel extends JPanel {
    private User currentUser;
    private JTable table;
    private DefaultTableModel tableModel;
    private JButton btnApply, btnApprove, btnReject, btnBorrow, btnReturn, btnCancel, btnEdit, btnRefresh;
    private JComboBox<String> cbFilter;

    public BookingPanel(User user) {
        this.currentUser = user;
        setLayout(new BorderLayout(5, 5));
        initUI();
        refreshTable();
    }

    private void initUI() {
        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        topPanel.add(new JLabel("筛选:"));
        cbFilter = new JComboBox<>(new String[]{"全部", "待审批", "已通过", "借出中", "已归还", "已拒绝", "已取消"});
        topPanel.add(cbFilter);
        JButton btnSearch = new JButton("查询");
        btnSearch.addActionListener(e -> refreshTable());
        topPanel.add(btnSearch);
        add(topPanel, BorderLayout.NORTH);

        tableModel = new DefaultTableModel() {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        };
        tableModel.setColumnIdentifiers(new String[]{"记录ID", "设备", "借用人", "申请时间", "借用日期", "归还日期", "状态", "审批人"});
        table = new JTable(tableModel);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel btnPanel = new JPanel();
        btnApply = new JButton("申请借用");
        btnCancel = new JButton("取消申请");
        btnEdit = new JButton("修改申请");
        btnApprove = new JButton("审批通过");
        btnReject = new JButton("拒绝");
        btnBorrow = new JButton("确认借出");
        btnReturn = new JButton("确认归还");
        btnRefresh = new JButton("刷新");

        btnApply.addActionListener(e -> showApplyDialog());
        btnCancel.addActionListener(e -> updateStatus("cancelled", "待审批", "已取消"));
        btnEdit.addActionListener(e -> showEditDialog());
        btnRefresh.addActionListener(e -> refreshTable());

        btnPanel.add(btnApply);
        btnPanel.add(btnCancel);
        btnPanel.add(btnEdit);
        btnPanel.add(btnRefresh);

        if (currentUser.roleId <= 2) {
            btnApprove.addActionListener(e -> updateStatus("approved", "待审批", "已通过"));
            btnReject.addActionListener(e -> updateStatus("rejected", "待审批", "已拒绝"));
            btnBorrow.addActionListener(e -> doBorrow());
            btnReturn.addActionListener(e -> showReturnDialog());
            btnPanel.add(btnApprove);
            btnPanel.add(btnReject);
            btnPanel.add(btnBorrow);
            btnPanel.add(btnReturn);
        }

        if (currentUser.roleId == 1) {
            JButton btnDelete = new JButton("删除记录");
            btnDelete.addActionListener(e -> deleteRecord());
            btnPanel.add(btnDelete);
        }

        add(btnPanel, BorderLayout.SOUTH);
    }

    public void refreshTable() {
        tableModel.setRowCount(0);
        StringBuilder sql = new StringBuilder(
            "SELECT br.*, u.username AS uname, d.dev_name, a.username AS aname " +
            "FROM BorrowRecord br " +
            "JOIN User u ON br.user_id = u.user_id " +
            "JOIN Device d ON br.dev_id = d.dev_id " +
            "LEFT JOIN User a ON br.approver_id = a.user_id WHERE 1=1"
        );

        // 普通用户只看自己的记录
        if (currentUser.roleId >= 3) {
            sql.append(" AND br.user_id = ").append(currentUser.userId);
        }

        String filter = (String) cbFilter.getSelectedItem();
        if (filter != null && !filter.equals("全部")) {
            String statusMap = switch (filter) {
                case "待审批" -> "'pending'";
                case "已通过" -> "'approved'";
                case "借出中" -> "'borrowed'";
                case "已归还" -> "'returned'";
                case "已拒绝" -> "'rejected'";
                case "已取消" -> "'cancelled'";
                default -> "''";
            };
            sql.append(" AND br.status = ").append(statusMap);
        }
        sql.append(" ORDER BY br.apply_time DESC");

        try (Connection conn = DBConnection.getInstance().getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql.toString())) {
            while (rs.next()) {
                tableModel.addRow(new Object[]{
                    rs.getInt("record_id"),
                    rs.getString("dev_name"),
                    rs.getString("uname"),
                    rs.getString("apply_time"),
                    rs.getString("borrow_date"),
                    rs.getString("return_date"),
                    translateStatus(rs.getString("status")),
                    rs.getString("aname") != null ? rs.getString("aname") : "-"
                });
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "查询失败: " + ex.getMessage());
        }
    }

    private String translateStatus(String s) {
        return switch (s) {
            case "pending" -> "待审批";
            case "approved" -> "已通过";
            case "borrowed" -> "借出中";
            case "returned" -> "已归还";
            case "rejected" -> "已拒绝";
            case "cancelled" -> "已取消";
            default -> s;
        };
    }

    private void showApplyDialog() {
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this), "申请借用设备", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setSize(400, 250);
        dialog.setLocationRelativeTo(this);
        JPanel panel = new JPanel(new GridLayout(4, 2, 5, 5));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        panel.add(new JLabel("选择设备:"));
        JComboBox<String> cbDevice = new JComboBox<>();
        loadAvailableDevices(cbDevice);
        panel.add(cbDevice);

        panel.add(new JLabel("借用日期:"));
        JTextField tfBorrow = new JTextField(new SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date()));
        panel.add(tfBorrow);

        panel.add(new JLabel("归还日期:"));
        JTextField tfReturn = new JTextField();
        panel.add(tfReturn);

        JButton btnSubmit = new JButton("提交申请");
        btnSubmit.addActionListener(e -> {
            String devInfo = (String) cbDevice.getSelectedItem();
            if (devInfo == null || devInfo.isEmpty()) { JOptionPane.showMessageDialog(dialog, "请选择设备"); return; }
            String err = validateDates(tfBorrow.getText().trim(), tfReturn.getText().trim());
            if (err != null) { JOptionPane.showMessageDialog(dialog, err); return; }
            int devId = Integer.parseInt(devInfo.split("-")[0].trim());
            String sql = "INSERT INTO BorrowRecord (user_id, dev_id, borrow_date, return_date, status) VALUES (?, ?, ?, ?, 'pending')";
            try (Connection conn = DBConnection.getInstance().getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, currentUser.userId);
                ps.setInt(2, devId);
                ps.setString(3, tfBorrow.getText().trim());
                ps.setString(4, tfReturn.getText().trim());
                ps.executeUpdate();
                dialog.dispose();
                refreshTable();
                JOptionPane.showMessageDialog(this, "申请已提交，等待审批");
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(dialog, "提交失败: " + ex.getMessage());
            }
        });
        panel.add(btnSubmit);
        dialog.add(panel);
        dialog.setVisible(true);
    }

    private String validateDates(String borrowStr, String returnStr) {
        if (borrowStr.isEmpty()) return "请填写借用日期";
        if (returnStr.isEmpty()) return "请填写归还日期";
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
        sdf.setLenient(false);
        try {
            java.util.Date borrow = sdf.parse(borrowStr);
            java.util.Date ret = sdf.parse(returnStr);
            java.util.Date today = sdf.parse(sdf.format(new java.util.Date()));
            if (borrow.before(today)) return "借用日期不能早于今天";
            if (ret.before(borrow)) return "归还日期不能早于借用日期";
            return null;
        } catch (Exception e) {
            return "日期格式错误，请使用 yyyy-MM-dd 格式";
        }
    }

    private void loadAvailableDevices(JComboBox<String> cb) {
        try (Connection conn = DBConnection.getInstance().getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT dev_id, dev_name FROM Device WHERE status='available' ORDER BY dev_id")) {
            while (rs.next()) {
                cb.addItem(rs.getInt("dev_id") + " - " + rs.getString("dev_name"));
            }
        } catch (SQLException ignored) {}
    }

    private void updateStatus(String newStatus, String expectedCN, String successMsg) {
        int row = table.getSelectedRow();
        if (row < 0) { JOptionPane.showMessageDialog(this, "请先选择一行"); return; }
        String currentCN = (String) tableModel.getValueAt(row, 6);
        if (!currentCN.equals(expectedCN)) {
            JOptionPane.showMessageDialog(this, "当前状态不是\"" + expectedCN + "\"，无法操作");
            return;
        }
        int id = (int) tableModel.getValueAt(row, 0);
        int confirm = JOptionPane.showConfirmDialog(this, "确认将记录 #" + id + " 状态更新为\"" + successMsg + "\"?", "确认", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;

        String sql = "UPDATE BorrowRecord SET status=?, approver_id=? WHERE record_id=?";
        try (Connection conn = DBConnection.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newStatus);
            ps.setInt(2, currentUser.userId);
            ps.setInt(3, id);
            ps.executeUpdate();
            refreshTable();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "操作失败: " + ex.getMessage());
        }
    }

    private void showReturnDialog() {
        int row = table.getSelectedRow();
        if (row < 0) { JOptionPane.showMessageDialog(this, "请先选择一行"); return; }
        String currentCN = (String) tableModel.getValueAt(row, 6);
        if (!currentCN.equals("借出中")) {
            JOptionPane.showMessageDialog(this, "只有借出中的设备才能归还");
            return;
        }
        int id = (int) tableModel.getValueAt(row, 0);
        int confirm = JOptionPane.showConfirmDialog(this, "确认设备已归还?", "归还确认", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;

        String sql = "UPDATE BorrowRecord SET status='returned', actual_return_time=NOW(), approver_id=? WHERE record_id=?";
        try (Connection conn = DBConnection.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, currentUser.userId);
            ps.setInt(2, id);
            ps.executeUpdate();
            // 同时将设备状态设为可用
            try (PreparedStatement ps2 = conn.prepareStatement(
                    "UPDATE Device SET status='available' WHERE dev_id=(SELECT dev_id FROM BorrowRecord WHERE record_id=?)")) {
                ps2.setInt(1, id);
                ps2.executeUpdate();
            }
            refreshTable();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "归还失败: " + ex.getMessage());
        }
    }

    private void doBorrow() {
        int row = table.getSelectedRow();
        if (row < 0) { JOptionPane.showMessageDialog(this, "请先选择一行"); return; }
        String currentCN = (String) tableModel.getValueAt(row, 6);
        if (!currentCN.equals("已通过")) {
            JOptionPane.showMessageDialog(this, "只有已通过的申请才能确认借出");
            return;
        }
        int id = (int) tableModel.getValueAt(row, 0);
        int confirm = JOptionPane.showConfirmDialog(this, "确认借出该设备?", "确认借出", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;

        Connection conn = null;
        try {
            conn = DBConnection.getInstance().getConnection();
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE BorrowRecord SET status='borrowed', approver_id=? WHERE record_id=?")) {
                ps.setInt(1, currentUser.userId);
                ps.setInt(2, id);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE Device SET status='borrowed' WHERE dev_id=(SELECT dev_id FROM BorrowRecord WHERE record_id=?)")) {
                ps.setInt(1, id);
                ps.executeUpdate();
            }
            conn.commit();
            refreshTable();
        } catch (SQLException ex) {
            try { if (conn != null) conn.rollback(); } catch (SQLException ignored) {}
            JOptionPane.showMessageDialog(this, "操作失败: " + ex.getMessage());
        } finally {
            try { if (conn != null) conn.setAutoCommit(true); } catch (SQLException ignored) {}
            DBConnection.close(null, conn);
        }
    }

    private void showEditDialog() {
        int row = table.getSelectedRow();
        if (row < 0) { JOptionPane.showMessageDialog(this, "请先选择一行"); return; }
        String currentCN = (String) tableModel.getValueAt(row, 6);
        if (!currentCN.equals("待审批")) {
            JOptionPane.showMessageDialog(this, "只能修改待审批的申请"); return;
        }
        if (currentUser.roleId >= 3) {
            String borrower = (String) tableModel.getValueAt(row, 2);
            if (!borrower.equals(currentUser.username)) {
                JOptionPane.showMessageDialog(this, "只能修改自己的申请"); return;
            }
        }
        int id = (int) tableModel.getValueAt(row, 0);
        String oldBorrow = (String) tableModel.getValueAt(row, 4);
        String oldReturn = (String) tableModel.getValueAt(row, 5);
        String oldDevName = (String) tableModel.getValueAt(row, 1);

        // 查询当前记录的 dev_id
        int oldDevId = 0;
        try (Connection conn = DBConnection.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT dev_id FROM BorrowRecord WHERE record_id=?")) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) oldDevId = rs.getInt("dev_id");
            rs.close();
        } catch (SQLException ignored) {}

        JDialog d = new JDialog(SwingUtilities.getWindowAncestor(this), "修改申请", Dialog.ModalityType.APPLICATION_MODAL);
        d.setSize(400, 250);
        d.setLocationRelativeTo(this);
        JPanel p = new JPanel(new GridLayout(4, 2, 5, 5));
        p.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        p.add(new JLabel("设备:"));
        JComboBox<String> cbDevice = new JComboBox<>();
        loadDevicesForEdit(cbDevice, oldDevId, oldDevName);
        cbDevice.setSelectedItem(cbDevice.getItemCount() > 0 ? cbDevice.getItemAt(0) : null);
        // 选中原设备
        for (int i = 0; i < cbDevice.getItemCount(); i++) {
            if (cbDevice.getItemAt(i).contains(oldDevName)) {
                cbDevice.setSelectedIndex(i);
                break;
            }
        }
        p.add(cbDevice);

        p.add(new JLabel("借用日期:"));
        JTextField tfBorrow = new JTextField(oldBorrow != null ? oldBorrow : ""); p.add(tfBorrow);
        p.add(new JLabel("归还日期:"));
        JTextField tfReturn = new JTextField(oldReturn != null ? oldReturn : ""); p.add(tfReturn);

        JButton btnSave = new JButton("保存");
        btnSave.addActionListener(e -> {
            String devInfo = (String) cbDevice.getSelectedItem();
            if (devInfo == null) { JOptionPane.showMessageDialog(d, "请选择设备"); return; }
            String err = validateDates(tfBorrow.getText().trim(), tfReturn.getText().trim());
            if (err != null) { JOptionPane.showMessageDialog(d, err); return; }
            int newDevId = Integer.parseInt(devInfo.split("-")[0].trim());
            String sql = "UPDATE BorrowRecord SET dev_id=?, borrow_date=?, return_date=? WHERE record_id=? AND status='pending'";
            try (Connection conn = DBConnection.getInstance().getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, newDevId);
                ps.setString(2, tfBorrow.getText().trim());
                ps.setString(3, tfReturn.getText().trim());
                ps.setInt(4, id);
                int n = ps.executeUpdate();
                if (n == 0) { JOptionPane.showMessageDialog(d, "状态已变更，无法修改"); return; }
                d.dispose();
                refreshTable();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(d, "修改失败: " + ex.getMessage());
            }
        });
        p.add(btnSave);
        d.add(p);
        d.setVisible(true);
    }

    private void loadDevicesForEdit(JComboBox<String> cb, int oldDevId, String oldDevName) {
        // 加载可用设备 + 原设备（可能已不可用）
        try (Connection conn = DBConnection.getInstance().getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT dev_id, dev_name FROM Device WHERE status='available' OR dev_id=" + oldDevId + " ORDER BY dev_id")) {
            while (rs.next()) {
                cb.addItem(rs.getInt("dev_id") + " - " + rs.getString("dev_name"));
            }
        } catch (SQLException ignored) {}
        if (cb.getItemCount() == 0) cb.addItem(oldDevId + " - " + oldDevName);
    }

    private void deleteRecord() {
        int row = table.getSelectedRow();
        if (row < 0) { JOptionPane.showMessageDialog(this, "请先选择一行"); return; }
        int id = (int) tableModel.getValueAt(row, 0);
        int confirm = JOptionPane.showConfirmDialog(this, "确认删除记录 #" + id + "?", "删除确认", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;
        try (Connection conn = DBConnection.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM BorrowRecord WHERE record_id=?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
            refreshTable();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "删除失败: " + ex.getMessage());
        }
    }
}
