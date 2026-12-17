package com.example.ilife;

import android.database.Cursor;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.Toolbar;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class WorkActivity extends BaseDrawerActivity {
    DatabaseHelper dbHelper;
    TextView txtWeekHours,txtWeekEarnings;
    EditText editDate,editHours, editRate,editNotes;
    Button btnSave;
    ListView lstWork;

    ArrayList<Integer> workIds = new ArrayList<>();
    ArrayList<String> workRows = new ArrayList<>();
    int editingId = -1; // -1 means new log

    SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd",Locale.getDefault());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_work);

        Toolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle("Work");
        setupDrawer(toolbar, R.id.nav_work);

        dbHelper = new DatabaseHelper(this);

        txtWeekHours = findViewById(R.id.txtWeekHours);
        txtWeekEarnings = findViewById(R.id.txtWeekEarnings);
        editDate = findViewById(R.id.editDate);
        editHours = findViewById(R.id.editHours);
        editRate = findViewById(R.id.editRate);
        editNotes = findViewById(R.id.editNotes);
        btnSave = findViewById(R.id.btnSave);
        lstWork = findViewById(R.id.lstWork);

        dateFormat.setLenient(false); // so stuff like 2026-13-45 gets rejected
        editDate.setText(dateFormat.format(new Date())); //default to today

        btnSave.setOnClickListener(v -> saveWorkLog());

        // tap = edit
        lstWork.setOnItemClickListener((parent, view, position, id) -> editWorkLog(position));

        // long press = delete
        lstWork.setOnItemLongClickListener((parent, view, position, id) -> {
            deleteWorkLog(position);
            return true;
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadWorkLogs();
    }

    @Override
    protected void onDestroy() {
        dbHelper.close();
        super.onDestroy();
    }

    void editWorkLog(int position) {
        editingId = workIds.get(position);

        // same order as the list, so position works here
        Cursor cursor = dbHelper.getAllWorkLogs();
        cursor.moveToPosition(position);
        editDate.setText(cursor.getString(cursor.getColumnIndexOrThrow("date")));
        editHours.setText(String.valueOf(cursor.getDouble(cursor.getColumnIndexOrThrow("hours"))));
        editRate.setText(String.valueOf(cursor.getDouble(cursor.getColumnIndexOrThrow("hourly_rate"))));
        editNotes.setText(cursor.getString(cursor.getColumnIndexOrThrow("notes")));
        cursor.close();

        btnSave.setText("Update");
    }

    void deleteWorkLog(int position) {
        int id = workIds.get(position);
        new AlertDialog.Builder(this)
                .setTitle("Delete")
                .setMessage("Delete this log?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    dbHelper.deleteWorkLog(id);
                    Toast.makeText(this, "Work log deleted", Toast.LENGTH_SHORT).show();
                    clearForm();
                    loadWorkLogs();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    void loadWorkLogs() {
        workIds.clear();
        workRows.clear();

        Cursor cursor = dbHelper.getAllWorkLogs();
        while (cursor.moveToNext()) {
            int id = cursor.getInt(cursor.getColumnIndexOrThrow("id"));
            String date = cursor.getString(cursor.getColumnIndexOrThrow("date"));
            double hours = cursor.getDouble(cursor.getColumnIndexOrThrow("hours"));
            double rate = cursor.getDouble(cursor.getColumnIndexOrThrow("hourly_rate"));
            String notes = cursor.getString(cursor.getColumnIndexOrThrow("notes"));

            workIds.add(id);
            double pay = hours*rate;
            workRows.add(String.format("%s   %.1f h x RM %.2f = RM %.2f\n%s", date, hours, rate, pay, notes));
        }
        cursor.close();

        lstWork.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, workRows));

        // "this week" = today + the 6 days before
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DAY_OF_YEAR, -6);
        double[] week = dbHelper.getWeeklyWorkTotals(dateFormat.format(calendar.getTime()));
        //week[0] = hours, week[1] = money
        txtWeekHours.setText(String.format("%.1f hours", week[0]));
        txtWeekEarnings.setText(String.format("RM %.2f earned", week[1]));
    }

    void saveWorkLog() {
        String date = editDate.getText().toString().trim();
        String hoursText = editHours.getText().toString().trim();
        String rateText = editRate.getText().toString().trim();
        String notes = editNotes.getText().toString().trim();

        try {
            dateFormat.parse(date);
        } catch (ParseException e) {
            editDate.setError("Use the format yyyy-MM-dd");
            return;
        }
        double hours;
        double rate;
        try {
            hours = Double.parseDouble(hoursText);
        } catch (NumberFormatException e) {
            editHours.setError("How many hours?");
            return;
        }
        try {
            rate = Double.parseDouble(rateText);
        } catch (NumberFormatException e) {
            editRate.setError("Enter rate");
            return;
        }
        if(hours<=0 || hours>24){
            editHours.setError("hours must be 0-24");
            return;
        }
        if (rate <= 0) {
            editRate.setError("Rate must be more than 0");
            return;
        }

        if (editingId == -1) {
            dbHelper.addWorkLog(date, hours, rate, notes);
            Toast.makeText(this, String.format("Saved: RM %.2f earned", hours * rate), Toast.LENGTH_SHORT).show();
        } else {
            dbHelper.updateWorkLog(editingId, date, hours, rate, notes);
            Toast.makeText(this, "Updated", Toast.LENGTH_SHORT).show();
        }

        clearForm();
        loadWorkLogs();
    }

    void clearForm() {
        editingId = -1;
        editDate.setText(dateFormat.format(new Date()));
        editHours.setText("");
        editRate.setText("");
        editNotes.setText("");
        btnSave.setText("Add");
    }
}
