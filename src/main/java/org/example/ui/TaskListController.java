package org.example.ui;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.converter.IntegerStringConverter;
import org.example.dao.PlantDAO;
import org.example.dao.TaskDAO;
import org.example.dao.impl.PlantDAOImpl;
import org.example.dao.impl.TaskDAOImpl;
import org.example.model.Plant;
import org.example.model.Task;
import org.example.util.CSVUtil;
import org.example.ui.CalendarController;

import java.io.File;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

public class TaskListController {
    @FXML private DatePicker fromDatePicker, toDatePicker;
    @FXML private ComboBox<Plant> plantComboBox;
    @FXML private ComboBox<String> activityComboBox;
    @FXML private TextField searchField;
    @FXML private Button filterBtn;

    // Enhanced buttons
    @FXML private Button markDoneBtn, reportsBtn, todayBtn, thisWeekBtn, overdueBtn;
    @FXML private Button exportTasksBtn, importTasksBtn, exportPlantsBtn, importPlantsBtn;

    @FXML private TableView<Task> taskTable;
    @FXML private TableColumn<Task, Integer> colId;
    @FXML private TableColumn<Task, String>  colPlant;
    @FXML private TableColumn<Task, String>  colActivity;
    @FXML private TableColumn<Task, Integer> colInterval;
    @FXML private TableColumn<Task, LocalDate> colNextDue;
    @FXML private TableColumn<Task, String>  colCompleted;
    @FXML private TableColumn<Task, LocalDate> colCompletedDate;

    private final TaskDAO taskDAO = new TaskDAOImpl();
    private final PlantDAO plantDAO = new PlantDAOImpl();
    private List<Task> allTasks = new ArrayList<>();
    private final Map<Integer, String> plantNameCache = new HashMap<>();
    
    // NEW: Reference to calendar controller for auto-refresh
    private CalendarController calendarController;

    @FXML
    public void initialize() {
        // Enhanced table setup with inline editing
        setupTableColumns();
        
        // NEW: Setup context menu for right-click operations
        setupContextMenu();
        
        // Load data and setup UI
        reloadData();

        // Filter actions
        filterBtn.setOnAction(e -> applyFilter());

        // Quick filter buttons
        if (todayBtn != null) {
            todayBtn.setOnAction(e -> showTodayTasks());
        }
        if (thisWeekBtn != null) {
            thisWeekBtn.setOnAction(e -> showThisWeekTasks());
        }
        if (overdueBtn != null) {
            overdueBtn.setOnAction(e -> showOverdueTasks());
        }

        // Action buttons
        if (markDoneBtn != null) {
            markDoneBtn.setOnAction(e -> markSelectedAsDone());
        }
        if (reportsBtn != null) {
            reportsBtn.setOnAction(e -> openReports());
        }

        // CSV operations
        if (exportTasksBtn != null) exportTasksBtn.setOnAction(e -> exportTasks());
        if (importTasksBtn != null) importTasksBtn.setOnAction(e -> importTasks());
        if (exportPlantsBtn != null) exportPlantsBtn.setOnAction(e -> exportPlants());
        if (importPlantsBtn != null) importPlantsBtn.setOnAction(e -> importPlants());

        applyFilter();
    }

