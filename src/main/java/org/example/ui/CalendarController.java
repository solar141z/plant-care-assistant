package org.example.ui;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.example.dao.TaskDAO;
import org.example.dao.impl.TaskDAOImpl;
import org.example.model.Task;

import java.io.IOException;
import java.net.URL;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.stream.Collectors;

public class CalendarController implements Initializable {
    @FXML private Button prevMonthBtn, nextMonthBtn, taskListBtn, reportsBtn;
    @FXML private Button quickAddBtn, templatesBtn, overdueBtn; // Enhanced buttons
    @FXML private Label monthYearLabel, overdueCountLabel; // Added overdue counter
    @FXML private GridPane calendarGrid;

    private LocalDate currentMonth;
    private final TaskDAO taskDAO = new TaskDAOImpl();

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        currentMonth = LocalDate.now().withDayOfMonth(1);

        prevMonthBtn.setOnAction(e -> { currentMonth = currentMonth.minusMonths(1); drawCalendar(); });
        nextMonthBtn.setOnAction(e -> { currentMonth = currentMonth.plusMonths(1);  drawCalendar(); });

        if (taskListBtn != null) {
            taskListBtn.setOnAction(e -> openTaskList());
        }

        // Quick Add with enhanced styling
        if (quickAddBtn != null) {
            quickAddBtn.setOnAction(e -> {
                boolean created = QuickAddTaskDialog.showAndCreate(calendarGrid.getScene().getWindow());
                if (created) drawCalendar();
            });
        }

        // NEW: Templates Button
        if (templatesBtn != null) {
            templatesBtn.setOnAction(e -> {
                boolean created = TaskTemplatesDialog.showAndCreate(calendarGrid.getScene().getWindow());
                if (created) drawCalendar();
            });
        }

        // NEW: Overdue Tasks Button
        if (overdueBtn != null) {
            overdueBtn.setOnAction(e -> openOverdueTasks());
        }
        
        if(reportsBtn != null) {
        	reportsBtn.setOnAction(e -> openReportsView());       
        }

