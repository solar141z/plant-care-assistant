package org.example.dao;

import org.example.dao.impl.TaskDAOImpl;
import org.example.dao.impl.PlantDAOImpl;
import org.example.model.Plant;
import org.example.model.Task;
import org.example.util.DBUtil;
import org.junit.jupiter.api.*;

import java.sql.Connection;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class TaskDAOImplTest {
    private PlantDAO plantDAO;
    private TaskDAO taskDAO;

    @BeforeAll
    void initDb() throws Exception {
        DBUtil.initDatabase();
    }

    @BeforeEach
    void cleanTables() throws Exception {
        try (Connection conn = DBUtil.getConn();
             Statement stmt = conn.createStatement()) {
            stmt.execute("DELETE FROM Task");
            stmt.execute("DELETE FROM Plant");
        }
        plantDAO = new PlantDAOImpl();
        taskDAO  = new TaskDAOImpl();
    }

    @Test
    void testCreateAndFindById() throws Exception {
        Plant p = new Plant(0, "Fern", "Pteridophyte", LocalDate.now(), null);
        plantDAO.create(p);

        Task t = new Task(0, p.getId(), "Water", 3, LocalDate.now().plusDays(3));
        taskDAO.create(t);
        assertTrue(t.getId() > 0);

        Task loaded = taskDAO.findById(t.getId());
        assertEquals("Water", loaded.getActivity());
        assertEquals(p.getId(), loaded.getPlantId());
    }

    @Test
    void testFindAllUpdateDelete() throws Exception {
        Plant p = new Plant(0, "Orchid", "Flower", LocalDate.now(), null);
        plantDAO.create(p);

        Task t1 = new Task(0, p.getId(), "Fertilize", 7, LocalDate.now().plusDays(7));
        Task t2 = new Task(0, p.getId(), "Prune", 30, LocalDate.now().plusDays(30));
        taskDAO.create(t1);
        taskDAO.create(t2);

        List<Task> all = taskDAO.findAll();
        assertEquals(2, all.size());

        t1.setActivity("FertilizeUpdated");
        taskDAO.update(t1);
        assertEquals("FertilizeUpdated", taskDAO.findById(t1.getId()).getActivity());

        taskDAO.delete(t2.getId());
        assertNull(taskDAO.findById(t2.getId()));
    }
}