    // NEW: Setup context menu for right-click operations
    private void setupContextMenu() {
        ContextMenu contextMenu = new ContextMenu();
        
        MenuItem markDoneItem = new MenuItem("Mark as Done");
		markDoneItem.setOnAction(e -> markSelectedAsDone());
        
        MenuItem markUndoneItem = new MenuItem("Mark as Undone");
        markUndoneItem.setOnAction(e -> markSelectedAsUndone());
        
        MenuItem editTaskItem = new MenuItem("Edit Task");
        editTaskItem.setOnAction(e -> editSelectedTask());
        
        MenuItem deleteTaskItem = new MenuItem("Delete Task");
        deleteTaskItem.setOnAction(e -> deleteSelectedTask());
        
        SeparatorMenuItem separator = new SeparatorMenuItem();
        
        MenuItem refreshItem = new MenuItem("Refresh");
        refreshItem.setOnAction(e -> {
            reloadData();
            applyFilter();
        });
        
        contextMenu.getItems().addAll(markDoneItem, markUndoneItem, editTaskItem, deleteTaskItem, separator, refreshItem);
        
        // Show context menu only when right-clicking on a row
        taskTable.setRowFactory(tv -> {
            TableRow<Task> row = new TableRow<>();
            
            // Apply styling based on task status
            row.itemProperty().addListener((obs, oldItem, newItem) -> {
                if (newItem == null) {
                    row.getStyleClass().removeAll("overdue-row", "today-row", "completed-row");
                    row.setContextMenu(null);
                } else {
                    row.getStyleClass().removeAll("overdue-row", "today-row", "completed-row");
                    
                    if (newItem.isCompleted()) {
                        row.getStyleClass().add("completed-row");
                    } else if (newItem.getNextDue().isBefore(LocalDate.now())) {
                        row.getStyleClass().add("overdue-row");
                    } else if (newItem.getNextDue().equals(LocalDate.now())) {
                        row.getStyleClass().add("today-row");
                    }
                    
                    // Set context menu for rows with data
                    row.setContextMenu(contextMenu);
                    
                    // Dynamically show/hide menu items based on task status
                    markDoneItem.setVisible(!newItem.isCompleted());
                    markUndoneItem.setVisible(newItem.isCompleted());
                }
            });
            
            return row;
        });
    }

    // NEW: Edit selected task
    private void editSelectedTask() {
        Task selectedTask = taskTable.getSelectionModel().getSelectedItem();
        if (selectedTask == null) {
            info("Edit Task", "Please select a task to edit.");
            return;
        }
        
        try {
            // Open edit dialog (you'll need to create TaskEditDialog)
            TaskEditDialog dialog = new TaskEditDialog(selectedTask, plantDAO.findAll());
            Optional<Task> result = dialog.showAndWait();
            
            if (result.isPresent()) {
                Task updatedTask = result.get();
                taskDAO.update(updatedTask);
                reloadDataAndRefreshCalendar();
                info("Edit Task", "Task #" + updatedTask.getId() + " updated successfully.");
            }
        } catch (SQLException ex) {
            error("Edit Task Failed", ex.getMessage());
            ex.printStackTrace();
        }
    }

