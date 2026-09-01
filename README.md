# 学生信息管理系统

一个小型 Java 课程实验：使用 Swing 构建桌面界面，通过 JDBC 和 MySQL 管理学生记录。项目规模不大，重点是清楚展示分层、参数化 SQL 和输入校验。

![Swing 界面（由当前代码本地渲染）](docs/screenshots/student-manager.png)

> 截图由当前 `StudentFrame` 直接渲染，未连接数据库，也没有填入测试或真实学生信息。

[English](README_EN.md)

## 代码结构

```text
StudentManagerApp     程序入口
ui/StudentFrame       Swing 表单与操作反馈
dao/StudentDao        JDBC 查询和写入
config/DbConfig       文件或环境变量配置
model/Student         领域数据对象
```

功能包括新增、修改、按学号删除、查询全部记录，以及筛选成年学生。DAO 使用 `PreparedStatement`，数据库连接信息从环境变量或本地 `db.properties` 读取。

## 当前可验证状态

2026-09-01 使用 JDK 对 `src/` 下全部 Java 源文件完成编译。截图也来自同一份源码。由于仓库不包含 MySQL Connector/J，且验证环境没有项目数据库，本次没有声称 JDBC 增删改查已经端到端通过。

## 运行

需要 JDK 8+ 和 MySQL：

1. 导入 `schema.sql`。
2. 将 `db.properties.example` 复制为 `db.properties` 并填写本机连接信息；该文件不应提交。
3. 将 MySQL Connector/J 放到 `lib/`，例如 `lib/mysql-connector-j.jar`。
4. 执行：

```powershell
.\run.ps1
```

也可以使用环境变量 `STUDENT_DB_URL`、`STUDENT_DB_USER` 和 `STUDENT_DB_PASSWORD` 覆盖配置。

## 项目定位

这是用于说明 Java 基础、Swing 事件处理和 JDBC 资源管理的课程项目。它没有迁移工具、连接池、服务层或自动化数据库测试，不应包装成完整生产系统。

## License

[MIT](LICENSE)
