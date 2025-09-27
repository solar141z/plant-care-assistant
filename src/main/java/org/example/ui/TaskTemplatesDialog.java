package org.example.ui;

import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import org.example.dao.PlantDAO;
import org.example.dao.TaskDAO;
import org.example.dao.impl.PlantDAOImpl;
import org.example.dao.impl.TaskDAOImpl;
import org.example.model.Plant;
import org.example.model.Task;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TaskTemplatesDialog {

    // Pre-defined templates for common plant care activities
    private static final Map<String, Template> TEMPLATES = new HashMap<>();
    
    static {
        TEMPLATES.put("Indoor Plant Care Package", new Template("Water", 7, "Complete care for typical houseplants"));
        TEMPLATES.put("Succulent Care", new Template("Water", 14, "Low-maintenance desert plants"));
        TEMPLATES.put("Flowering Plant Care", new Template("Fertilize", 21, "Monthly fertilization for blooming plants"));
        TEMPLATES.put("Herb Garden Maintenance", new Template("Prune", 10, "Regular pruning for herbs"));
        TEMPLATES.put("Large Plant Repotting", new Template("Repot", 365, "Annual repotting for growing plants"));
        TEMPLATES.put("Tropical Plant Care", new Template("Water", 5, "High-humidity loving plants"));
        TEMPLATES.put("Orchid Care", new Template("Water", 10, "Specialized care for orchids"));
        TEMPLATES.put("Cactus Care", new Template("Water", 21, "Minimal watering for cacti"));
    }

    public static boolean showAndCreate(Window owner) {
        Dialog<Boolean> dialog = new Dialog<>();
        dialog.setTitle("Plant Care Templates");
        dialog.setHeaderText("Choose from pre-defined care templates or create custom");
        if (owner != null) dialog.initOwner(owner);

        ButtonType createBtnType = new ButtonType("Create from Template", ButtonBar.ButtonData.OK_DONE);
        ButtonType customBtnType = new ButtonType("Create Custom", ButtonBar.ButtonData.OTHER);
        dialog.getDialogPane().getButtonTypes().addAll(createBtnType, customBtnType, ButtonType.CANCEL);

        VBox content = new VBox(15);
        content.setPadding(new Insets(10));

        // Template selection
        Label templatesLabel = new Label("Popular Plant Care Templates:");
        templatesLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");
        
        ListView<String> templateList = new ListView<>();
        templateList.getItems().addAll(TEMPLATES.keySet());
        templateList.setPrefHeight(200);
        templateList.getSelectionModel().selectFirst();

        // Template details
        TextArea templateDetails = new TextArea();
        templateDetails.setEditable(false);
        templateDetails.setPrefRowCount(3);
        templateDetails.setStyle("-fx-background-color: #f8f8f8;");

        // Update details when selection changes
        templateList.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                Template template = TEMPLATES.get(newVal);
                templateDetails.setText(String.format(
                    "Activity: %s\nInterval: %d days\nDescription: %s",
                    template.activity, template.intervalDays, template.description
                ));
            }
        });

        // Initial selection
        templateList.getSelectionModel().selectFirst();

        // Plant selection
        Label plantLabel = new Label("Select Plant:");
        plantLabel.setStyle("-fx-font-weight: bold;");
        
        TextField plantField = new TextField();
        plantField.setPromptText("Plant name (existing or new)");

        DatePicker startDatePicker = new DatePicker(LocalDate.now());
        Label dateLabel = new Label("Start Date:");
        dateLabel.setStyle("-fx-font-weight: bold;");

        content.getChildren().addAll(
            templatesLabel, templateList, 
            new Label("Template Details:"), templateDetails,
            plantLabel, plantField,
            dateLabel, startDatePicker
        );

        dialog.getDialogPane().setContent(content);

        // Validation
        Node createBtn = dialog.getDialogPane().lookupButton(createBtnType);
        Node customBtn = dialog.getDialogPane().lookupButton(customBtnType);
        
        Runnable validate = () -> {
            boolean hasPlant = !plantField.getText().trim().isEmpty();
            boolean hasTemplate = templateList.getSelectionModel().getSelectedItem() != null;
            createBtn.setDisable(!hasPlant || !hasTemplate);
            customBtn.setDisable(!hasPlant);
        };
        
        plantField.textProperty().addListener((o, a, b) -> validate.run());
        templateList.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> validate.run());
        validate.run();

        dialog.setResultConverter(buttonType -> {
            if (buttonType == createBtnType) {
                return createFromTemplate(plantField.getText().trim(), 
                                        templateList.getSelectionModel().getSelectedItem(),
                                        startDatePicker.getValue(), owner);
            } else if (buttonType == customBtnType) {
                return QuickAddTaskDialog.showAndCreate(owner); // Fallback to custom dialog
            }
            return false;
        });

        return dialog.showAndWait().orElse(false);
    }

    private static boolean createFromTemplate(String plantName, String templateName, LocalDate startDate, Window owner) {
        if (templateName == null || plantName.isEmpty()) return false;

        Template template = TEMPLATES.get(templateName);
        if (template == null) return false;

        PlantDAO plantDAO = new PlantDAOImpl();
        TaskDAO taskDAO = new TaskDAOImpl();

        try {
            // Find or create plant
            Plant targetPlant = null;
            List<Plant> allPlants = plantDAO.findAll();
            for (Plant p : allPlants) {
                if (p.getName() != null && p.getName().equalsIgnoreCase(plantName)) {
                    targetPlant = p;
                    break;
                }
            }
            
            if (targetPlant == null) {
                targetPlant = new Plant();
                targetPlant.setName(plantName);
                plantDAO.create(targetPlant);

                // Re-fetch to get ID if needed
                if (targetPlant.getId() <= 0) {
                    List<Plant> afterCreate = plantDAO.findAll();
                    for (Plant p : afterCreate) {
                        if (p.getName() != null && p.getName().equalsIgnoreCase(plantName)) {
                            targetPlant = p;
                            break;
                        }
                    }
                }
            }

            if (targetPlant == null || targetPlant.getId() <= 0) {
                throw new SQLException("Failed to create or find plant: " + plantName);
            }

            // Create task from template
            Task newTask = new Task();
            newTask.setPlantId(targetPlant.getId());
            newTask.setActivity(template.activity);
            newTask.setIntervalDays(template.intervalDays);
            newTask.setNextDue(startDate);
            newTask.setCompleted(false);
            newTask.setCompletedDate(null);

            taskDAO.create(newTask);

            // Success notification
            Alert success = new Alert(Alert.AlertType.INFORMATION);
            success.setTitle("Template Applied");
            success.setHeaderText("Success!");
            success.setContentText(String.format(
                "Created %s task for '%s'\nInterval: %d days\nNext due: %s",
                template.activity, plantName, template.intervalDays, startDate
            ));
            if (owner != null) success.initOwner(owner);
            success.showAndWait();

            return true;

        } catch (SQLException ex) {
            ex.printStackTrace();
            Alert error = new Alert(Alert.AlertType.ERROR);
            error.setTitle("Template Creation Failed");
            error.setHeaderText("Error");
            error.setContentText("Failed to create task from template: " + ex.getMessage());
            if (owner != null) error.initOwner(owner);
            error.showAndWait();
            return false;
        }
    }

    private static class Template {
        final String activity;
        final int intervalDays;
        final String description;

        Template(String activity, int intervalDays, String description) {
            this.activity = activity;
            this.intervalDays = intervalDays;
            this.description = description;
        }
    }
}