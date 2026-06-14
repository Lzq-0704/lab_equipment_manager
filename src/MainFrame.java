import javax.swing.*;
import java.awt.*;

/**
 * 主界面 - 使用JTabbedPane实现多窗体切换
 */
public class MainFrame extends JFrame {
    private User currentUser;
    private JTabbedPane tabbedPane;
    private DevicePanel devicePanel;
    private BookingPanel bookingPanel;
    private UserPanel userPanel;
    private StatsPanel statsPanel;

    public MainFrame(User user) {
        this.currentUser = user;
        setTitle("实验室设备预约与借用管理系统 - 当前用户: " + user.username + " (" + user.roleName + ")");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1000, 700);
        setLocationRelativeTo(null);

        initUI();
    }

    private void initUI() {
        tabbedPane = new JTabbedPane();

        // 设备管理 (所有用户可查看)
        devicePanel = new DevicePanel(currentUser);
        tabbedPane.addTab("设备管理", devicePanel);

        // 预约管理 (所有用户可用)
        bookingPanel = new BookingPanel(currentUser);
        tabbedPane.addTab("预约管理", bookingPanel);

        // 用户管理 (仅 super_admin 和 admin)
        userPanel = new UserPanel(currentUser);
        if (currentUser.roleId <= 2) {
            tabbedPane.addTab("用户管理", userPanel);
        }

        // 统计查询
        statsPanel = new StatsPanel();
        tabbedPane.addTab("统计查询", statsPanel);

        add(tabbedPane, BorderLayout.CENTER);

        // 菜单栏 - 切换数据库用户
        JMenuBar menuBar = new JMenuBar();
        JMenu dbMenu = new JMenu("数据库");
        JMenuItem switchItem = new JMenuItem("切换至查询用户(只读)");
        switchItem.addActionListener(e -> switchDBUser());
        dbMenu.add(switchItem);
        menuBar.add(dbMenu);

        JLabel userLabel = new JLabel("  当前数据库: data_user (读写)  ");
        userLabel.setName("dbUserLabel");
        menuBar.add(Box.createHorizontalGlue());
        menuBar.add(userLabel);

        setJMenuBar(menuBar);
    }

    private void switchDBUser() {
        DBConnection db = DBConnection.getInstance();
        JLabel label = (JLabel) ((JMenuBar)getJMenuBar()).getComponent(2);
        if (db.isQueryUser()) {
            db.switchToDataUser();
            label.setText("  当前数据库: data_user (读写)  ");
        } else {
            db.switchToQueryUser();
            label.setText("  当前数据库: query_user (只读)  ");
        }
        JOptionPane.showMessageDialog(this, "数据库用户已切换");
        // 刷新当前面板
        Component c = tabbedPane.getSelectedComponent();
        if (c instanceof DevicePanel) ((DevicePanel)c).refreshTable();
        if (c instanceof BookingPanel) ((BookingPanel)c).refreshTable();
        if (c instanceof StatsPanel) ((StatsPanel)c).refreshData();
    }

    public User getCurrentUser() { return currentUser; }
}
