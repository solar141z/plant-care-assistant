package org.example.schedule;

import org.example.dao.TaskDAO;
import org.example.dao.impl.TaskDAOImpl;
import org.example.model.Task;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.*;

public class SchedulerService {
    private final ScheduledExecutorService executor =
            Executors.newSingleThreadScheduledExecutor();
    private final TaskDAO taskDAO = new TaskDAOImpl();

    /** 启动定时任务，每天凌晨执行一次 */
    public void startDaily() {
        long initialDelay = computeInitialDelay();
        executor.scheduleAtFixedRate(this::processTasks,
                initialDelay,
                TimeUnit.DAYS.toSeconds(1),
                TimeUnit.SECONDS);
    }

    /** 计算到次日 00:00 的延迟秒数 */
    private long computeInitialDelay() {
        LocalDate now = LocalDate.now();
        long secsNow = java.time.LocalTime.now().toSecondOfDay();
        long secsInDay = TimeUnit.DAYS.toSeconds(1);
        return secsInDay - secsNow;
    }

    /** 手动触发一次调度（测试或 UI 按钮调用） */
    public void runOnce() {
        processTasks();
    }

    /** 任务处理逻辑：更新 overdue 任务的 nextDue */
    private void processTasks() {
        try {
            List<Task> all = taskDAO.findAll();
            LocalDate today = LocalDate.now();
            for (Task t : all) {
                LocalDate due = t.getNextDue();
                if (!due.isAfter(today)) {
                    // 到期或过期，更新下次执行日期
                    LocalDate newDue = due.plusDays(t.getIntervalDays());
                    t.setNextDue(newDue);
                    taskDAO.update(t);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    /** 停止调度 */
    public void stop() {
        executor.shutdown();
    }
}

