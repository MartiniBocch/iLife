package com.example.ilife;

import androidx.core.splashscreen.SplashScreen;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.card.MaterialCardView;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class HomeActivity extends BaseDrawerActivity {

    private DatabaseHelper dbHelper;
    private String todayStr;

    private TextView tvDateLabel, tvBalanceValue, tvTodo1Label, tvTodo1Tag, tvTodo1Title, tvTodo1Time,
            tvTodo2Label, tvTodo2Tag, tvTodo2Title, tvTodo2Time;
    
    private MaterialCardView cardTodo1, cardTodo2;

    
    private CalendarWidgetHelper calendarHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        // Initialise iLife splash screen
        SplashScreen splashScreen = SplashScreen.installSplashScreen(this);

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        // Fade out the splash screen when the dashboard is ready
        splashScreen.setOnExitAnimationListener(provider -> {
            provider.getView().animate().alpha(0f).setDuration(300).withEndAction(provider::remove).start();
        });

        Toolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle("Home");
        setupDrawer(toolbar, R.id.nav_home);

        dbHelper = new DatabaseHelper(this);

        tvDateLabel = findViewById(R.id.tv_date_label);
        
        //Card to-do 1
        cardTodo1 = findViewById(R.id.card_todo_1);
        tvTodo1Label = findViewById(R.id.tv_todo_1_label);
        tvTodo1Tag = findViewById(R.id.tv_todo_1_tag);
        tvTodo1Title = findViewById(R.id.tv_todo_1_title);
        tvTodo1Time = findViewById(R.id.tv_todo_1_time);

        //Card to-do 2
        cardTodo2 = findViewById(R.id.card_todo_2);
        tvTodo2Label = findViewById(R.id.tv_todo_2_label);
        tvTodo2Tag = findViewById(R.id.tv_todo_2_tag);
        tvTodo2Title = findViewById(R.id.tv_todo_2_title);
        tvTodo2Time = findViewById(R.id.tv_todo_2_time);

        View embeddedCalendar = findViewById(R.id.embedded_calendar);
        calendarHelper = new CalendarWidgetHelper(this, embeddedCalendar, dbHelper);

        MaterialCardView cardFinances = findViewById(R.id.card_finances);
        if (cardFinances != null) {
          cardFinances.setOnClickListener(v ->
                startActivity(new Intent(this, FinancesActivity.class)));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadDashboardData();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void loadDashboardData() {
        Date now = new Date();

        SimpleDateFormat displayFormat = new SimpleDateFormat("EEEE, MMMM d", Locale.getDefault());
        if (tvDateLabel != null) {
            tvDateLabel.setText(displayFormat.format(now).toUpperCase(Locale.getDefault()));
        }

        todayStr = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(now);

        // 1. load Today's To-Do 
        List<CalendarActivity.CalendarTaskItem> allTasks = dbHelper.getAllCalendarTasks();
        List<CalendarActivity.CalendarTaskItem> todayTasks = new ArrayList<>();
        for (CalendarActivity.CalendarTaskItem t : allTasks) {
            if (todayStr.equals(t.dueDate)) {
                todayTasks.add(t);
            }
        }
        List<CalendarActivity.CalendarTaskItem> displayTasks = todayTasks.isEmpty() ? allTasks : todayTasks;

        if (!displayTasks.isEmpty()) {
            CalendarActivity.CalendarTaskItem t1 = displayTasks.get(0);
            cardTodo1.setVisibility(View.VISIBLE);
            tvTodo1Label.setText("Task 1");
            tvTodo1Tag.setText(capitalize(t1.category));
            tvTodo1Title.setText(t1.title);
            tvTodo1Time.setText(t1.dueDate != null ? t1.dueDate.toUpperCase(Locale.getDefault()) : "TODAY");
        } else {
            tvTodo1Label.setText("Task 1");
            tvTodo1Tag.setText("General");
            tvTodo1Title.setText("No tasks yet");
            tvTodo1Time.setText("ALL CLEAR");
        }

        if (displayTasks.size() >= 2) {
            CalendarActivity.CalendarTaskItem t2 = displayTasks.get(1);
            cardTodo2.setVisibility(View.VISIBLE);
            tvTodo2Label.setText("Task 2");
            tvTodo2Tag.setText(capitalize(t2.category));
            tvTodo2Title.setText(t2.title);
            tvTodo2Time.setText(t2.dueDate != null ? t2.dueDate.toUpperCase(Locale.getDefault()) : "TODAY");
        } else {
            cardTodo2.setVisibility(View.GONE);
        }

        if (calendarHelper != null) {
            calendarHelper.refreshData();
}

//        if (tvBalanceValue != null) {
//            double balance = dbHelper.getCurrentBalance();
//            NumberFormat currencyFormat = NumberFormat.getNumberInstance(Locale.UK);
//            currencyFormat.setMinimumFractionDigits(2);
//            currencyFormat.setMaximumFractionDigits(2);
//            tvBalanceValue.setText("£" + currencyFormat.format(balance));
//        }
    }

    private String capitalize(String text) {
        if (text == null || text.isEmpty()) return "General";
        return text.substring(0, 1).toUpperCase(Locale.getDefault()) + text.substring(1);
    }

    @Override
    protected void onDestroy() {
        if (dbHelper != null) {
            dbHelper.close();
        }
        super.onDestroy();
    }
}