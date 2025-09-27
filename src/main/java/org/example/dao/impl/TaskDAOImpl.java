package org.example.dao.impl;

import org.example.dao.TaskDAO;
import org.example.model.Task;
import org.example.util.DBUtil;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class TaskDAOImpl implements TaskDAO {

    @Override
    public Task create(Task t) throws SQLException {
        String sql = "INSERT INTO Task(plant_id, activity, interval_days, next_due, completed, completed_date) " +
                "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection c = DBUtil.getConn();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, t.getPlantId());
            ps.setString(2, t.getActivity());
            ps.setInt(3, t.getIntervalDays());
            ps.setString(4, t.getNextDue().toString());
            ps.setInt(5, t.isCompleted() ? 1 : 0);
            if (t.getCompletedDate() != null) ps.setString(6, t.getCompletedDate().toString());
            else ps.setNull(6, Types.VARCHAR);
            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) t.setId(rs.getInt(1));
            }
            return t;
        }
    }

    @Override
    public Task findById(int id) throws SQLException {
        String sql = "SELECT id, plant_id, activity, interval_days, next_due, " +
                "COALESCE(completed,0) AS completed, completed_date FROM Task WHERE id=?";
        try (Connection c = DBUtil.getConn();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
                return null;
            }
        }
    }

    @Override
    public List<Task> findAll() throws SQLException {
        String sql = "SELECT id, plant_id, activity, interval_days, next_due, " +
                "COALESCE(completed,0) AS completed, completed_date FROM Task ORDER BY next_due ASC, id ASC";
        try (Connection c = DBUtil.getConn();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Task> list = new ArrayList<>();
            while (rs.next()) list.add(map(rs));
            return list;
        }
    }

    @Override
    public boolean update(Task t) throws SQLException {
        String sql = "UPDATE Task SET plant_id=?, activity=?, interval_days=?, next_due=?, " +
                "completed=?, completed_date=? WHERE id=?";
        try (Connection c = DBUtil.getConn();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, t.getPlantId());
            ps.setString(2, t.getActivity());
            ps.setInt(3, t.getIntervalDays());
            ps.setString(4, t.getNextDue().toString());
            ps.setInt(5, t.isCompleted() ? 1 : 0);
            if (t.getCompletedDate() != null) ps.setString(6, t.getCompletedDate().toString());
            else ps.setNull(6, Types.VARCHAR);
            ps.setInt(7, t.getId());
            return ps.executeUpdate() > 0;
        }
    }

    @Override
    public boolean delete(int id) throws SQLException {
        try (Connection c = DBUtil.getConn();
             PreparedStatement ps = c.prepareStatement("DELETE FROM Task WHERE id=?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    @Override
    public boolean markDone(int id, LocalDate when) throws SQLException {
        try (Connection c = DBUtil.getConn();
             PreparedStatement ps = c.prepareStatement("UPDATE Task SET completed=1, completed_date=? WHERE id=?")) {
            ps.setString(1, when.toString());
            ps.setInt(2, id);
            return ps.executeUpdate() > 0;
        }
    }

    @Override
    public boolean markUndone(int id) throws SQLException {
        try (Connection c = DBUtil.getConn();
             PreparedStatement ps = c.prepareStatement("UPDATE Task SET completed=0, completed_date=NULL WHERE id=?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    private Task map(ResultSet rs) throws SQLException {
        Task t = new Task();
        t.setId(rs.getInt("id"));
        t.setPlantId(rs.getInt("plant_id"));
        t.setActivity(rs.getString("activity"));
        t.setIntervalDays(rs.getInt("interval_days"));
        t.setNextDue(LocalDate.parse(rs.getString("next_due")));
        t.setCompleted(rs.getInt("completed") == 1);
        String cd = rs.getString("completed_date");
        t.setCompletedDate(cd == null ? null : LocalDate.parse(cd));
        return t;
    }
}


