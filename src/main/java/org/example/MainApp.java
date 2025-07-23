package org.example;

import javafx.application.Application;
import org.example.util.DBUtil;

public class MainApp {
    public static void main(String[] args) {
        try {
            DBUtil.initDatabase();
        } catch (Exception e) {
            e.printStackTrace();
            System.exit(1);
        }
        Application.launch();  // JavaFX 启动
    }
}

