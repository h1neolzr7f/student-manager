package com.tzz.student.ui;

import com.tzz.student.dao.StudentRepository;
import com.tzz.student.model.Student;
import com.tzz.student.service.StudentService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/**
 * Full-featured Swing desktop UI backed by StudentService with JTable, live search,
 * department analytics, and RFC-4180 CSV import/export.
 */
public class StudentFrame extends JFrame {
    private final StudentService service;
    private final JTextField idField = new JTextField();
    private final JTextField nameField = new JTextField();
    private final JTextField sexField = new JTextField();
    private final JTextField ageField = new JTextField();
    private final JTextField deptField = new JTextField();
    private final JTextField addressField = new JTextField();
    private final JTextField searchField = new JTextField(18);
    private final JLabel statusLabel = new JLabel("就绪");
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"学号", "姓名", "性别", "年龄", "院系", "地址"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);

    public StudentFrame(StudentRepository repository) {
        super("学生信息管理系统");
        this.service = new StudentService(repository);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(860, 580);
        setLocationRelativeTo(null);
        buildLayout();
        refreshAll();
    }

    private void buildLayout() {
        JPanel form = new JPanel(new GridLayout(3, 4, 8, 8));
        form.setBorder(BorderFactory.createTitledBorder("学生信息录入 / 编辑"));
        addField(form, "学号", idField);
        addField(form, "姓名", nameField);
        addField(form, "性别(男/女)", sexField);
        addField(form, "年龄(5-120)", ageField);
        addField(form, "院系", deptField);
        addField(form, "地址", addressField);

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        JButton insertButton = new JButton("新增");
        JButton updateButton = new JButton("修改");
        JButton deleteButton = new JButton("删除");
        JButton queryAllButton = new JButton("刷新全部");
        JButton queryAdultButton = new JButton("成年学生");
        JButton statsButton = new JButton("院系统计");
        JButton exportButton = new JButton("导出 CSV");
        JButton importButton = new JButton("导入 CSV");
        JButton searchButton = new JButton("搜索");

        insertButton.addActionListener(e -> insert());
        updateButton.addActionListener(e -> update());
        deleteButton.addActionListener(e -> delete());
        queryAllButton.addActionListener(e -> refreshAll());
        queryAdultButton.addActionListener(e -> showStudents(() -> service.findOlderThan(17), "成年学生"));
        statsButton.addActionListener(e -> showDepartmentStats());
        exportButton.addActionListener(e -> exportCsv());
        importButton.addActionListener(e -> importCsv());
        searchButton.addActionListener(e -> showStudents(() -> service.search(searchField.getText()), "搜索结果"));
        searchField.addActionListener(e -> showStudents(() -> service.search(searchField.getText()), "搜索结果"));

        toolbar.add(insertButton);
        toolbar.add(updateButton);
        toolbar.add(deleteButton);
        toolbar.add(queryAllButton);
        toolbar.add(queryAdultButton);
        toolbar.add(statsButton);
        toolbar.add(exportButton);
        toolbar.add(importButton);
        toolbar.add(new JLabel("关键词:"));
        toolbar.add(searchField);
        toolbar.add(searchButton);

        JPanel top = new JPanel(new BorderLayout(4, 4));
        top.setBorder(BorderFactory.createEmptyBorder(8, 8, 4, 8));
        top.add(form, BorderLayout.NORTH);
        top.add(toolbar, BorderLayout.SOUTH);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && table.getSelectedRow() >= 0) {
                int r = table.getSelectedRow();
                idField.setText(String.valueOf(tableModel.getValueAt(r, 0)));
                nameField.setText(String.valueOf(tableModel.getValueAt(r, 1)));
                sexField.setText(String.valueOf(tableModel.getValueAt(r, 2)));
                ageField.setText(String.valueOf(tableModel.getValueAt(r, 3)));
                deptField.setText(String.valueOf(tableModel.getValueAt(r, 4)));
                addressField.setText(String.valueOf(tableModel.getValueAt(r, 5)));
            }
        });

        statusLabel.setBorder(BorderFactory.createEmptyBorder(4, 10, 6, 10));
        add(top, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(statusLabel, BorderLayout.SOUTH);
    }

    private void refreshAll() {
        showStudents(service::listAll, "全部记录");
    }

    private void insert() {
        try {
            service.createStudent(readStudent());
            statusLabel.setText("新增成功：" + idField.getText().trim());
            refreshAll();
        } catch (Exception ex) {
            showError("新增失败", ex);
        }
    }

    private void update() {
        try {
            service.updateStudent(readStudent());
            statusLabel.setText("修改成功：" + idField.getText().trim());
            refreshAll();
        } catch (Exception ex) {
            showError("修改失败", ex);
        }
    }

    private void delete() {
        try {
            String id = idField.getText().trim();
            service.deleteStudent(id);
            statusLabel.setText("删除成功：" + id);
            refreshAll();
        } catch (Exception ex) {
            showError("删除失败", ex);
        }
    }

    private void showDepartmentStats() {
        try {
            Map<String, Integer> stats = service.countByDepartment();
            if (stats.isEmpty()) {
                JOptionPane.showMessageDialog(this, "暂无学生记录", "院系统计", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            StringBuilder sb = new StringBuilder();
            int total = 0;
            for (Map.Entry<String, Integer> entry : stats.entrySet()) {
                sb.append(entry.getKey()).append("：").append(entry.getValue()).append(" 人\n");
                total += entry.getValue();
            }
            sb.append("\n合计：").append(total).append(" 人");
            JOptionPane.showMessageDialog(this, sb.toString(), "院系人数统计", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            showError("统计失败", ex);
        }
    }

    private void exportCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("导出学生 CSV");
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try {
            Files.writeString(chooser.getSelectedFile().toPath(), service.exportCsv(), StandardCharsets.UTF_8);
            statusLabel.setText("已导出 CSV：" + chooser.getSelectedFile().getAbsolutePath());
        } catch (Exception ex) {
            showError("导出失败", ex);
        }
    }

    private void importCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("导入学生 CSV");
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try {
            String csv = Files.readString(chooser.getSelectedFile().toPath(), StandardCharsets.UTF_8);
            int count = service.importCsv(csv);
            statusLabel.setText("已导入 " + count + " 条学生记录");
            refreshAll();
        } catch (Exception ex) {
            showError("导入失败", ex);
        }
    }

    private void showStudents(Query query, String label) {
        try {
            List<Student> students = query.run();
            tableModel.setRowCount(0);
            for (Student s : students) {
                tableModel.addRow(new Object[]{s.getId(), s.getName(), s.getSex(), s.getAge(), s.getDept(), s.getAddress()});
            }
            statusLabel.setText(label + "：共 " + students.size() + " 条记录");
        } catch (Exception ex) {
            showError("查询失败", ex);
        }
    }

    private Student readStudent() {
        int age;
        try {
            age = Integer.parseInt(ageField.getText().trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("年龄必须是整数");
        }
        return new Student(
                idField.getText().trim(),
                nameField.getText().trim(),
                sexField.getText().trim(),
                age,
                deptField.getText().trim(),
                addressField.getText().trim()
        );
    }

    private void showError(String title, Exception exception) {
        JOptionPane.showMessageDialog(this, exception.getMessage(), title, JOptionPane.ERROR_MESSAGE);
        statusLabel.setText(title + "：" + exception.getMessage());
    }

    private static void addField(JPanel form, String label, JTextField field) {
        form.add(new JLabel(label));
        form.add(field);
    }

    @FunctionalInterface
    private interface Query {
        List<Student> run() throws SQLException;
    }
}
