package com.example.ilife;

import java.util.List;

public class OverloadDetector {

    public static class OverloadStatus {
        public final boolean isOverloaded;
        public final int lowSleepDays;
        public final int pendingTasks;
        public final String message;

        public OverloadStatus(boolean isOverloaded, int lowSleepDays, int pendingTasks, String message) {
            this.isOverloaded = isOverloaded;
            this.lowSleepDays = lowSleepDays;
            this.pendingTasks = pendingTasks;
            this.message = message;
        }
    }

    public static OverloadStatus evaluate(DatabaseHelper dbHelper) {
        List<DatabaseHelper.WellnessLog> recentLogs = dbHelper.getRecentWellnessLogs(7);
        int lowSleepDays = 0;
        for (DatabaseHelper.WellnessLog log : recentLogs) {
            if (log.sleepHours > 0 && log.sleepHours < 6.0f) {
                lowSleepDays++;
            }
        }

        int pendingTasks = dbHelper.getPendingTaskCount();
        boolean isOverloaded = (lowSleepDays >= 3) && (pendingTasks >= 2);

        String message;
        if (isOverloaded) {
            message = "Overload Alert: You slept under 6 hrs on " + lowSleepDays
                    + " of the last 7 days with " + pendingTasks
                    + " uncompleted tasks. Consider prioritizing rest tonight.";
        } else if (lowSleepDays >= 3) {
            message = "Sleep Watch: You logged under 6 hrs of sleep on " + lowSleepDays
                    + " recent days, though your task queue (" + pendingTasks + ") is manageable.";
        } else {
            message = "Balanced: " + lowSleepDays + " low-sleep days in the past week and "
                    + pendingTasks + " active tasks.";
        }

        return new OverloadStatus(isOverloaded, lowSleepDays, pendingTasks, message);
    }
}