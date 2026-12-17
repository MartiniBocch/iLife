package com.example.ilife;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "iLife.db";
    private static final int DATABASE_VERSION = 3;

    public static class WellnessLog {
        public final int id;
        public final String date;
        public final String mood;
        public final float sleepHours;
        public final int waterGlasses;
        public final String diaryNote;

        public WellnessLog(int id, String date, String mood, float sleepHours, int waterGlasses, String diaryNote) {
            this.id = id;
            this.date = date;
            this.mood = mood;
            this.sleepHours = sleepHours;
            this.waterGlasses = waterGlasses;
            this.diaryNote = diaryNote;
        }
    }

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE tasks (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "title TEXT, " +
                "due_date TEXT, " +
                "completed INTEGER)");

        db.execSQL("CREATE TABLE health_logs (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "log_date TEXT, " +
                "cycle_phase TEXT)");

        // Aika Create finances table with category and date columns
        db.execSQL("CREATE TABLE finances (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "title TEXT, " +
                "type TEXT, " +
                "category TEXT, " +
                "amount REAL, " +
                "date TEXT)");

        db.execSQL("CREATE TABLE work_logs (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "date TEXT, " +
                "hours REAL, " +
                "hourly_rate REAL, " +
                "notes TEXT)");

        db.execSQL("CREATE TABLE wellness_logs (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "date TEXT UNIQUE, " +
                "mood TEXT, " +
                "sleep_hours REAL, " +
                "water_ml INTEGER, " +
                "diary TEXT)");

        seedSampleData(db);
    }

    private void seedSampleData(SQLiteDatabase db) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        String today = sdf.format(new Date());

        // Sample Tasks for today
        insertTaskRaw(db, "Complete ITS62204 Android Wireframes", today, 1);
        insertTaskRaw(db, "Review SQLite CRUD implementation", today, 0);
        insertTaskRaw(db, "Prepare formal test plan and screenshots", today, 0);

        // Sample Health Log
        ContentValues health = new ContentValues();
        health.put("log_date", today);
        health.put("cycle_phase", "Follicular");
        db.insert("health_logs", null, health);

        // Sample Finances
        insertFinanceRaw(db, "Part-time Allowance", "income", "Allowance", 1500.00, today);
        insertFinanceRaw(db, "Groceries & Coffee", "expense", "Food", 240.50, today);

        // Sample Work Log
        ContentValues work = new ContentValues();
        work.put("date", today);
        work.put("hours", 5);
        work.put("hourly_rate", 12);
        work.put("notes", "Cafe shift");
        //to-do function to make the work log insert more readable and consistent with other inserts
        db.insert("work_logs", null, work);

        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, -1);
        insertWellnessRaw(db, sdf.format(cal.getTime()), "Tired", 5.0, 1200, "Late night coding session.");

        cal.add(Calendar.DAY_OF_YEAR, -1);
        insertWellnessRaw(db, sdf.format(cal.getTime()), "Stressed", 5.5, 1000, "Assignment deadline approaching.");

        cal.add(Calendar.DAY_OF_YEAR, -1);
        insertWellnessRaw(db, sdf.format(cal.getTime()), "Neutral", 4.5, 1500, "Could not sleep well.");

        insertWellnessRaw(db, today, "Calm", 7.5, 1800, "Feeling productive after a good rest.");
    }

    private void insertTaskRaw(SQLiteDatabase db, String title, String dueDate, int completed) {
        ContentValues cv = new ContentValues();
        cv.put("title", title);
        cv.put("due_date", dueDate);
        cv.put("completed", completed);
        db.insert("tasks", null, cv);
    }

    private void insertFinanceRaw(SQLiteDatabase db, String title, String type, String category, double amount, String date) {
        ContentValues cv = new ContentValues();
        cv.put("title", title);
        cv.put("type", type);
        cv.put("category", category);
        cv.put("amount", amount);
        cv.put("date", date);
        db.insert("finances", null, cv);
    }

    private void insertWellnessRaw(SQLiteDatabase db, String date, String mood, double sleepHours, int waterMl, String diary) {
        ContentValues cv = new ContentValues();
        cv.put("date", date);
        cv.put("mood", mood);
        cv.put("sleep_hours", sleepHours);
        cv.put("water_ml", waterMl);
        cv.put("diary", diary);
        db.insertWithOnConflict("wellness_logs", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS tasks");
        db.execSQL("DROP TABLE IF EXISTS health_logs");
        db.execSQL("DROP TABLE IF EXISTS finances");
        db.execSQL("DROP TABLE IF EXISTS work_logs");
        onCreate(db);
    }

    // Dashboard Query 1: Returns [completedCount, totalTodayCount]
    public int[] getTodayTaskStats(String todayDate) {
        SQLiteDatabase db = this.getReadableDatabase();
        int total = 0;
        int completed = 0;
        Cursor cursor = db.rawQuery("SELECT completed FROM tasks WHERE due_date = ?", new String[]{todayDate});
        while (cursor.moveToNext()) {
            total++;
            if (cursor.getInt(0) == 1) completed++;
        }
        cursor.close();
        return new int[]{completed, total};
    }

    // Dashboard Query 2: Returns today's cyclePhase or "Log today"
    public String getTodayCyclePhase(String todayDate) {
        SQLiteDatabase db = this.getReadableDatabase();
        String phase = "Log today";
        Cursor cursor = db.rawQuery("SELECT cycle_phase FROM health_logs WHERE log_date = ? LIMIT 1", new String[]{todayDate});
        if (cursor.moveToFirst()) {
            String value = cursor.getString(0);
            if (value != null && !value.isEmpty() && !value.equalsIgnoreCase("none")) {
                phase = value;
            }
        }
        cursor.close();
        return phase;
    }

    // Dashboard Query 3: Returns (incomeTotal - expenseTotal)
    public double getCurrentBalance() {
        SQLiteDatabase db = this.getReadableDatabase();
        double income = 0;
        double expense = 0;
        Cursor cursor = db.rawQuery("SELECT type, amount FROM finances", null);
        while (cursor.moveToNext()) {
            String type = cursor.getString(0);
            double amount = cursor.getDouble(1);
            if ("income".equalsIgnoreCase(type)) income += amount;
            else if ("expense".equalsIgnoreCase(type)) expense += amount;
        }
        cursor.close();
        return income - expense;
    }
    // @aika Dashboard Query 4: Returns [hours, earnings] for the last 7 days
    public double[] getWeeklyWorkTotals(String sevenDaysAgo) {
        SQLiteDatabase db = this.getReadableDatabase();
        double hours = 0;
        double earnings = 0;
        Cursor cursor = db.rawQuery("SELECT hours, hourly_rate FROM work_logs WHERE date >= ?", new String[]{sevenDaysAgo});
        while (cursor.moveToNext()) {
            hours += cursor.getDouble(0);
            earnings += cursor.getDouble(0) * cursor.getDouble(1);
        }
        cursor.close();
        return new double[]{hours, earnings};
    }

    // @aika finance methods 

    public Cursor getAllFinances() {
        return getReadableDatabase().rawQuery("SELECT * FROM finances ORDER BY date DESC, id DESC", null);
    }

    public void addFinance(String title, String type, String category, double amount, String date) {
        insertFinanceRaw(getWritableDatabase(), title, type, category, amount, date);
    }

    public void updateFinance(int id, String title, String type, String category, double amount) {
        ContentValues cv = new ContentValues();
        cv.put("title", title);
        cv.put("type", type);
        cv.put("category", category);
        cv.put("amount", amount);
        getWritableDatabase().update("finances", cv, "id = ?", new String[]{String.valueOf(id)});
    }

    public void deleteFinance(int id) {
        getWritableDatabase().delete("finances", "id = ?", new String[]{String.valueOf(id)});
    }

    // @aika work log methods 

    public Cursor getAllWorkLogs() {
        return getReadableDatabase().rawQuery("SELECT * FROM work_logs ORDER BY date DESC, id DESC", null);
    }

    public void addWorkLog(String date, double hours, double hourlyRate, String notes) {
        ContentValues cv = new ContentValues();
        cv.put("date", date);
        cv.put("hours", hours);
        cv.put("hourly_rate", hourlyRate);
        cv.put("notes", notes);
        getWritableDatabase().insert("work_logs", null, cv);
    }

    public void updateWorkLog(int id, String date, double hours, double hourlyRate, String notes) {
        ContentValues cv = new ContentValues();
        cv.put("date", date);
        cv.put("hours", hours);
        cv.put("hourly_rate", hourlyRate);
        cv.put("notes", notes);
        getWritableDatabase().update("work_logs", cv, "id = ?", new String[]{String.valueOf(id)});
    }

    public void deleteWorkLog(int id) {
        getWritableDatabase().delete("work_logs", "id = ?", new String[]{String.valueOf(id)});
    }

    public void upsertWellnessLog(String date, String mood, double sleepHours, int waterMl, String diary) {
        insertWellnessRaw(getWritableDatabase(), date, mood, sleepHours, waterMl, diary);
    }

    public void saveOrUpdateWellnessLog(String date, String mood, float sleepHours, int waterGlasses, String diaryNote) {
        insertWellnessRaw(getWritableDatabase(), date, mood, sleepHours, waterGlasses * 250, diaryNote);
    }

    public WellnessLog getTodayWellnessLog() {
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        Cursor cursor = getWellnessByDate(today);
        WellnessLog log = null;
        if (cursor.moveToFirst()) {
            log = new WellnessLog(
                    cursor.getInt(0),
                    cursor.getString(1),
                    cursor.getString(2),
                    cursor.getFloat(3),
                    Math.round(cursor.getInt(4) / 250f),
                    cursor.getString(5)
            );
        }
        cursor.close();
        return log;
    }

    public List<WellnessLog> getRecentWellnessLogs(int limit) {
        List<WellnessLog> list = new ArrayList<>();
        Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT id, date, mood, sleep_hours, water_ml, diary FROM wellness_logs ORDER BY date DESC LIMIT ?",
                new String[]{String.valueOf(limit)});
        while (cursor.moveToNext()) {
            list.add(new WellnessLog(
                    cursor.getInt(0),
                    cursor.getString(1),
                    cursor.getString(2),
                    cursor.getFloat(3),
                    Math.round(cursor.getInt(4) / 250f),
                    cursor.getString(5)
            ));
        }
        cursor.close();
        return list;
    }

    public int getPendingTaskCount() {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT COUNT(*) FROM tasks WHERE completed = 0", null);
        int count = 0;
        if (cursor.moveToFirst()) {
            count = cursor.getInt(0);
        }
        cursor.close();
        return count;
    }

    public Cursor getWellnessByDate(String date) {
        return getReadableDatabase().rawQuery(
                "SELECT id, date, mood, sleep_hours, water_ml, diary FROM wellness_logs WHERE date = ? LIMIT 1",
                new String[]{date});
    }

    public Cursor getAllWellnessLogs() {
        return getReadableDatabase().rawQuery(
                "SELECT id, date, mood, sleep_hours, water_ml, diary FROM wellness_logs ORDER BY date DESC",
                null);
    }

    public void deleteWellnessLog(int id) {
        getWritableDatabase().delete("wellness_logs", "id = ?", new String[]{String.valueOf(id)});
    }

    public int getLowSleepDaysCount(String sevenDaysAgoDate, double thresholdHours) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT COUNT(*) FROM wellness_logs WHERE date >= ? AND sleep_hours < ?",
                new String[]{sevenDaysAgoDate, String.valueOf(thresholdHours)});
        int count = 0;
        if (cursor.moveToFirst()) {
            count = cursor.getInt(0);
        }
        cursor.close();
        return count;
    }

    public int getUpcomingUncompletedTasksCount(String todayDate) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT COUNT(*) FROM tasks WHERE completed = 0 AND due_date >= ?",
                new String[]{todayDate});
        int count = 0;
        if (cursor.moveToFirst()) {
            count = cursor.getInt(0);
        }
        cursor.close();
        return count;
    }
}