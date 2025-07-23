package org.example.dao;

import org.example.model.Task;
import java.sql.SQLException;
import java.util.List;

public interface TaskDAO {
    void create(Task task) throws SQLException;
    Task findById(int id) throws SQLException;
    List<Task> findAll() throws SQLException;
    void update(Task task) throws SQLException;
    void delete(int id) throws SQLException;
}

