# System Architecture (`student-manager`)

```mermaid
flowchart LR
    UI["Swing UI (StudentFrame · --demo 零库演示)"] --> SVC["Service Layer (StudentService · 校验/统计/防注入 CSV 导出)"]
    UI --> REPO["StudentRepository Interface"]
    SVC --> REPO
    REPO --> JDBC["StudentDao (JDBC PreparedStatement + ESCAPE LIKE)"]
    REPO --> MEM["InMemoryStudentRepository (ConcurrentSkipListMap · 单测与演示)"]
    JDBC --> MYSQL["MySQL 8.0 (docker-compose.yml 自动建表)"]
```

## 工程升级亮点

- **清晰分层与依赖倒置**：抽出 `StudentRepository` 接口 + `StudentService` 领域校验层，使业务规则与持久化解耦，既支持 MySQL JDBC，又支持零数据库 `--demo` 演示与毫秒级自动化单测。
- **安全加固**：全链路 `PreparedStatement` 参数化 + `LIKE` 通配符转义；CSV 导出自动中和 `= + - @` 电子表格公式注入并遵循 RFC-4180 转义。
- **一键构建与测试**：`make test` 编译并执行完整单元/安全/10,000 条记录性能基准，`make db-up` 一键拉起预建表的 MySQL 8.0 容器。
