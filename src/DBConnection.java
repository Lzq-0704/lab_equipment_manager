import java.io.*;
import java.sql.*;
import java.util.Properties;

/**
 * 数据库连接管理 - 单例模式
 * 从 db_config.properties 读取配置
 * 支持切换 query_user / data_user 两种权限连接
 */
public class DBConnection {
    private static String url;
    private static String queryUser;
    private static String queryPass;
    private static String dataUser;
    private static String dataPass;

    private static DBConnection instance;
    private String currentUser;
    private String currentPass;

    private DBConnection() {}

    /** 从 db_config.properties 加载配置（在首次 getInstance 时自动调用） */
    public static synchronized DBConnection getInstance() {
        if (instance == null) {
            loadConfig();
            instance = new DBConnection();
            instance.currentUser = dataUser;
            instance.currentPass = dataPass;
        }
        return instance;
    }

    private static void loadConfig() {
        Properties props = new Properties();
        // 先尝试从项目根目录加载
        try (InputStream in = new FileInputStream("db_config.properties")) {
            props.load(in);
        } catch (IOException e) {
            // fallback: 从 classpath 加载
            try (InputStream in = DBConnection.class.getResourceAsStream("/db_config.properties")) {
                if (in != null) props.load(in);
            } catch (IOException ignored) {}
        }

        String host = props.getProperty("db.host", "localhost");
        String port = props.getProperty("db.port", "3306");
        String db   = props.getProperty("db.name", "equipment_booking");
        String ssl  = props.getProperty("jdbc.useSSL", "false");
        String tz   = props.getProperty("jdbc.timezone", "Asia/Shanghai");
        String enc  = props.getProperty("jdbc.encoding", "UTF-8");

        url = String.format("jdbc:mysql://%s:%s/%s?useSSL=%s&serverTimezone=%s&characterEncoding=%s",
                host, port, db, ssl, tz, enc);
        queryUser = props.getProperty("query.user", "query_user");
        queryPass = props.getProperty("query.password", "query123");
        dataUser  = props.getProperty("data.user", "data_user");
        dataPass  = props.getProperty("data.password", "data123");
    }

    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, currentUser, currentPass);
    }

    public void switchToQueryUser() { currentUser = queryUser; currentPass = queryPass; }
    public void switchToDataUser()  { currentUser = dataUser;  currentPass = dataPass; }
    public boolean isQueryUser()    { return queryUser.equals(currentUser); }

    public static void close(ResultSet rs, Statement st, Connection conn) {
        try { if (rs != null) rs.close(); } catch (SQLException ignored) {}
        try { if (st != null) st.close(); } catch (SQLException ignored) {}
        try { if (conn != null) conn.close(); } catch (SQLException ignored) {}
    }

    public static void close(Statement st, Connection conn) {
        close(null, st, conn);
    }
}
