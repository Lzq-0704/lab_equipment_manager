import javax.swing.*;
import java.awt.*;
import java.sql.*;

/**
 * 登录窗口
 */
public class LoginFrame extends JDialog {
    private JTextField tfUserNo;
    private JPasswordField pfPassword;
    private boolean loginSuccess = false;
    private User loginUser;

    public LoginFrame(Frame parent) {
        super(parent, "系统登录", true);
        initUI();
        setSize(350, 220);
        setLocationRelativeTo(parent);
    }

    private void initUI() {
        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);

        gbc.gridx = 0; gbc.gridy = 0;
        panel.add(new JLabel("学号/工号:"), gbc);
        gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL;
        tfUserNo = new JTextField(15);
        panel.add(tfUserNo, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.fill = GridBagConstraints.NONE;
        panel.add(new JLabel("密码:"), gbc);
        gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL;
        pfPassword = new JPasswordField(15);
        panel.add(pfPassword, gbc);

        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 2; gbc.fill = GridBagConstraints.NONE;
        JPanel btnPanel = new JPanel();
        JButton btnLogin = new JButton("登录");
        JButton btnRegister = new JButton("注册");
        JButton btnCancel = new JButton("取消");
        btnPanel.add(btnLogin);
        btnPanel.add(btnRegister);
        btnPanel.add(btnCancel);
        panel.add(btnPanel, gbc);

        btnLogin.addActionListener(e -> doLogin());
        btnRegister.addActionListener(e -> showRegisterDialog());
        btnCancel.addActionListener(e -> dispose());
        getRootPane().setDefaultButton(btnLogin);

        add(panel);
    }

    private void doLogin() {
        String userNo = tfUserNo.getText().trim();
        String password = new String(pfPassword.getPassword());
        if (userNo.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this, "请输入学号/工号和密码");
            return;
        }

        String sql = "SELECT u.*, r.role_name FROM User u JOIN Role r ON u.role_id = r.role_id WHERE u.user_no = ? AND u.password = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBConnection.getInstance().getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, userNo);
            ps.setString(2, password);
            rs = ps.executeQuery();
            if (rs.next()) {
                loginUser = new User();
                loginUser.userId = rs.getInt("user_id");
                loginUser.userNo = rs.getString("user_no");
                loginUser.username = rs.getString("username");
                loginUser.roleId = rs.getInt("role_id");
                loginUser.roleName = rs.getString("role_name");
                loginUser.phone = rs.getString("phone");
                loginSuccess = true;
                dispose();
            } else {
                JOptionPane.showMessageDialog(this, "学号/工号或密码错误");
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "登录失败: " + ex.getMessage());
        } finally {
            DBConnection.close(rs, ps, conn);
        }
    }

    private void showRegisterDialog() {
        JDialog d = new JDialog(this, "用户注册", true);
        d.setSize(350, 280);
        d.setLocationRelativeTo(this);
        JPanel p = new JPanel(new GridLayout(6, 2, 5, 5));
        p.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        p.add(new JLabel("学号/工号:"));
        JTextField tfNo = new JTextField(); p.add(tfNo);
        p.add(new JLabel("姓名:"));
        JTextField tfName = new JTextField(); p.add(tfName);
        p.add(new JLabel("密码:"));
        JPasswordField pfPwd = new JPasswordField(); p.add(pfPwd);
        p.add(new JLabel("确认密码:"));
        JPasswordField pfPwd2 = new JPasswordField(); p.add(pfPwd2);
        p.add(new JLabel("电话:"));
        JTextField tfPhone = new JTextField(); p.add(tfPhone);

        JButton btnSubmit = new JButton("注册");
        btnSubmit.addActionListener(e -> {
            String no = tfNo.getText().trim();
            String name = tfName.getText().trim();
            String pwd = new String(pfPwd.getPassword());
            String pwd2 = new String(pfPwd2.getPassword());
            String phone = tfPhone.getText().trim();
            if (no.isEmpty() || name.isEmpty() || pwd.isEmpty()) {
                JOptionPane.showMessageDialog(d, "请填写完整信息"); return;
            }
            if (!pwd.equals(pwd2)) {
                JOptionPane.showMessageDialog(d, "两次密码不一致"); return;
            }
            String sql = "INSERT INTO User (user_no, username, password, role_id, phone) VALUES (?, ?, ?, 3, ?)";
            try (Connection conn = DBConnection.getInstance().getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, no);
                ps.setString(2, name);
                ps.setString(3, pwd);
                ps.setString(4, phone.isEmpty() ? null : phone);
                ps.executeUpdate();
                JOptionPane.showMessageDialog(d, "注册成功，请登录");
                d.dispose();
            } catch (SQLException ex) {
                String msg = ex.getMessage();
                if (msg.contains("Duplicate")) msg = "学号/工号已存在";
                JOptionPane.showMessageDialog(d, "注册失败: " + msg);
            }
        });
        p.add(btnSubmit);
        d.add(p);
        d.setVisible(true);
    }

    public boolean isLoginSuccess() { return loginSuccess; }
    public User getLoginUser() { return loginUser; }
}