    // NEW: Delete selected task
    private void deleteSelectedTask() {
        Task selectedTask = taskTable.getSelectionModel().getSelectedItem();
        if (selectedTask == null) {
            info("Delete Task", "Please select a task to delete.");
            return;
        }
        
        // Confirmation dialog
        Alert confirmDialog = new Alert(Alert.AlertType.CONFIRMATION);
        confirmDialog.setTitle("Delete Task");
        confirmDialog.setHeaderText("Confirm Deletion");
        confirmDialog.setContentText("Are you sure you want to delete task #" + selectedTask.getId() + "?\n" +
                "Plant: " + getPlantName(selectedTask.getPlantId()) + "\n" +
                "Activity: " + selectedTask.getActivity());
        
        Optional<ButtonType> result = confirmDialog.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                taskDAO.delete(selectedTask.getId());
                reloadDataAndRefreshCalendar();
                info("Delete Task", "Task #" + selectedTask.getId() + " deleted successfully.");
            } catch (SQLException ex) {
                error("Delete Task Failed", ex.getMessage());
                ex.printStackTrace();
            }
        }
    }

    // NEW: Reload data and refresh calendar
    private void reloadDataAndRefreshCalendar() {
        reloadData();
        applyFilter();
        
        // Refresh calendar if available (you'll need to implement this interface)
        if (calendarController != null) {
            try {
                // Assuming calendar controller has a refresh method
                calendarController.getClass().getMethod("refreshCalendar").invoke(calendarController);
            } catch (Exception e) {
                // Handle reflection errors silently or log them
                System.err.println("Could not refresh calendar: " + e.getMessage());
            }
        }
    }

    // NEW: Set calendar controller reference for auto-refresh
    public void setCalendarController(Object calendarController) {
        this.calendarController = (CalendarController) calendarController;
    }

    private void setupTableColumns() {
        // Basic columns
        colId.setCellValueFactory(d -> new ReadOnlyObjectWrapper<>(d.getValue().getId()));
        colPlant.setCellValueFactory(d -> new ReadOnlyObjectWrapper<>(getPlantName(d.getValue().getPlantId())));
        colActivity.setCellValueFactory(d -> new ReadOnlyObjectWrapper<>(d.getValue().getActivity()));
        colNextDue.setCellValueFactory(d -> new ReadOnlyObjectWrapper<>(d.getValue().getNextDue()));
        colCompleted.setCellValueFactory(d -> new ReadOnlyObjectWrapper<>(d.getValue().isCompleted() ? "Yes" : "No"));
        colCompletedDate.setCellValueFactory(d -> new ReadOnlyObjectWrapper<>(d.getValue().getCompletedDate()));

        // Editable interval column
        colInterval.setCellValueFactory(d -> new ReadOnlyObjectWrapper<>(d.getValue().getIntervalDays()));
        colInterval.setCellFactory(TextFieldTableCell.forTableColumn(new IntegerStringConverter()));
        colInterval.setOnEditCommit(event -> {
            Task task = event.getRowValue();
            Integer newValue = event.getNewValue();
            if (newValue != null && newValue > 0) {
                task.setIntervalDays(newValue);
                try {
                    taskDAO.update(task);
                    info("Update", "Interval updated for task #" + task.getId());
                    // NEW: Refresh calendar after interval update
                    refreshCalendarIfAvailable();
                } catch (SQLException ex) {
                    error("Update Failed", ex.getMessage());
                    ex.printStackTrace();
                    event.getTableView().refresh();
                }
            }
        });

        // Enable editing
        taskTable.setEditable(true);
    }

    // NEW: Quick filter methods
    private void showTodayTasks() {
        LocalDate today = LocalDate.now();
        fromDatePicker.setValue(today);
        toDatePicker.setValue(today);
        applyFilter();
    }

    private void showThisWeekTasks() {
        LocalDate today = LocalDate.now();
        LocalDate startOfWeek = today.minusDays(today.getDayOfWeek().getValue() - 1);
        LocalDate endOfWeek = startOfWeek.plusDays(6);
        fromDatePicker.setValue(startOfWeek);
        toDatePicker.setValue(endOfWeek);
        applyFilter();
    }

    public void showOverdueTasks() {
        fromDatePicker.setValue(null);
        toDatePicker.setValue(LocalDate.now().minusDays(1));
        plantComboBox.setValue(null);
        activityComboBox.setValue(null);
        searchField.clear();
        applyFilter();
    }

    private void reloadData() {
        try {
            allTasks = taskDAO.findAll();
            List<Plant> plants = plantDAO.findAll();

            plantNameCache.clear();
            for (Plant p : plants) plantNameCache.put(p.getId(), p.getName());

            plantComboBox.setItems(FXCollections.observableArrayList(plants));
            plantComboBox.getItems().add(0, null);

            List<String> activities = allTasks.stream().map(Task::getActivity).distinct().collect(Collectors.toList());
            activityComboBox.setItems(FXCollections.observableArrayList(activities));
            activityComboBox.getItems().add(0, null);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private String getPlantName(int plantId) {
        return plantNameCache.getOrDefault(plantId, "");
    }

    public void applyFilter() {
        List<Task> filtered = new ArrayList<>(allTasks);
        LocalDate from = fromDatePicker.getValue(), to = toDatePicker.getValue();
        
        if (from != null) filtered = filtered.stream().filter(t -> !t.getNextDue().isBefore(from)).collect(Collectors.toList());
        if (to   != null) filtered = filtered.stream().filter(t -> !t.getNextDue().isAfter(to)) .collect(Collectors.toList());

        Plant selPlant = plantComboBox.getValue();
        if (selPlant != null) filtered = filtered.stream().filter(t -> t.getPlantId()==selPlant.getId()).collect(Collectors.toList());

        String act = activityComboBox.getValue();
        if (act != null) filtered = filtered.stream().filter(t -> t.getActivity().equals(act)).collect(Collectors.toList());

        String kw = searchField.getText();
        if (kw != null && !kw.isEmpty()) {
            String low = kw.toLowerCase();
            filtered = filtered.stream()
                    .filter(t -> t.getActivity().toLowerCase().contains(low)
                            || getPlantName(t.getPlantId()).toLowerCase().contains(low))
                    .collect(Collectors.toList());
        }

        // Sort: overdue first, then by date
        filtered.sort((t1, t2) -> {
            LocalDate today = LocalDate.now();
            boolean t1Overdue = !t1.isCompleted() && t1.getNextDue().isBefore(today);
            boolean t2Overdue = !t2.isCompleted() && t2.getNextDue().isBefore(today);
            
            if (t1Overdue && !t2Overdue) return -1;
            if (!t1Overdue && t2Overdue) return 1;
            
            return t1.getNextDue().compareTo(t2.getNextDue());
        });

        ObservableList<Task> data = FXCollections.observableArrayList(filtered);
        taskTable.setItems(data);
    }

    // Supply calendar interface: show tasks for specific date
    public void showTasksForDate(LocalDate date) {
        if (fromDatePicker != null) fromDatePicker.setValue(date);
        if (toDatePicker   != null) toDatePicker.setValue(date);
        applyFilter();
    }

    //  mark as done with calendar refresh
    private void markSelectedAsDone() {
        Task sel = taskTable.getSelectionModel().getSelectedItem();
        if (sel == null) { 
            info("Mark Done", "Please select a task in the table."); 
            return; 
        }
        
        if (sel.isCompleted()) {
            info("Mark Done", "Task #" + sel.getId() + " is already completed.");
            return;
        }
        
        try {
            LocalDate originalDue = sel.getNextDue();
            LocalDate completionDate = originalDue;
            LocalDate nextDue = completionDate.plusDays(sel.getIntervalDays());
            
            if (taskDAO.markDone(sel.getId(), completionDate)) {
                // Reload data to show the updated task with new due date
                reloadDataAndRefreshCalendar();
                info("Mark Done", 
                    "Task completed successfully!\n" +
                    "• Original due: " + originalDue + "\n" +
                    "• Completed on: " + completionDate + "\n" +
                    "• Next due: " + nextDue);
            }
        } catch (SQLException ex) {
            error("Mark Done Failed", ex.getMessage());
            ex.printStackTrace();
        }
    }

    // NEW: Mark selected task as undone (restores to previous state)
    private void markSelectedAsUndone() {
        Task sel = taskTable.getSelectionModel().getSelectedItem();
        if (sel == null) { 
            info("Mark Undone", "Please select a task in the table."); 
            return; 
        }
        
        if (!sel.isCompleted()) {
            info("Mark Undone", "Task #" + sel.getId() + " is not completed.");
            return;
        }
        
        // Confirmation dialog since this affects the task history
        Alert confirmDialog = new Alert(Alert.AlertType.CONFIRMATION);
        confirmDialog.setTitle("Undo Task Completion");
        confirmDialog.setHeaderText("Confirm Undo");
        confirmDialog.setContentText("Are you sure you want to undo the completion of this task?\n" +
                "This will restore the task to its previous due date and remove the completion record.");
        
        Optional<ButtonType> result = confirmDialog.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                if (taskDAO.markUndone(sel.getId())) {
                    // Reload data to show the restored task state
                    reloadDataAndRefreshCalendar();
                    info("Mark Undone", "Task completion undone successfully.\nTask restored to previous state.");
                } else {
                    info("Mark Undone", "Could not undo task completion.\nNo completion history found for this task.");
                }
            } catch (SQLException ex) {
                error("Mark Undone Failed", ex.getMessage());
                ex.printStackTrace();
            }
        }
    }

    // NEW: Helper method to refresh calendar
    private void refreshCalendarIfAvailable() {
        if (calendarController != null) {
            try {
                calendarController.getClass().getMethod("refreshCalendar").invoke(calendarController);
            } catch (Exception e) {
                // Handle silently or log
                System.err.println("Could not refresh calendar: " + e.getMessage());
            }
        }
    }

    private void openReports() {
        try {
            javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(getClass().getResource("/ReportsView.fxml"));
            javafx.scene.Parent root = loader.load();
            javafx.scene.Scene scene = new javafx.scene.Scene(root, 900, 650);
            java.net.URL css = getClass().getResource("/styles.css");
            if (css != null) scene.getStylesheets().add(css.toExternalForm());
            Stage stage = new Stage();
            stage.setTitle("Reports");
            stage.setScene(scene);
            stage.show();
        } catch (Exception ex) {
            error("Open Reports Failed", ex.getMessage());
            ex.printStackTrace();
        }
    }

    // CSV export/import methods (unchanged)
    private void exportTasks() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Export Tasks CSV");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
        fc.setInitialFileName("tasks.csv");
        File f = fc.showSaveDialog(taskTable.getScene().getWindow());
        if (f == null) return;
        try {
            CSVUtil.exportTasksToCSV(f);
            info("Export Tasks", "Exported successfully:\n" + f.getAbsolutePath());
        } catch (Exception ex) {
            error("Export Tasks Failed", ex.getMessage());
            ex.printStackTrace();
        }
    }

    private void importTasks() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Import Tasks CSV");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
        File f = fc.showOpenDialog(taskTable.getScene().getWindow());
        if (f == null) return;
        try {
            int n = CSVUtil.importTasksFromCSV(f);
            reloadDataAndRefreshCalendar(); // NEW: Use enhanced reload method
            info("Import Tasks", "Imported: " + n + " row(s).");
        } catch (Exception ex) {
            error("Import Tasks Failed", ex.getMessage());
            ex.printStackTrace();
        }
    }

    private void exportPlants() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Export Plants CSV");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
        fc.setInitialFileName("plants.csv");
        File f = fc.showSaveDialog(taskTable.getScene().getWindow());
        if (f == null) return;
        try {
            CSVUtil.exportPlantsToCSV(f);
            info("Export Plants", "Exported successfully:\n" + f.getAbsolutePath());
        } catch (Exception ex) {
            error("Export Plants Failed", ex.getMessage());
            ex.printStackTrace();
        }
    }

    private void importPlants() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Import Plants CSV");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
        File f = fc.showOpenDialog(taskTable.getScene().getWindow());
        if (f == null) return;
        try {
            int n = CSVUtil.importPlantsFromCSV(f);
            reloadDataAndRefreshCalendar(); // NEW: Use enhanced reload method
            info("Import Plants", "Imported: " + n + " row(s).");
        } catch (Exception ex) {
            error("Import Plants Failed", ex.getMessage());
            ex.printStackTrace();
        }
    }

    // Utility methods for dialogs
    private void info(String title, String msg) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, msg, ButtonType.OK);
        a.setHeaderText(title);
        a.showAndWait();
    }
    
    private void error(String title, String msg) {
        Alert a = new Alert(Alert.AlertType.ERROR, msg, ButtonType.OK);
        a.setHeaderText(title);
        a.showAndWait();
    }
}