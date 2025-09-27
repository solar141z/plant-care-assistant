package org.example.ui;

import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.stage.Window;
import org.example.dao.PlantDAO;
import org.example.dao.TaskDAO;
import org.example.dao.impl.PlantDAOImpl;
import org.example.dao.impl.TaskDAOImpl;
import org.example.model.Plant;
import org.example.model.Task;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public class QuickAddTaskDialog {

    /** 弹出“快速新增任务”对话框；保存成功返回 true，取消/失败返回 false */
    public static boolean showAndCreate(Window owner) {
        Dialog<Boolean> dialog = new Dialog<>();
        dialog.setTitle("Quick Add Task");
        dialog.setHeaderText("Create a new care task quickly");
        if (owner != null) dialog.initOwner(owner);

        ButtonType saveBtnType = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtnType, ButtonType.CANCEL);

        // 表单
        TextField tfPlant = new TextField();
        tfPlant.setPromptText("Plant name (e.g., Monstera)");

        ComboBox<String> cbActivity = new ComboBox<>();
        cbActivity.getItems().addAll("Water", "Fertilize", "Prune", "Repot");
        cbActivity.setEditable(true);
        cbActivity.setPromptText("Activity");

        TextField tfInterval = new TextField();
        tfInterval.setPromptText("Interval (days)");
        tfInterval.setTextFormatter(new TextFormatter<>(c -> c.getControlNewText().matches("\\d*") ? c : null));

        DatePicker dpFirstDue = new DatePicker(LocalDate.now());

        GridPane grid = new GridPane();
        grid.setHgap(10); grid.setVgap(10); grid.setPadding(new Insets(10));
        grid.addRow(0, new Label("Plant:"), tfPlant);
        grid.addRow(1, new Label("Activity:"), cbActivity);
        grid.addRow(2, new Label("Interval (days):"), tfInterval);
        grid.addRow(3, new Label("First Due:"), dpFirstDue);

        dialog.getDialogPane().setContent(grid);

        // 校验：必填校验不通过则禁用保存
        Node saveBtn = dialog.getDialogPane().lookupButton(saveBtnType);
        saveBtn.setDisable(true);
        Runnable validate = () -> {
            boolean ok = !tfPlant.getText().trim().isEmpty()
                    && cbActivity.getEditor().getText() != null && !cbActivity.getEditor().getText().trim().isEmpty()
                    && tfInterval.getText() != null && !tfInterval.getText().isEmpty()
                    && !tfInterval.getText().equals("0")
                    && dpFirstDue.getValue() != null;
            saveBtn.setDisable(!ok);
        };
        tfPlant.textProperty().addListener((o, a, b) -> validate.run());
        cbActivity.getEditor().textProperty().addListener((o, a, b) -> validate.run());
        tfInterval.textProperty().addListener((o, a, b) -> validate.run());
        dpFirstDue.valueProperty().addListener((o, a, b) -> validate.run());
        validate.run();

        dialog.setResultConverter(bt -> bt == saveBtnType);

        // 处理保存
        dialog.setOnCloseRequest(evt -> {
            if (dialog.getResult() == null || !dialog.getResult()) return;
            String plantName = tfPlant.getText().trim();
            String activity = cbActivity.getEditor().getText().trim();
            int interval = Integer.parseInt(tfInterval.getText());
            LocalDate firstDue = dpFirstDue.getValue();

            PlantDAO plantDAO = new PlantDAOImpl();
            TaskDAO taskDAO = new TaskDAOImpl();

            try {
                // 1) 找到或新建植物（create 可能是 void，不返回 Plant）
                Plant target = null;
                List<Plant> all = plantDAO.findAll();
                for (Plant p : all) {
                    if (p.getName() != null && p.getName().equalsIgnoreCase(plantName)) { target = p; break; }
                }
                if (target == null) {
                    target = new Plant();
                    target.setName(plantName);
                    // species/purchase_date/photo_path 可留空
                    plantDAO.create(target); // 不接收返回值，适配你的 DAO 签名

                    // 如果 DAO 没有把 id 回填到 target，则重新查询按名称拿回来
                    if (target.getId() <= 0) {
                        List<Plant> after = plantDAO.findAll();
                        for (Plant p : after) {
                            if (p.getName() != null && p.getName().equalsIgnoreCase(plantName)) { target = p; break; }
                        }
                    }
                }

                // 保护性检查：仍然没有取到 id 就报错提示
                if (target == null || target.getId() <= 0) {
                    throw new SQLException("Failed to resolve Plant ID after creation/fetch.");
                }

                // 2) 新建任务
                Task t = new Task();
                t.setPlantId(target.getId());
                t.setActivity(activity);
                t.setIntervalDays(interval);
                t.setNextDue(firstDue);
                t.setCompleted(false);
                t.setCompletedDate(null);
                taskDAO.create(t); // 同理不依赖返回值

                Alert ok = new Alert(Alert.AlertType.INFORMATION, "Task created for plant \"" + plantName + "\".", ButtonType.OK);
                ok.setHeaderText("Saved");
                ok.initOwner(owner);
                ok.showAndWait();
            } catch (SQLException ex) {
                ex.printStackTrace();
                Alert err = new Alert(Alert.AlertType.ERROR, ex.getMessage(), ButtonType.OK);
                err.setHeaderText("Failed to save task");
                err.initOwner(owner);
                err.showAndWait();
                // 阻止对话框关闭（让用户可以修正）
                evt.consume();
            }
        });

        Boolean result = dialog.showAndWait().orElse(false);
        return result != null && result;
    }
}


