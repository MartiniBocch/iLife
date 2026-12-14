package com.example.ilife;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "iLife.db";
    private static final int DATABASE_VERSION = 1;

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

        db.execSQL("CREATE TABLE finances (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "title TEXT, " +
                "type TEXT, " +
                "amount REAL)");

        seedSampleData(db);
    }

    private void seedSampleData(SQLiteDatabase db) {
        String today = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
                .format(new java.util.Date());

        // Sample Tasks for today
        insertTaskRaw(db, "Complete ITS62204 Android Wireframes", today, 1);
        insertTaskRaw(db, "Review SQLite CRUD implementation", today, 0);

        // Sample Health Log
        ContentValues health = new ContentValues();
        health.put("log_date", today);
        health.put("cycle_phase", "Follicular");
        db.insert("health_logs", null, health);

        // Sample Finances
        insertFinanceRaw(db, "Part-time Allowance", "income", 1500.00);
        insertFinanceRaw(db, "Groceries & Coffee", "expense", 240.50);
    }

    private void insertTaskRaw(SQLiteDatabase db, String title, String dueDate, int completed) {
        ContentValues cv = new ContentValues();
        cv.put("title", title);
        cv.put("due_date", dueDate);
        cv.put("completed", completed);
        db.insert("tasks", null, cv);
    }

    private void insertFinanceRaw(SQLiteDatabase db, String title, String type, double amount) {
        ContentValues cv = new ContentValues();
        cv.put("title", title);
        cv.put("type", type);
        cv.put("amount", amount);
        db.insert("finances", null, cv);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS tasks");
        db.execSQL("DROP TABLE IF EXISTS health_logs");
        db.execSQL("DROP TABLE IF EXISTS finances");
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
}
