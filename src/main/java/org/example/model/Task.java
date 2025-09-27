package org.example.model;

import java.time.LocalDate;

public class Task {
    private int id;
    private int plantId;
    private String activity;
    private int intervalDays;
    private LocalDate nextDue;

    // 新增
    private boolean completed;
    private LocalDate completedDate;

    // 兼容旧用法的构造器
    public Task(int id, int plantId, String activity, int intervalDays, LocalDate nextDue) {
        this(id, plantId, activity, intervalDays, nextDue, false, null);
    }

    public Task(int id, int plantId, String activity, int intervalDays, LocalDate nextDue,
                boolean completed, LocalDate completedDate) {
        this.id = id;
        this.plantId = plantId;
        this.activity = activity;
        this.intervalDays = intervalDays;
        this.nextDue = nextDue;
        this.completed = completed;
        this.completedDate = completedDate;
    }

    public Task() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getPlantId() { return plantId; }
    public void setPlantId(int plantId) { this.plantId = plantId; }

    public String getActivity() { return activity; }
    public void setActivity(String activity) { this.activity = activity; }

    public int getIntervalDays() { return intervalDays; }
    public void setIntervalDays(int intervalDays) { this.intervalDays = intervalDays; }

    public LocalDate getNextDue() { return nextDue; }
    public void setNextDue(LocalDate nextDue) { this.nextDue = nextDue; }

    public boolean isCompleted() { return completed; }
    public void setCompleted(boolean completed) { this.completed = completed; }

    public LocalDate getCompletedDate() { return completedDate; }
    public void setCompletedDate(LocalDate completedDate) { this.completedDate = completedDate; }
}


