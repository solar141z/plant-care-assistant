package org.example.dao;

import org.example.model.Plant;
import java.sql.SQLException;
import java.util.List;

public interface PlantDAO {
    void create(Plant plant) throws SQLException;
    Plant findById(int id) throws SQLException;
    List<Plant> findAll() throws SQLException;
    void update(Plant plant) throws SQLException;
    void delete(int id) throws SQLException;
}
