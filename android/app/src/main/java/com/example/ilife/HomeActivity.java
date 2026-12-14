package com.example.ilife;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import androidx.appcompat.widget.Toolbar;
import com.google.android.material.card.MaterialCardView;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class HomeActivity extends BaseDrawerActivity {

    private DatabaseHelper dbHelper;
    private TextView tvDateLabel, tvTasksValue, tvCycleValue, tvBalanceValue;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        Toolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle("Home");
        setupDrawer(toolbar, R.id.nav_home);

        dbHelper = new DatabaseHelper(this);

        tvDateLabel = findViewById(R.id.tv_date_label);
        tvTasksValue = findViewById(R.id.tv_tasks_value);
        tvCycleValue = findViewById(R.id.tv_cycle_value);
        tvBalanceValue = findViewById(R.id.tv_balance_value);

        MaterialCardView cardTasks = findViewById(R.id.card_tasks);
        MaterialCardView cardCycle = findViewById(R.id.card_cycle);
        MaterialCardView cardFinances = findViewById(R.id.card_finances);
        MaterialCardView cardCalendar = findViewById(R.id.card_calendar);

        // Equivalent to React useNavigate() on card click
//        cardTasks.setOnClickListener(v -> startActivity(new Intent(this, TasksActivity.class)));
//        cardCycle.setOnClickListener(v -> startActivity(new Intent(this, CycleActivity.class)));
//        cardFinances.setOnClickListener(v -> startActivity(new Intent(this, FinancesActivity.class)));
//        cardCalendar.setOnClickListener(v -> startActivity(new Intent(this, CalendarActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadDashboardData();
    }

    private void loadDashboardData() {
        Date now = new Date();

        // Format header date (e.g., MONDAY, DECEMBER 14)
        SimpleDateFormat displayFormat = new SimpleDateFormat("EEEE, MMMM d", Locale.getDefault());
        tvDateLabel.setText(displayFormat.format(now).toUpperCase(Locale.getDefault()));

        // Format SQL query date (yyyy-MM-dd)
        String todayStr = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(now);

        // 1. Today's Tasks
        int[] taskStats = dbHelper.getTodayTaskStats(todayStr);
        tvTasksValue.setText(taskStats[0] + "/" + taskStats[1]);

        // 2. Cycle Phase
        String cyclePhase = dbHelper.getTodayCyclePhase(todayStr);
        tvCycleValue.setText(cyclePhase);

        // 3. Current Balance (Matches £ formatting from HomePage.jsx)
        double balance = dbHelper.getCurrentBalance();
        NumberFormat currencyFormat = NumberFormat.getNumberInstance(Locale.UK);
        currencyFormat.setMinimumFractionDigits(2);
        currencyFormat.setMaximumFractionDigits(2);
        tvBalanceValue.setText("£" + currencyFormat.format(balance));
    }

    @Override
    protected void onDestroy() {
        if (dbHelper != null) {
            dbHelper.close();
        }
        super.onDestroy();
    }
}