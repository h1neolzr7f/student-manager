# Student Information Manager

A compact Java coursework project that uses Swing for the desktop UI and JDBC/MySQL for student records. Its useful parts are the clear package split, parameterized SQL, and form validation.

![Swing UI rendered from the current source](docs/screenshots/student-manager.png)

> The current `StudentFrame` produced this image without a database connection or any student data.

[中文](README.md)

## Structure

- `StudentManagerApp`: entry point
- `ui/StudentFrame`: form and action feedback
- `dao/StudentDao`: JDBC reads and writes using `PreparedStatement`
- `config/DbConfig`: local file and environment configuration
- `model/Student`: data model

The source compiled successfully with a local JDK on 2026-09-01. Database CRUD was not presented as an end-to-end pass because the repository intentionally omits MySQL Connector/J and the verification environment had no project database.

## Run

1. Import `schema.sql` into MySQL.
2. Copy `db.properties.example` to the ignored `db.properties` and set local credentials.
3. Place MySQL Connector/J in `lib/`.
4. Run `.\run.ps1` from PowerShell.

`STUDENT_DB_URL`, `STUDENT_DB_USER`, and `STUDENT_DB_PASSWORD` can override the file configuration.

This repository is coursework, not a production-ready information system. It does not include migrations, pooling, a service layer, or automated database integration tests.

## License

[MIT](LICENSE)
