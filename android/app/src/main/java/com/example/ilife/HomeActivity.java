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
        //tvTasksValue = findViewById(R.id.tv_tasks_value);
        //tvCycleValue = findViewById(R.id.tv_cycle_value);
        //tvBalanceValue = findViewById(R.id.tv_balance_value);

        //MaterialCardView cardFinances = findViewById(R.id.card_finances);
        //if (cardFinances != null) {
          //  cardFinances.setOnClickListener(v ->
            //        startActivity(new Intent(this, FinancesActivity.class)));
        //}

        MaterialCardView cardWellness = findViewById(R.id.card_wellness);
        if (cardWellness != null) {
            cardWellness.setOnClickListener(v ->
                    startActivity(new Intent(HomeActivity.this, WellnessActivity.class)));
        }

        TextView tvWellnessSummary = findViewById(R.id.tv_home_wellness_summary);
        TextView tvOverloadBadge = findViewById(R.id.tv_home_overload_badge);
        if (tvWellnessSummary != null && tvOverloadBadge != null) {
            DatabaseHelper.WellnessLog today = dbHelper.getTodayWellnessLog();
            if (today != null) {
                tvWellnessSummary.setText(String.format(java.util.Locale.getDefault(),
                        "Mood: %s  •  Sleep: %.1fh  •  Water: %d glasses",
                        today.mood, today.sleepHours, today.waterGlasses));
            } else {
                tvWellnessSummary.setText("No check-in logged today — tap to check in");
            }

            OverloadDetector.OverloadStatus status = OverloadDetector.evaluate(dbHelper);
            if (status.isOverloaded) {
                tvOverloadBadge.setText("Overload Alert");
                tvOverloadBadge.setTextColor(getColor(R.color.red_600));
            } else {
                tvOverloadBadge.setText("Balanced");
                tvOverloadBadge.setTextColor(getColor(R.color.green_700));
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadDashboardData();
    }

    private void loadDashboardData() {
        Date now = new Date();

        SimpleDateFormat displayFormat = new SimpleDateFormat("EEEE, MMMM d", Locale.getDefault());
        if (tvDateLabel != null) {
            tvDateLabel.setText(displayFormat.format(now).toUpperCase(Locale.getDefault()));
        }

        String todayStr = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(now);

        if (tvTasksValue != null) {
            int[] taskStats = dbHelper.getTodayTaskStats(todayStr);
            tvTasksValue.setText(taskStats[0] + "/" + taskStats[1]);
        }

        if (tvCycleValue != null) {
            String cyclePhase = dbHelper.getTodayCyclePhase(todayStr);
            tvCycleValue.setText(cyclePhase);
        }

        if (tvBalanceValue != null) {
            double balance = dbHelper.getCurrentBalance();
            NumberFormat currencyFormat = NumberFormat.getNumberInstance(Locale.UK);
            currencyFormat.setMinimumFractionDigits(2);
            currencyFormat.setMaximumFractionDigits(2);
            tvBalanceValue.setText("£" + currencyFormat.format(balance));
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