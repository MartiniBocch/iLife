package com.example.ilife;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "iLife.db";
    private static final int DATABASE_VERSION = 3;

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

        createWellnessTable(db);
        addTaskColumns(db);
        seedSampleData(db);
    }

    private void seedSampleData(SQLiteDatabase db) {
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                .format(new Date());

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

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            addTaskColumns(db);
        }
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

// Task CRUD methods for TasksActivity

    public Cursor getAllTasks() {
        return getReadableDatabase().rawQuery("SELECT * FROM tasks ORDER BY due_date ASC, id DESC", null);
    }

    public boolean addTask(String title, String dueDate, String category, int priority,
                           String notes, boolean isProject, boolean started, boolean completed) {
        ContentValues cv = new ContentValues();
        cv.put("title", title);
        cv.put("due_date", dueDate);
        cv.put("category", category);
        cv.put("priority", priority);
        cv.put("notes", notes);
        cv.put("is_project", isProject ? 1 : 0);
        cv.put("started", started ? 1 : 0);
        cv.put("completed", completed ? 1 : 0);
        return getWritableDatabase().insert("tasks", null, cv) != -1;
    }

    public boolean updateTask(long id, String title, String dueDate, String category, int priority,
                              String notes, boolean isProject, boolean started, boolean completed) {
        ContentValues cv = new ContentValues();
        cv.put("title", title);
        cv.put("due_date", dueDate);
        cv.put("category", category);
        cv.put("priority", priority);
        cv.put("notes", notes);
        cv.put("is_project", isProject ? 1 : 0);
        cv.put("started", started ? 1 : 0);
        cv.put("completed", completed ? 1 : 0);
        return getWritableDatabase().update("tasks", cv, "id = ?", new String[]{String.valueOf(id)}) > 0;
    }

    public boolean updateTaskCompleted(long id, boolean completed) {
        ContentValues cv = new ContentValues();
        cv.put("completed", completed ? 1 : 0);
        return getWritableDatabase().update("tasks", cv, "id = ?", new String[]{String.valueOf(id)}) > 0;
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

 // @hayley Additional task columns
    private void addTaskColumns(SQLiteDatabase db) {
        db.execSQL("ALTER TABLE tasks ADD COLUMN category TEXT NOT NULL DEFAULT 'Personal'");
        db.execSQL("ALTER TABLE tasks ADD COLUMN priority INTEGER NOT NULL DEFAULT 1");
        db.execSQL("ALTER TABLE tasks ADD COLUMN notes TEXT NOT NULL DEFAULT ''");
        db.execSQL("ALTER TABLE tasks ADD COLUMN is_project INTEGER NOT NULL DEFAULT 0");
        db.execSQL("ALTER TABLE tasks ADD COLUMN started INTEGER NOT NULL DEFAULT 0");
    }

    // Task Manager
    // --- Calendar & Dashboard Task Helpers ---

     public List<CalendarActivity.CalendarTaskItem> getAllCalendarTasks() {
         List<CalendarActivity.CalendarTaskItem> list = new ArrayList<>();
         SQLiteDatabase db = this.getReadableDatabase();
         Cursor cursor = db.rawQuery(
                 "SELECT id, title, due_date, completed FROM tasks ORDER BY due_date ASC, id ASC",
                 null
         );
         while (cursor.moveToNext()) {
             long id = cursor.getLong(0);
             String title = cursor.getString(1);
             String dueDate = cursor.getString(2);
             boolean completed = cursor.getInt(3) == 1;
             list.add(new CalendarActivity.CalendarTaskItem(id, title, dueDate, "Task", completed));
         }
         cursor.close();
         return list;
    }

    public List<CalendarActivity.CalendarProjectItem> getAllCalendarProjects() {
        return new ArrayList<>();
    }

    // Prepare task data
    private ContentValues taskValues(String title, String date, String category,
        int priority, String notes, boolean project, boolean started, boolean completed) {

        ContentValues cv = new ContentValues();
        cv.put("title", title);
        cv.put("due_date", date);
        cv.put("category", category);
        cv.put("priority", priority);
        cv.put("notes", notes);
        cv.put("is_project", project ? 1 : 0);
        cv.put("started", started ? 1 : 0);
        cv.put("completed", completed ? 1 : 0);

        return cv;
    }

    // Update checkbox completion
//    public boolean updateTaskCompleted(long id, boolean completed) {
//        ContentValues cv = new ContentValues();
//        cv.put("completed", completed ? 1 : 0);
//
//        return getWritableDatabase().update("tasks", cv, "id = ?", new String[]{String.valueOf(id)}) == 1;
//    }

    // Delete task
    public boolean deleteTask(long id) {
        return getWritableDatabase().delete("tasks", "id = ?", new String[]{String.valueOf(id)}) == 1;
    }

    // Wellness & Overload Detector Helpers
    public static class WellnessLog {
        public long id;
        public String date;
        public String mood;
        public float sleepHours;
        public int waterGlasses;
        public String diaryNote;

        public WellnessLog(long id, String date, String mood, float sleepHours, int waterGlasses, String diaryNote) {
            this.id = id;
            this.date = date;
            this.mood = mood;
            this.sleepHours = sleepHours;
            this.waterGlasses = waterGlasses;
            this.diaryNote = diaryNote;
        }
    }

    private void createWellnessTable(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS wellness_logs (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "log_date TEXT UNIQUE, " +
                "mood TEXT, " +
                "sleep_hours REAL, " +
                "water_glasses INTEGER, " +
                "diary_note TEXT)");
    }

    public WellnessLog getTodayWellnessLog() {
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                .format(new Date());
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT id, log_date, mood, sleep_hours, water_glasses, diary_note FROM wellness_logs WHERE log_date = ? LIMIT 1", new String[]{today});
        WellnessLog log = null;
        if (cursor.moveToFirst()) {
            log = new WellnessLog(
                    cursor.getLong(0),
                    cursor.getString(1),
                    cursor.getString(2),
                    cursor.getFloat(3),
                    cursor.getInt(4),
                    cursor.getString(5)
            );
        }
        cursor.close();
        return log;
    }

    public List<WellnessLog> getRecentWellnessLogs(int limit) {
        List<WellnessLog> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT id, log_date, mood, sleep_hours, water_glasses, diary_note FROM wellness_logs ORDER BY log_date DESC, id DESC LIMIT " + limit, null);
        while (cursor.moveToNext()) {
            list.add(new WellnessLog(
                    cursor.getLong(0),
                    cursor.getString(1),
                    cursor.getString(2),
                    cursor.getFloat(3),
                    cursor.getInt(4),
                    cursor.getString(5)
            ));
        }
        cursor.close();
        return list;
    }

    public void saveOrUpdateWellnessLog(String date, String mood, float sleepHours, int waterGlasses, String diaryNote) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("log_date", date);
        cv.put("mood", mood);
        cv.put("sleep_hours", sleepHours);
        cv.put("water_glasses", waterGlasses);
        cv.put("diary_note", diaryNote);

        int rows = db.update("wellness_logs", cv, "log_date = ?", new String[]{date});
        if (rows == 0) {
            db.insert("wellness_logs", null, cv);
        }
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
}