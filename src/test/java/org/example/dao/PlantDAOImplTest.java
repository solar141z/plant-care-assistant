package org.example.dao;

import org.example.dao.impl.PlantDAOImpl;
import org.example.model.Plant;
import org.example.util.DBUtil;
import org.junit.jupiter.api.*;

import java.sql.Connection;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class PlantDAOImplTest {
    private PlantDAO plantDAO;

    @BeforeAll
    void initDb() throws Exception {
        DBUtil.initDatabase();
    }

    @BeforeEach
    void cleanTable() throws Exception {
        try (Connection conn = DBUtil.getConn();
             Statement stmt = conn.createStatement()) {
            stmt.execute("DELETE FROM Task");  // 先删任务以防外键约束
            stmt.execute("DELETE FROM Plant");
        }
        plantDAO = new PlantDAOImpl();
    }

    @Test
    void testCreateAndFindById() throws Exception {
        Plant p = new Plant(0, "Rose", "Flower", LocalDate.now(), null);
        plantDAO.create(p);
        assertTrue(p.getId() > 0);
        Plant loaded = plantDAO.findById(p.getId());
        assertEquals("Rose", loaded.getName());
    }

    @Test
    void testFindAllUpdateDelete() throws Exception {
        Plant p1 = new Plant(0, "Cactus", "Succulent", LocalDate.now(), null);
        Plant p2 = new Plant(0, "Mint", "Herb", LocalDate.now(), null);
        plantDAO.create(p1);
        plantDAO.create(p2);

        List<Plant> all = plantDAO.findAll();
        assertEquals(2, all.size());

        p1.setName("CactusUpdated");
        plantDAO.update(p1);
        assertEquals("CactusUpdated", plantDAO.findById(p1.getId()).getName());

        plantDAO.delete(p2.getId());
        assertNull(plantDAO.findById(p2.getId()));
    }
}

