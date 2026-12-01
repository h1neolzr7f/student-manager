package com.tzz.student.dao;

import com.tzz.student.config.DbConfig;
import com.tzz.student.model.Student;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class StudentDao implements StudentRepository {
    private final DbConfig config;

    public StudentDao(DbConfig config) {
        this.config = config;
    }

    @Override
    public void insert(Student student) throws SQLException {
        String sql = "INSERT INTO student (id, name, sex, age, dept, address) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection connection = open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bindStudent(statement, student);
            statement.executeUpdate();
        }
    }

    @Override
    public void update(Student student) throws SQLException {
        String sql = "UPDATE student SET name = ?, sex = ?, age = ?, dept = ?, address = ? WHERE id = ?";
        try (Connection connection = open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, student.getName());
            statement.setString(2, student.getSex());
            statement.setInt(3, student.getAge());
            statement.setString(4, student.getDept());
            statement.setString(5, student.getAddress());
            statement.setString(6, student.getId());
            if (statement.executeUpdate() == 0) {
                throw new SQLException("未找到学号：" + student.getId());
            }
        }
    }

    @Override
    public void deleteById(String id) throws SQLException {
        String sql = "DELETE FROM student WHERE id = ?";
        try (Connection connection = open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, id);
            if (statement.executeUpdate() == 0) {
                throw new SQLException("未找到学号：" + id);
            }
        }
    }

    @Override
    public Optional<Student> findById(String id) throws SQLException {
        String sql = "SELECT id, name, sex, age, dept, address FROM student WHERE id = ?";
        try (Connection connection = open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    @Override
    public List<Student> findAll() throws SQLException {
        return query("SELECT id, name, sex, age, dept, address FROM student ORDER BY id", null);
    }

    @Override
    public List<Student> findOlderThan(int age) throws SQLException {
        return query("SELECT id, name, sex, age, dept, address FROM student WHERE age > ? ORDER BY id", age);
    }

    @Override
    public List<Student> searchByKeyword(String keyword) throws SQLException {
        if (keyword == null || keyword.trim().isEmpty()) {
            return findAll();
        }
        String escaped = keyword.trim()
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        String pattern = "%" + escaped + "%";
        String sql = "SELECT id, name, sex, age, dept, address FROM student "
                + "WHERE id LIKE ? ESCAPE '\\\\' OR name LIKE ? ESCAPE '\\\\' OR dept LIKE ? ESCAPE '\\\\' "
                + "ORDER BY id";
        List<Student> students = new ArrayList<>();
        try (Connection connection = open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, pattern);
            statement.setString(2, pattern);
            statement.setString(3, pattern);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    students.add(mapRow(rs));
                }
            }
        }
        return students;
    }

    private List<Student> query(String sql, Integer age) throws SQLException {
        List<Student> students = new ArrayList<>();
        try (Connection connection = open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            if (age != null) {
                statement.setInt(1, age);
            }
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    students.add(mapRow(resultSet));
                }
            }
        }
        return students;
    }

    private static Student mapRow(ResultSet resultSet) throws SQLException {
        return new Student(
                resultSet.getString("id"),
                resultSet.getString("name"),
                resultSet.getString("sex"),
                resultSet.getInt("age"),
                resultSet.getString("dept"),
                resultSet.getString("address")
        );
    }

    private Connection open() throws SQLException {
        return DriverManager.getConnection(config.getUrl(), config.getUser(), config.getPassword());
    }

    private static void bindStudent(PreparedStatement statement, Student student) throws SQLException {
        statement.setString(1, student.getId());
        statement.setString(2, student.getName());
        statement.setString(3, student.getSex());
        statement.setInt(4, student.getAge());
        statement.setString(5, student.getDept());
        statement.setString(6, student.getAddress());
    }
}
