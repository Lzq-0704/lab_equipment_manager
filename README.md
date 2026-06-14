# 实验室设备预约与借用管理系统

基于 Java Swing + MySQL 8.4 的桌面端实验室设备管理系统，支持设备预约、借用、归还全流程管理。

## 功能特性

- **用户与角色管理** — 注册、登录，超级管理员可动态提升/降级用户角色（普通用户 ↔ 管理员）
- **设备信息维护** — 新增、修改、删除、查询设备，支持按名称/类别/状态组合检索
- **预约借用全流程** — 申请 → 审批 → 借出 → 归还，完整状态跟踪
- **多维度统计查询** — 按设备类别、按用户统计借用次数，表格 + 柱状图展示
- **分层安全控制** — 数据库级两用户（只读/读写）+ 应用层角色权限拦截

## 状态流转

```
待审批 → 已通过 → 借出中 → 已归还
     ↘ 已取消        ↗ 已拒绝
```

## 技术栈

| 层 | 技术 |
|----|------|
| 数据库 | MySQL 8.4 |
| 界面 | Java Swing（JDK 内置）|
| 数据库驱动 | mysql-connector-j-8.0.33（JDBC）|
| JDK | Java 8+ |

## 项目结构

```
├── sql/
│   ├── init.sql              # 建库建表脚本（5 张表）
│   └── data.sql              # 测试数据 + 数据库用户
├── src/
│   ├── Main.java             # 程序入口
│   ├── DBConnection.java     # 数据库连接管理（单例，配置驱动）
│   ├── User.java             # 数据模型（POJO）
│   ├── LoginFrame.java       # 登录/注册窗口
│   ├── MainFrame.java        # 主界面（JTabbedPane 多面板）
│   ├── UserPanel.java        # 用户管理面板
│   ├── DevicePanel.java      # 设备管理面板
│   ├── BookingPanel.java     # 预约管理面板
│   └── StatsPanel.java       # 统计查询面板
├── lib/                      # JDBC 驱动（需自行下载）
├── db_config.properties      # 数据库连接配置（已加入 .gitignore）
├── db_config.properties.template  # 配置模板
└── .gitignore
```

## 快速开始

### 环境要求

- MySQL 8.0+
- Java 8+（需包含 Swing）
- JDBC 驱动：`mysql-connector-j-8.0.33.jar`

### 1. 初始化数据库

```bash
mysql -u root -p < sql/init.sql
mysql -u root -p < sql/data.sql
```

执行后创建 `equipment_booking` 数据库及两个用户：
- `query_user` — 仅 SELECT 权限
- `data_user` — SELECT、INSERT、UPDATE、DELETE 权限

### 2. 配置数据库连接

```bash
cp db_config.properties.template db_config.properties
# 编辑 db_config.properties 填入实际密码
```

### 3. 下载 JDBC 驱动

将 `mysql-connector-j-8.0.33.jar` 放入 `lib/` 目录。
下载地址：https://dev.mysql.com/downloads/connector/j/

### 4. 编译运行

```bash
# 编译
javac -cp "lib/mysql-connector-j-8.0.33.jar" -d out src/*.java

# 运行
java -cp "lib/mysql-connector-j-8.0.33.jar;out" Main
```

## 测试账号

| 角色 | 账号 | 密码 |
|------|------|------|
| 超级管理员 | admin001 | 123456 |
| 管理员 | admin002 | 123456 |
| 普通用户 | 2024001 | 123456 |

## 安全说明

- **SQL 注入防护**：全部使用 `PreparedStatement` 参数化查询
- **数据库层**：两个用户不同权限集（query_user / data_user）
- **应用层**：根据角色动态显示/隐藏按钮和面板
- **敏感信息**：数据库密码存放于 `db_config.properties`（已加入 `.gitignore`）
