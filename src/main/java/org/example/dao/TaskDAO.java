package org.example.dao;

import org.example.model.Task;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public interface TaskDAO {
    Task create(Task t) throws SQLException;
    Task findById(int id) throws SQLException;
    List<Task> findAll() throws SQLException;
    boolean update(Task t) throws SQLException;
    boolean delete(int id) throws SQLException;

    // 新增：标记完成/取消完成
    boolean markDone(int id, LocalDate when) throws SQLException;
    boolean markUndone(int id) throws SQLException;
}