        drawCalendar();
        updateOverdueCounter(); // NEW: Show overdue count
    }

    private void openTaskList() {
        try {
            Parent root = FXMLLoader.load(getClass().getResource("/TaskListView.fxml"));
            Stage stage = new Stage();
            stage.setTitle("Task List");
            Scene scene = new Scene(root, 800, 600);
            URL css = getClass().getResource("/styles.css");
            if (css != null) scene.getStylesheets().add(css.toExternalForm());
            stage.setScene(scene);
            stage.show();
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }
    
    private void openReportsView() {
        try {
            Parent root = FXMLLoader.load(getClass().getResource("/ReportsView.fxml"));
            Stage stage = new Stage();
            stage.setTitle("Reports");
            Scene scene = new Scene(root, 800, 600);
            URL css = getClass().getResource("/styles.css");
            if (css != null) scene.getStylesheets().add(css.toExternalForm());
            stage.setScene(scene);
            stage.show();
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }

    // NEW: Open overdue tasks view
    private void openOverdueTasks() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/TaskListView.fxml"));
            Parent root = loader.load();
            TaskListController ctrl = loader.getController();
            if (ctrl != null) ctrl.showOverdueTasks(); // NEW method to implement

            Stage stage = new Stage();
            stage.setTitle("Overdue Tasks");
            Scene scene = new Scene(root, 800, 600);
            URL css = getClass().getResource("/styles.css");
            if (css != null) scene.getStylesheets().add(css.toExternalForm());
            stage.setScene(scene);
            stage.show();
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }

    // NEW: Update overdue counter
    private void updateOverdueCounter() {
        if (overdueCountLabel == null) return;
        
        try {
            List<Task> overdueTasks = taskDAO.findAll().stream()
                    .filter(t -> !t.isCompleted() && t.getNextDue().isBefore(LocalDate.now()))
                    .collect(Collectors.toList());
            
            int count = overdueTasks.size();
            if (count > 0) {
                overdueCountLabel.setText(count + " overdue");
                overdueCountLabel.getStyleClass().add("overdue-label");
                overdueCountLabel.setVisible(true);
            } else {
                overdueCountLabel.setVisible(false);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            overdueCountLabel.setVisible(false);
        }
    }

    private void drawCalendar() {
        calendarGrid.getChildren().clear();

        String monthName = currentMonth.getMonth().getDisplayName(TextStyle.FULL, Locale.getDefault());
        monthYearLabel.setText(monthName + " " + currentMonth.getYear());

        // Enhanced weekday headers
        String[] weekdays = {"Mon","Tue","Wed","Thu","Fri","Sat","Sun"};
        for (int i = 0; i < weekdays.length; i++) {
            Label lbl = new Label(weekdays[i]);
            lbl.getStyleClass().add("calendar-header");
            calendarGrid.add(lbl, i, 0);
        }

        List<Task> tasks;
        List<Task> overdueTasks;
        try {
            tasks = taskDAO.findAll().stream()
                    .filter(t -> t.getNextDue().getYear() == currentMonth.getYear()
                            && t.getNextDue().getMonth() == currentMonth.getMonth())
                    .collect(Collectors.toList());
            
            // Get overdue tasks for highlighting
            overdueTasks = taskDAO.findAll().stream()
                    .filter(t -> !t.isCompleted() && t.getNextDue().isBefore(LocalDate.now()))
                    .collect(Collectors.toList());
        } catch (SQLException e) {
            e.printStackTrace();
            tasks = Collections.emptyList();
            overdueTasks = Collections.emptyList();
        }

        int startDay = currentMonth.getDayOfWeek().getValue();
        int daysInMonth = currentMonth.lengthOfMonth();
        int row = 1, col = startDay - 1;
        LocalDate today = LocalDate.now();

        for (int day = 1; day <= daysInMonth; day++) {
            VBox cell = new VBox();
            cell.getStyleClass().add("calendar-cell");

            Label dateLabel = new Label(String.valueOf(day));
            dateLabel.getStyleClass().add("calendar-date");
            cell.getChildren().add(dateLabel);

            final int thisDay = day;
            LocalDate thisDate = currentMonth.withDayOfMonth(thisDay);
            
            // Count tasks for this day
            long count = tasks.stream().filter(t -> t.getNextDue().getDayOfMonth() == thisDay).count();
            long overdueCount = overdueTasks.stream()
                    .filter(t -> t.getNextDue().isEqual(thisDate))
                    .count();

            if (count > 0) {
                Label countLabel = new Label(count + " tasks");
                countLabel.getStyleClass().add("task-count");
                if (overdueCount > 0) {
                    countLabel.getStyleClass().add("overdue-tasks");
                }
                cell.getChildren().add(countLabel);
            }

            // Enhanced styling for different day types
            if (thisDate.equals(today)) {
                cell.getStyleClass().add("today-cell");
            } else if (thisDate.isBefore(today)) {
                cell.getStyleClass().add("past-cell");
            }

            if (overdueCount > 0) {
                cell.getStyleClass().add("has-overdue");
            }

            // Add hover effect
            cell.setOnMouseEntered(e -> cell.getStyleClass().add("calendar-cell-hover"));
            cell.setOnMouseExited(e -> cell.getStyleClass().remove("calendar-cell-hover"));
            
            cell.setOnMouseClicked(e -> openTaskListForDate(thisDate));
            calendarGrid.add(cell, col, row);
            col++;
            if (col == 7) { col = 0; row++; }
        }
        
        updateOverdueCounter(); // Refresh overdue counter
    }

    private void openTaskListForDate(LocalDate date) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/TaskListView.fxml"));
            Parent root = loader.load();
            TaskListController ctrl = loader.getController();
            if (ctrl != null) ctrl.showTasksForDate(date);

            Stage stage = new Stage();
            stage.setTitle("Task List - " + date);
            Scene scene = new Scene(root, 800, 600);
            URL css = getClass().getResource("/styles.css");
            if (css != null) scene.getStylesheets().add(css.toExternalForm());
            stage.setScene(scene);
            stage.show();
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }
}