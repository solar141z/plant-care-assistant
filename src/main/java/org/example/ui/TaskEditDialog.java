package org.example.ui;

import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import org.example.model.Plant;
import org.example.model.Task;

import java.time.LocalDate;
import java.util.List;

public class TaskEditDialog extends Dialog<Task> {
    private final Task task;
    private final ComboBox<Plant> plantComboBox;
    private final TextField activityField;
    private final Spinner<Integer> intervalSpinner;
    private final DatePicker nextDuePicker;
    private final CheckBox completedCheckBox;
    private final DatePicker completedDatePicker;

    public TaskEditDialog(Task task, List<Plant> plants) {
        this.task = task;
        
        setTitle("Edit Task");
        setHeaderText("Edit Task #" + task.getId());
        
        // Create the custom dialog pane
        DialogPane dialogPane = getDialogPane();
        dialogPane.getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        
        // Create form fields
        plantComboBox = new ComboBox<>(FXCollections.observableArrayList(plants));
        activityField = new TextField();
        intervalSpinner = new Spinner<>(1, 365, 1);
        intervalSpinner.setEditable(true);
        nextDuePicker = new DatePicker();
        completedCheckBox = new CheckBox();
        completedDatePicker = new DatePicker();
        
        // Set current values
        Plant currentPlant = plants.stream()
            .filter(p -> p.getId() == task.getPlantId())
            .findFirst()
            .orElse(null);
        plantComboBox.setValue(currentPlant);
        activityField.setText(task.getActivity());
        intervalSpinner.getValueFactory().setValue(task.getIntervalDays());
        nextDuePicker.setValue(task.getNextDue());
        completedCheckBox.setSelected(task.isCompleted());
        completedDatePicker.setValue(task.getCompletedDate());
        
        // Enable/disable completed date picker based on completed checkbox
        completedDatePicker.setDisable(!task.isCompleted());
        completedCheckBox.selectedProperty().addListener((obs, oldVal, newVal) -> {
            completedDatePicker.setDisable(!newVal);
            if (newVal && completedDatePicker.getValue() == null) {
                completedDatePicker.setValue(LocalDate.now());
            } else if (!newVal) {
                completedDatePicker.setValue(null);
            }
        });
        
        // Create layout
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));
        
        grid.add(new Label("Plant:"), 0, 0);
        grid.add(plantComboBox, 1, 0);
        grid.add(new Label("Activity:"), 0, 1);
        grid.add(activityField, 1, 1);
        grid.add(new Label("Interval (days):"), 0, 2);
        grid.add(intervalSpinner, 1, 2);
        grid.add(new Label("Next Due Date:"), 0, 3);
        grid.add(nextDuePicker, 1, 3);
        grid.add(new Label("Completed:"), 0, 4);
        grid.add(completedCheckBox, 1, 4);
        grid.add(new Label("Completed Date:"), 0, 5);
        grid.add(completedDatePicker, 1, 5);
        
        dialogPane.setContent(grid);
        
        // Enable/disable OK button based on validation
        Button okButton = (Button) dialogPane.lookupButton(ButtonType.OK);
        okButton.addEventFilter(javafx.event.ActionEvent.ACTION, event -> {
            if (!validateInput()) {
                event.consume(); // Prevent dialog from closing
            }
        });
        
        // Convert the result when OK is pressed
        setResultConverter(dialogButton -> {
            if (dialogButton == ButtonType.OK && validateInput()) {
                Task updatedTask = new Task();
                updatedTask.setId(task.getId());
                updatedTask.setPlantId(plantComboBox.getValue().getId());
                updatedTask.setActivity(activityField.getText().trim());
                updatedTask.setIntervalDays(intervalSpinner.getValue());
                updatedTask.setNextDue(nextDuePicker.getValue());
                updatedTask.setCompleted(completedCheckBox.isSelected());
                updatedTask.setCompletedDate(completedDatePicker.getValue());
                return updatedTask;
            }
            return null;
        });
        
        // Focus on activity field
        javafx.application.Platform.runLater(activityField::requestFocus);
    }
    
    private boolean validateInput() {
        StringBuilder errors = new StringBuilder();
        
        if (plantComboBox.getValue() == null) {
            errors.append("Please select a plant.\n");
        }
        
        String activity = activityField.getText();
        if (activity == null || activity.trim().isEmpty()) {
            errors.append("Please enter an activity.\n");
        }
        
        if (intervalSpinner.getValue() == null || intervalSpinner.getValue() < 1) {
            errors.append("Interval must be at least 1 day.\n");
        }
        
        if (nextDuePicker.getValue() == null) {
            errors.append("Please select a next due date.\n");
        }
        
        if (completedCheckBox.isSelected() && completedDatePicker.getValue() == null) {
            errors.append("Please enter a completed date for completed tasks.\n");
        }
        
        if (errors.length() > 0) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Validation Error");
            alert.setHeaderText("Please fix the following errors:");
            alert.setContentText(errors.toString());
            alert.showAndWait();
            return false;
        }
        
        return true;
    }
}