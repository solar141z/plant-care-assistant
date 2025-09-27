package org.example.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * SQLite 初始化与迁移工具。
 * - 首次运行：创建 Plant / Task 表
 * - Week 8 升级：为 Task 表自动追加 completed / completed_date 两列（若已存在则忽略）
 */
public class DBUtil {

    // 数据库文件位于项目根目录：plantcare.db
    private static final String DB_URL = "jdbc:sqlite:plantcare.db";

    static {
        // 可选：显式加载驱动（多数情况下不需要，但加上更稳）
        try { Class.forName("org.sqlite.JDBC"); } catch (ClassNotFoundException ignore) {}
    }

    /** 获取连接，并开启 SQLite 外键支持 */
    public static Connection getConn() throws SQLException {
        Connection conn = DriverManager.getConnection(DB_URL);
        try (Statement s = conn.createStatement()) {
            s.execute("PRAGMA foreign_keys = ON");
        }
        return conn;
    }

    /** 初始化数据库（建表 + 执行必要的迁移） */
    public static void initDatabase() throws SQLException {
        // 1) 建表（如不存在）
        try (Connection conn = getConn(); Statement stmt = conn.createStatement()) {
            // 植物表
            stmt.execute(
                    "CREATE TABLE IF NOT EXISTS Plant (" +
                            "  id INTEGER PRIMARY KEY AUTOINCREMENT," +
                            "  name TEXT NOT NULL," +
                            "  species TEXT," +
                            "  purchase_date TEXT," +
                            "  photo_path TEXT" +
                            ")"
            );

            // 任务表（基础列）
            stmt.execute(
                    "CREATE TABLE IF NOT EXISTS Task (" +
                            "  id INTEGER PRIMARY KEY AUTOINCREMENT," +
                            "  plant_id INTEGER NOT NULL," +
                            "  activity TEXT NOT NULL," +
                            "  interval_days INTEGER NOT NULL," +
                            "  next_due TEXT NOT NULL," +
                            "  FOREIGN KEY (plant_id) REFERENCES Plant(id) ON DELETE CASCADE" +
                            ")"
            );

            // 可选索引（加速查询，不影响逻辑）
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_task_plant ON Task(plant_id)");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_task_nextdue ON Task(next_due)");
        }

        // 2) 迁移：Week 8 新增列（若已存在会抛错，捕获后忽略）
        ensureTaskCompletionColumns();
    }

    /** Week 8 迁移：为 Task 表追加 completed / completed_date 两列（幂等） */
    private static void ensureTaskCompletionColumns() {
        // 添加 completed 列（默认 0）
        ensureColumnExists("Task", "completed", "INTEGER", "DEFAULT 0");

        // 添加 completed_date 列（默认 NULL）
        ensureColumnExists("Task", "completed_date", "TEXT", null);
    }

    /**
     * 幂等添加列：如已存在则忽略异常。
     * @param table  表名
     * @param column 列名
     * @param type   列类型（如 TEXT / INTEGER）
     * @param extra  额外子句（如 DEFAULT 0），可为 null
     */
    private static void ensureColumnExists(String table, String column, String type, String extra) {
        String sql = "ALTER TABLE " + table + " ADD COLUMN " + column + " " + type +
                (extra != null ? " " + extra : "");
        try (Connection conn = getConn(); Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
        } catch (SQLException ignore) {
            // 多数情况下：列已存在时会抛 "duplicate column name"；这里安全忽略即可
        }
    }
}


