package org.example.model;

import java.time.LocalDate;

public class Task {
    private int id;
    private int plantId;
    private String activity;
    private int intervalDays;
    private LocalDate nextDue;

    public Task() {}

    public Task(int id, int plantId, String activity, int intervalDays, LocalDate nextDue) {
        this.id = id;
        this.plantId = plantId;
        this.activity = activity;
        this.intervalDays = intervalDays;
        this.nextDue = nextDue;
    }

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
}

