package org.example.dao.impl;

import org.example.dao.PlantDAO;
import org.example.model.Plant;
import org.example.util.DBUtil;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class PlantDAOImpl implements PlantDAO {
    @Override
    public void create(Plant plant) throws SQLException {
        String sql = "INSERT INTO Plant(name, species, purchase_date, photo_path) VALUES(?,?,?,?)";
        try (Connection conn = DBUtil.getConn();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, plant.getName());
            ps.setString(2, plant.getSpecies());
            ps.setString(3, plant.getPurchaseDate() != null
                    ? plant.getPurchaseDate().toString() : null);
            ps.setString(4, plant.getPhotoPath());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    plant.setId(rs.getInt(1));
                }
            }
        }
    }

    @Override
    public Plant findById(int id) throws SQLException {
        String sql = "SELECT * FROM Plant WHERE id = ?";
        try (Connection conn = DBUtil.getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    @Override
    public List<Plant> findAll() throws SQLException {
        String sql = "SELECT * FROM Plant";
        List<Plant> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConn();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    @Override
    public void update(Plant plant) throws SQLException {
        String sql = "UPDATE Plant SET name=?, species=?, purchase_date=?, photo_path=? WHERE id=?";
        try (Connection conn = DBUtil.getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, plant.getName());
            ps.setString(2, plant.getSpecies());
            ps.setString(3, plant.getPurchaseDate() != null
                    ? plant.getPurchaseDate().toString() : null);
            ps.setString(4, plant.getPhotoPath());
            ps.setInt(5, plant.getId());
            ps.executeUpdate();
        }
    }

    @Override
    public void delete(int id) throws SQLException {
        String sql = "DELETE FROM Plant WHERE id = ?";
        try (Connection conn = DBUtil.getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    private Plant mapRow(ResultSet rs) throws SQLException {
        Plant p = new Plant();
        p.setId(rs.getInt("id"));
        p.setName(rs.getString("name"));
        p.setSpecies(rs.getString("species"));
        String date = rs.getString("purchase_date");
        p.setPurchaseDate(date != null ? LocalDate.parse(date) : null);
        p.setPhotoPath(rs.getString("photo_path"));
        return p;
    }
}


