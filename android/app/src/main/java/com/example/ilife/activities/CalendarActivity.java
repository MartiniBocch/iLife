package com.example.ilife;

import android.os.Bundle;
import android.view.View;
import androidx.appcompat.widget.Toolbar;

public class CalendarActivity extends BaseDrawerActivity {

    public static class CalendarTaskItem {
        public final long id;
        public final String title;
        public final String dueDate; // yyyy-MM-dd
        public final String category; // Personal, Work, Academic, etc.
        public boolean completed;

        public CalendarTaskItem(long id, String title, String dueDate, String category, boolean completed) {
            this.id = id;
            this.title = title;
            this.dueDate = dueDate;
            this.category = category;
            this.completed = completed;
        }
    }

    public static class CalendarProjectItem {
        public final long id;
        public final String title;
        public final String deadline; // yyyy-MM-dd
        public final String label;

        public CalendarProjectItem(long id, String title, String deadline, String label) {
            this.id = id;
            this.title = title;
            this.deadline = deadline;
            this.label = label != null && !label.isEmpty() ? label : "Project / Exam";
        }
    }

    private DatabaseHelper dbHelper;
    private CalendarWidgetHelper calendarHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_calendar);

        Toolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle("Calendar");
        setupDrawer(toolbar, R.id.nav_calendar);

        dbHelper = new DatabaseHelper(this);

        // Si en activity_calendar.xml usas <include android:id="@+id/calendar_widget_container" .../>,
        // puedes pasar ese ID o directamente el drawer_layout raíz:
        View rootView = findViewById(R.id.drawer_layout);
        calendarHelper = new CalendarWidgetHelper(this, rootView, dbHelper);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (calendarHelper != null) {
            calendarHelper.refreshData();
        }
    }

    @Override
    protected void onDestroy() {
        if (dbHelper != null) {
            dbHelper.close();
        }
        super.onDestroy();
    }
}