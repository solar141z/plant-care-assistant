package org.example;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.example.schedule.SchedulerService;
import org.example.util.DBUtil;

public class MainApp extends Application {

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage primaryStage) throws Exception {
        // 1. 初始化数据库（建表）
        DBUtil.initDatabase();

        // 2. 启动调度引擎（每天零点自动执行；也可随时调用 runOnce()）
        SchedulerService scheduler = new SchedulerService();
        scheduler.startDaily();
        // 如需手动立刻触发一次调度：
        // scheduler.runOnce();

        // 3. 加载 Calendar 界面
        Parent root = FXMLLoader.load(
                getClass().getResource("/CalendarView.fxml")
        );

        // 4. 创建场景并应用样式
        Scene scene = new Scene(root, 900, 700);
        scene.getStylesheets().add(
                getClass().getResource("/styles.css").toExternalForm()
        );

        // 5. 显示窗口
        primaryStage.setTitle("Plant Care Assistant");
        primaryStage.setScene(scene);
        primaryStage.show();
    }
}



