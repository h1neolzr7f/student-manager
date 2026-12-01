package com.tzz.student.dao;

import com.tzz.student.model.Student;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.ConcurrentSkipListMap;

/**
 * Thread-safe in-memory repository for deterministic unit testing and zero-MySQL --demo mode.
 */
public class InMemoryStudentRepository implements StudentRepository {
    private final ConcurrentSkipListMap<String, Student> store = new ConcurrentSkipListMap<>();

    @Override
    public void insert(Student student) throws SQLException {
        if (store.putIfAbsent(student.getId(), student) != null) {
            throw new SQLException("学号已存在：" + student.getId());
        }
    }

    @Override
    public void update(Student student) throws SQLException {
        if (store.replace(student.getId(), student) == null) {
            throw new SQLException("未找到学号：" + student.getId());
        }
    }

    @Override
    public void deleteById(String id) throws SQLException {
        if (store.remove(id) == null) {
            throw new SQLException("未找到学号：" + id);
        }
    }

    @Override
    public Optional<Student> findById(String id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public List<Student> findAll() {
        return new ArrayList<>(store.values());
    }

    @Override
    public List<Student> findOlderThan(int age) {
        List<Student> out = new ArrayList<>();
        for (Student s : store.values()) {
            if (s.getAge() > age) {
                out.add(s);
            }
        }
        return out;
    }

    @Override
    public List<Student> searchByKeyword(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return findAll();
        }
        String needle = keyword.trim().toLowerCase(Locale.ROOT);
        List<Student> out = new ArrayList<>();
        for (Student s : store.values()) {
            if (s.getId().toLowerCase(Locale.ROOT).contains(needle)
                    || s.getName().toLowerCase(Locale.ROOT).contains(needle)
                    || s.getDept().toLowerCase(Locale.ROOT).contains(needle)) {
                out.add(s);
            }
        }
        return out;
    }
}
