package org.example.dao;

import org.example.dao.PlantDAO;
import org.example.dao.TaskDAO;
import org.example.dao.impl.PlantDAOImpl;
import org.example.dao.impl.TaskDAOImpl;
import org.example.model.Plant;
import org.example.model.Task;
import org.example.schedule.SchedulerService;
import org.example.util.DBUtil;
import org.junit.jupiter.api.*;

import java.sql.Connection;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class SchedulerServiceTest {
    private PlantDAO plantDAO;
    private TaskDAO taskDAO;
    private SchedulerService scheduler;

    @BeforeAll
    void init() throws Exception {
        DBUtil.initDatabase();
        plantDAO = new PlantDAOImpl();
        taskDAO  = new TaskDAOImpl();
        scheduler = new SchedulerService();
    }

    @BeforeEach
    void cleanTables() throws Exception {
        try (Connection conn = org.example.util.DBUtil.getConn();
             Statement stmt = conn.createStatement()) {
            stmt.execute("DELETE FROM Task");
            stmt.execute("DELETE FROM Plant");
        }
    }

    @Test
    void testRunOnceUpdatesDue() throws Exception {
        Plant p = new Plant(0, "Test", "Spec", LocalDate.now(), null);
        plantDAO.create(p);

        // 创建一个今天及之前到期的任务
        LocalDate due = LocalDate.now().minusDays(1);
        Task t = new Task(0, p.getId(), "Water", 3, due);
        taskDAO.create(t);

        scheduler.runOnce();

        Task updated = taskDAO.findById(t.getId());
        assertEquals(due.plusDays(3), updated.getNextDue());
    }

    @Test
    void testRunOnceIgnoresFutureTasks() throws Exception {
        Plant p = new Plant(0, "Test2", "Spec", LocalDate.now(), null);
        plantDAO.create(p);

        LocalDate due = LocalDate.now().plusDays(5);
        Task t = new Task(0, p.getId(), "Fertilize", 7, due);
        taskDAO.create(t);

        scheduler.runOnce();

        Task same = taskDAO.findById(t.getId());
        assertEquals(due, same.getNextDue());
    }
}

