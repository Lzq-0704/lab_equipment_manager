import javax.swing.*;
import java.awt.*;

/**
 * 实验室设备预约与借用管理系统 - 启动入口
 */
public class Main {
    public static void main(String[] args) {
        // 设置系统外观
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}

        EventQueue.invokeLater(() -> {
            // 加载JDBC驱动
            try {
                Class.forName("com.mysql.cj.jdbc.Driver");
            } catch (ClassNotFoundException e) {
                JOptionPane.showMessageDialog(null, "数据库驱动加载失败: " + e.getMessage());
                System.exit(1);
                return;
            }

            // 显示登录窗口
            JFrame tempFrame = new JFrame();
            tempFrame.setUndecorated(true);
            tempFrame.setVisible(true);
            tempFrame.setLocationRelativeTo(null);

            LoginFrame login = new LoginFrame(tempFrame);
            login.setVisible(true);
            tempFrame.dispose();

            if (login.isLoginSuccess()) {
                User user = login.getLoginUser();
                MainFrame mainFrame = new MainFrame(user);
                mainFrame.setVisible(true);
            } else {
                System.exit(0);
            }
        });
    }
}
