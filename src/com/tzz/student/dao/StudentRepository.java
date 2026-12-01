package com.tzz.student.dao;

import com.tzz.student.model.Student;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Persistence contract for Student entities, decoupling UI/Service layers from JDBC.
 */
public interface StudentRepository {
    void insert(Student student) throws SQLException;

    void update(Student student) throws SQLException;

    void deleteById(String id) throws SQLException;

    Optional<Student> findById(String id) throws SQLException;

    List<Student> findAll() throws SQLException;

    List<Student> findOlderThan(int age) throws SQLException;

    List<Student> searchByKeyword(String keyword) throws SQLException;
}
