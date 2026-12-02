package com.tzz.student.dao;

import com.tzz.student.model.Student;
import com.tzz.student.service.StudentService;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Zero-dependency local CSV-backed StudentRepository with atomic temp-file replacement.
 * Enables standalone persistent desktop & CLI usage without installing MySQL.
 */
public class CsvFileStudentRepository implements StudentRepository {
    private final Path filePath;
    private final InMemoryStudentRepository delegate = new InMemoryStudentRepository();

    public CsvFileStudentRepository(Path filePath) throws SQLException {
        this.filePath = filePath.toAbsolutePath().normalize();
        loadFromDisk();
    }

    private synchronized void loadFromDisk() throws SQLException {
        if (!Files.exists(filePath)) {
            return;
        }
        try {
            String content = Files.readString(filePath, StandardCharsets.UTF_8);
            if (content.trim().isEmpty()) {
                return;
            }
            List<Student> parsed = StudentService.parseCsv(content);
            for (Student s : parsed) {
                delegate.insert(s);
            }
        } catch (IOException e) {
            throw new SQLException("Failed to load local student store: " + filePath, e);
        }
    }

    private synchronized void flushToDisk() throws SQLException {
        try {
            Path parent = filePath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            StudentService svc = new StudentService(delegate);
            String csv = svc.exportCsv();
            Path tmp = filePath.resolveSibling(filePath.getFileName().toString() + ".tmp");
            Files.writeString(tmp, csv, StandardCharsets.UTF_8);
            Files.move(tmp, filePath, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            throw new SQLException("Failed to persist local student store: " + filePath, e);
        }
    }

    @Override
    public synchronized void insert(Student student) throws SQLException {
        delegate.insert(student);
        flushToDisk();
    }

    @Override
    public synchronized void update(Student student) throws SQLException {
        delegate.update(student);
        flushToDisk();
    }

    @Override
    public synchronized void deleteById(String id) throws SQLException {
        delegate.deleteById(id);
        flushToDisk();
    }

    @Override
    public synchronized Optional<Student> findById(String id) throws SQLException {
        return delegate.findById(id);
    }

    @Override
    public synchronized List<Student> findAll() throws SQLException {
        return delegate.findAll();
    }

    @Override
    public synchronized List<Student> findOlderThan(int age) throws SQLException {
        return delegate.findOlderThan(age);
    }

    @Override
    public synchronized List<Student> searchByKeyword(String keyword) throws SQLException {
        return delegate.searchByKeyword(keyword);
    }
}
