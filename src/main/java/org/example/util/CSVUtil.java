package org.example.util;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;
import org.example.dao.PlantDAO;
import org.example.dao.TaskDAO;
import org.example.dao.impl.PlantDAOImpl;
import org.example.dao.impl.TaskDAOImpl;
import org.example.model.Plant;
import org.example.model.Task;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class CSVUtil {

    // ---------- Plants ----------
    public static void exportPlantsToCSV(File file) throws IOException, SQLException {
        PlantDAO plantDAO = new PlantDAOImpl();
        List<Plant> plants = plantDAO.findAll();

        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8));
             CSVPrinter printer = new CSVPrinter(writer,
                     CSVFormat.DEFAULT.builder()
                             .setHeader("id", "name", "species", "purchase_date", "photo_path")
                             .build())) {

            for (Plant p : plants) {
                printer.printRecord(
                        p.getId(),
                        nz(p.getName()),
                        nz(p.getSpecies()),
                        p.getPurchaseDate() != null ? p.getPurchaseDate().toString() : "",
                        nz(p.getPhotoPath())
                );
            }
        }
    }

    /** 返回成功导入（创建或更新）的记录数 */
    public static int importPlantsFromCSV(File file) throws IOException, SQLException {
        PlantDAO plantDAO = new PlantDAOImpl();
        int count = 0;

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8));
             CSVParser parser = CSVParser.parse(reader, CSVFormat.DEFAULT
                     .builder()
                     .setHeader()
                     .setSkipHeaderRecord(true)
                     .build())) {

            for (CSVRecord r : parser) {
                int id = parseIntSafe(r.get("id"));
                String name = emptyToNull(r.get("name"));
                String species = emptyToNull(r.get("species"));
                String pd = emptyToNull(r.get("purchase_date"));
                String photo = emptyToNull(r.get("photo_path"));
                LocalDate purchaseDate = pd != null ? LocalDate.parse(pd) : null;

                if (name == null) continue; // name 为空则跳过

                Plant p = (id > 0) ? Optional.ofNullable(plantDAO.findById(id)).orElse(new Plant())
                        : new Plant();
                if (p.getId() == 0) p.setId(id);
                p.setName(name);
                p.setSpecies(species);
                p.setPurchaseDate(purchaseDate);
                p.setPhotoPath(photo);

                if (p.getId() > 0 && plantDAO.findById(p.getId()) != null) {
                    plantDAO.update(p);
                } else {
                    // 忽略 CSV 里的 id，按数据库自增创建
                    p.setId(0);
                    plantDAO.create(p);
                }
                count++;
            }
        }
        return count;
    }

    // ---------- Tasks ----------
    public static void exportTasksToCSV(File file) throws IOException, SQLException {
        TaskDAO taskDAO = new TaskDAOImpl();
        List<Task> tasks = taskDAO.findAll();

        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8));
             CSVPrinter printer = new CSVPrinter(writer,
                     CSVFormat.DEFAULT.builder()
                             .setHeader("id", "plant_id", "activity", "interval_days", "next_due")
                             .build())) {

            for (Task t : tasks) {
                printer.printRecord(
                        t.getId(),
                        t.getPlantId(),
                        nz(t.getActivity()),
                        t.getIntervalDays(),
                        t.getNextDue().toString()
                );
            }
        }
    }

    /** 返回成功导入（创建或更新）的记录数 */
    public static int importTasksFromCSV(File file) throws IOException, SQLException {
        TaskDAO taskDAO = new TaskDAOImpl();
        PlantDAO plantDAO = new PlantDAOImpl();
        int count = 0;

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8));
             CSVParser parser = CSVParser.parse(reader, CSVFormat.DEFAULT
                     .builder()
                     .setHeader()
                     .setSkipHeaderRecord(true)
                     .build())) {

            for (CSVRecord r : parser) {
                int id = parseIntSafe(r.get("id"));
                int plantId = parseIntSafe(r.get("plant_id"));
                String activity = emptyToNull(r.get("activity"));
                int intervalDays = parseIntSafe(r.get("interval_days"));
                String nd = emptyToNull(r.get("next_due"));
                if (plantId <= 0 || activity == null || nd == null) continue;
                if (plantDAO.findById(plantId) == null) continue; // 无效 plant，跳过

                LocalDate nextDue = LocalDate.parse(nd);

                Task t = (id > 0) ? Optional.ofNullable(taskDAO.findById(id)).orElse(new Task())
                        : new Task();
                if (t.getId() == 0) t.setId(id);
                t.setPlantId(plantId);
                t.setActivity(activity);
                t.setIntervalDays(intervalDays > 0 ? intervalDays : 1);
                t.setNextDue(nextDue);

                if (t.getId() > 0 && taskDAO.findById(t.getId()) != null) {
                    taskDAO.update(t);
                } else {
                    t.setId(0);
                    taskDAO.create(t);
                }
                count++;
            }
        }
        return count;
    }

    // ---------- helpers ----------
    private static String nz(String s) { return s == null ? "" : s; }
    private static String emptyToNull(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }
    private static int parseIntSafe(String s) {
        try { return Integer.parseInt(s.trim()); } catch (Exception e) { return 0; }
    }
}

