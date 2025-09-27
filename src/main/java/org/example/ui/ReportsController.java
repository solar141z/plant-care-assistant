package org.example.ui;

import javafx.embed.swing.SwingFXUtils;
import javafx.fxml.FXML;
import javafx.scene.SnapshotParameters;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.stage.FileChooser;
import org.example.dao.TaskDAO;
import org.example.dao.impl.TaskDAOImpl;
import org.example.model.Task;

import javax.imageio.ImageIO;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class ReportsController {
    @FXML private DatePicker fromPicker, toPicker;
    @FXML private Button refreshBtn, exportPNGBtn, exportCSVBtn;
    @FXML private LineChart<String, Number> rateChart;
    @FXML private PieChart activityPie;

    private final TaskDAO taskDAO = new TaskDAOImpl();

    @FXML
    public void initialize() {
        LocalDate now = LocalDate.now();
        fromPicker.setValue(now.minusMonths(5).withDayOfMonth(1));
        toPicker.setValue(now);
        refreshBtn.setOnAction(e -> reloadCharts());
        exportPNGBtn.setOnAction(e -> exportPNG());
        exportCSVBtn.setOnAction(e -> exportCSV());
        reloadCharts();
    }

    private void reloadCharts() {
        LocalDate from = fromPicker.getValue();
        LocalDate to = toPicker.getValue();

        List<Task> tasks;
        try { tasks = taskDAO.findAll(); }
        catch (SQLException e) { e.printStackTrace(); tasks = Collections.emptyList(); }

        // 过滤区间（根据 nextDue 与 completedDate）
        List<Task> inWindow = new ArrayList<>();
        for (Task t : tasks) {
            LocalDate date = t.isCompleted() && t.getCompletedDate()!=null ? t.getCompletedDate()
                    : t.getNextDue();
            if ((from==null || !date.isBefore(from)) && (to==null || !date.isAfter(to))) {
                inWindow.add(t);
            }
        }

        // 1) 完成率（按月聚合）
        Map<String, int[]> monthStats = new LinkedHashMap<>(); // key=yyyy-MM, [completed, total]
        DateTimeFormatter mf = DateTimeFormatter.ofPattern("yyyy-MM");
        for (Task t : inWindow) {
            String key = (t.isCompleted() && t.getCompletedDate()!=null ? t.getCompletedDate() : t.getNextDue()).format(mf);
            monthStats.putIfAbsent(key, new int[]{0,0});
            monthStats.get(key)[1] += 1;
            if (t.isCompleted()) monthStats.get(key)[0] += 1;
        }
        rateChart.getData().clear();
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Completion %");
        for (Map.Entry<String, int[]> e : monthStats.entrySet()) {
            int comp = e.getValue()[0], total = e.getValue()[1];
            double pct = total==0 ? 0 : (comp*100.0/total);
            series.getData().add(new XYChart.Data<>(e.getKey(), pct));
        }
        rateChart.getData().add(series);

        // 2) 活动分布（饼图）
        Map<String, Integer> act = new LinkedHashMap<>();
        for (Task t : inWindow) {
            act.put(t.getActivity(), act.getOrDefault(t.getActivity(), 0) + 1);
        }
        activityPie.getData().clear();
        for (Map.Entry<String,Integer> e : act.entrySet()) {
            activityPie.getData().add(new PieChart.Data(e.getKey(), e.getValue()));
        }
    }

    private void exportPNG() {
        try {
            FileChooser fc = new FileChooser();
            fc.setTitle("Export Charts");
            fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("PNG Image", "*.png"));
            fc.setInitialFileName("charts.png");
            File f = fc.showSaveDialog(rateChart.getScene().getWindow());
            if (f == null) return;

            // 合并导出：仅示例导出 rateChart（也可分别导出两个图）
            var img = rateChart.snapshot(new SnapshotParameters(), null);
            ImageIO.write(SwingFXUtils.fromFXImage(img, null), "png", f);
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    private void exportCSV() {
        try {
            FileChooser fc = new FileChooser();
            fc.setTitle("Export Metrics CSV");
            fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
            fc.setInitialFileName("metrics.csv");
            File f = fc.showSaveDialog(rateChart.getScene().getWindow());
            if (f == null) return;

            // 简单导出：把 rateChart 的月度完成率导出
            try (BufferedWriter w = new BufferedWriter(new FileWriter(f))) {
                w.write("month,completion_percent\n");
                for (var s : rateChart.getData()) {
                    for (var d : s.getData()) {
                        w.write(d.getXValue() + "," + d.getYValue());
                        w.write("\n");
                    }
                }
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }
}

