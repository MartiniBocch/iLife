package com.example.ilife;

import android.graphics.Paint;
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
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.card.MaterialCardView;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class CalendarActivity extends BaseDrawerActivity {

    public static class CalendarTaskItem {
        public final long id;
        public final String title;
        public final String dueDate; // yyyy-MM-dd
        public final String category; // personal, work, education, etc.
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

    private static class ScheduleEntry {
        final boolean isTask;
        final CalendarTaskItem task;
        final CalendarProjectItem project;

        ScheduleEntry(CalendarTaskItem task) {
            this.isTask = true;
            this.task = task;
            this.project = null;
        }

        ScheduleEntry(CalendarProjectItem project) {
            this.isTask = false;
            this.task = null;
            this.project = project;
        }
    }

    private DatabaseHelper dbHelper;
    private final List<CalendarTaskItem> tasks = new ArrayList<>();
    private final List<CalendarProjectItem> projects = new ArrayList<>();

    private String viewMode = "week";
    private Calendar currentWeekStart;

    private LinearLayout layoutWeekSection;
    private LinearLayout llWeekGrid;
    private LinearLayout llTimelineContainer;
    private MaterialCardView cardCalendarEmpty;
    private TextView tvWeekRange;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_calendar);

        View rootView = findViewById(R.id.drawer_layout);
        Toolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle("Calendar");
        setupDrawer(toolbar, R.id.nav_calendar);

        ViewCompat.setOnApplyWindowInsetsListener(rootView, (v, windowInsets) -> {
            Insets systemBars = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            toolbar.setPadding(
                    toolbar.getPaddingLeft(),
                    systemBars.top,
                    toolbar.getPaddingRight(),
                    toolbar.getPaddingBottom()
            );
            return windowInsets;
        });

        dbHelper = new DatabaseHelper(this);
        currentWeekStart = getStartOfWeekMonday(new Date());

        layoutWeekSection = findViewById(R.id.layout_week_section);
        llWeekGrid = findViewById(R.id.ll_week_grid);
        llTimelineContainer = findViewById(R.id.ll_timeline_container);
        cardCalendarEmpty = findViewById(R.id.card_calendar_empty);
        tvWeekRange = findViewById(R.id.tv_week_range);

        MaterialButtonToggleGroup modeGroup = findViewById(R.id.toggle_calendar_mode);
        modeGroup.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            viewMode = (checkedId == R.id.btn_mode_timeline) ? "timeline" : "week";
            renderCurrentView();
        });

        findViewById(R.id.btn_prev_week).setOnClickListener(v -> {
            currentWeekStart.add(Calendar.DAY_OF_MONTH, -7);
            renderCurrentView();
        });

        findViewById(R.id.btn_next_week).setOnClickListener(v -> {
            currentWeekStart.add(Calendar.DAY_OF_MONTH, 7);
            renderCurrentView();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadCalendarData();
    }

    private void loadCalendarData() {
        tasks.clear();
        projects.clear();

        // Replace these helper calls with your actual DatabaseHelper cursor methods
        // e.g., dbHelper.getAllCalendarTasks() and dbHelper.getAllCalendarProjects()
        renderCurrentView();
    }

    private void handleToggleTask(CalendarTaskItem target) {
        boolean nextCompleted = !target.completed;
        target.completed = nextCompleted; // 1. Optimistic update
        renderCurrentView();

        // 2. Persist to SQLite
        // dbHelper.updateTaskCompleted(target.id, nextCompleted);
    }

    private Map<String, List<ScheduleEntry>> buildTimelineMap() {
        List<String> keys = new ArrayList<>();
        Map<String, List<ScheduleEntry>> raw = new LinkedHashMap<>();

        for (CalendarTaskItem t : tasks) {
            if (t.dueDate != null && !t.dueDate.isEmpty()) {
                raw.computeIfAbsent(t.dueDate, k -> new ArrayList<>()).add(new ScheduleEntry(t));
                if (!keys.contains(t.dueDate)) keys.add(t.dueDate);
            }
        }
        for (CalendarProjectItem p : projects) {
            if (p.deadline != null && !p.deadline.isEmpty()) {
                raw.computeIfAbsent(p.deadline, k -> new ArrayList<>()).add(new ScheduleEntry(p));
                if (!keys.contains(p.deadline)) keys.add(p.deadline);
            }
        }
        Collections.sort(keys);

        Map<String, List<ScheduleEntry>> sorted = new LinkedHashMap<>();
        for (String k : keys) {
            sorted.put(k, raw.get(k));
        }
        return sorted;
    }

    private void renderCurrentView() {
        Map<String, List<ScheduleEntry>> timeline = buildTimelineMap();
        boolean isTimeline = "timeline".equals(viewMode);

        layoutWeekSection.setVisibility(isTimeline ? View.GONE : View.VISIBLE);
        llTimelineContainer.setVisibility(isTimeline ? View.VISIBLE : View.GONE);

        if (isTimeline) {
            renderTimeline(timeline);
        } else {
            renderWeekGrid(timeline);
        }
    }

    private void renderWeekGrid(Map<String, List<ScheduleEntry>> timeline) {
        llWeekGrid.removeAllViews();

        Calendar endCal = (Calendar) currentWeekStart.clone();
        endCal.add(Calendar.DAY_OF_MONTH, 6);

        SimpleDateFormat rangeFmt = new SimpleDateFormat("MMM d", Locale.getDefault());
        SimpleDateFormat endFmt = new SimpleDateFormat("MMM d, yyyy", Locale.getDefault());
        tvWeekRange.setText(rangeFmt.format(currentWeekStart.getTime()) + " - " + endFmt.format(endCal.getTime()));

        SimpleDateFormat keyFmt = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        SimpleDateFormat dayNameFmt = new SimpleDateFormat("EEE", Locale.getDefault());
        SimpleDateFormat dayNumFmt = new SimpleDateFormat("d", Locale.getDefault());
        String todayKey = keyFmt.format(new Date());

        Calendar cursor = (Calendar) currentWeekStart.clone();
        for (int i = 0; i < 7; i++) {
            String dateKey = keyFmt.format(cursor.getTime());
            boolean isToday = todayKey.equals(dateKey);
            List<ScheduleEntry> dayItems = timeline.get(dateKey);

            MaterialCardView dayCard = new MaterialCardView(this);
            LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            cardLp.bottomMargin = dp(10);
            dayCard.setLayoutParams(cardLp);
            dayCard.setRadius(dp(14));
            dayCard.setCardElevation(0f);
            dayCard.setStrokeWidth(dp(1));
            dayCard.setStrokeColor(ContextCompat.getColor(
                    this, isToday ? R.color.slate_900 : R.color.slate_200));
            dayCard.setCardBackgroundColor(ContextCompat.getColor(
                    this, isToday ? R.color.sky_100 : R.color.white));

            LinearLayout inner = new LinearLayout(this);
            inner.setOrientation(LinearLayout.VERTICAL);
            inner.setPadding(dp(12), dp(12), dp(12), dp(12));

            TextView headerTv = new TextView(this);
            headerTv.setText(dayNameFmt.format(cursor.getTime()).toUpperCase(Locale.getDefault())
                    + " " + dayNumFmt.format(cursor.getTime()));
            headerTv.setTextColor(ContextCompat.getColor(this, R.color.slate_900));
            headerTv.setTextSize(13f);
            headerTv.setTypeface(headerTv.getTypeface(), android.graphics.Typeface.BOLD);
            inner.addView(headerTv);

            if (dayItems != null && !dayItems.isEmpty()) {
                for (ScheduleEntry entry : dayItems) {
                    inner.addView(createItemRow(entry, true));
                }
            } else {
                TextView emptyDay = new TextView(this);
                emptyDay.setText("No scheduled items");
                emptyDay.setTextColor(ContextCompat.getColor(this, R.color.slate_500));
                emptyDay.setTextSize(12f);
                emptyDay.setPadding(0, dp(6), 0, 0);
                inner.addView(emptyDay);
            }

            dayCard.addView(inner);
            llWeekGrid.addView(dayCard);
            cursor.add(Calendar.DAY_OF_MONTH, 1);
        }

        cardCalendarEmpty.setVisibility(View.GONE);
    }

    private void renderTimeline(Map<String, List<ScheduleEntry>> timeline) {
        llTimelineContainer.removeAllViews();

        if (timeline.isEmpty()) {
            cardCalendarEmpty.setVisibility(View.VISIBLE);
            return;
        }
        cardCalendarEmpty.setVisibility(View.GONE);

        SimpleDateFormat inputFmt = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        SimpleDateFormat weekdayFmt = new SimpleDateFormat("EEEE", Locale.getDefault());
        SimpleDateFormat fullDateFmt = new SimpleDateFormat("MMM d, yyyy", Locale.getDefault());

        for (Map.Entry<String, List<ScheduleEntry>> mapEntry : timeline.entrySet()) {
            LinearLayout groupLayout = new LinearLayout(this);
            groupLayout.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams groupLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            groupLp.bottomMargin = dp(16);
            groupLayout.setLayoutParams(groupLp);

            TextView dateHeading = new TextView(this);
            try {
                Date parsed = inputFmt.parse(mapEntry.getKey());
                dateHeading.setText(weekdayFmt.format(parsed) + " • " + fullDateFmt.format(parsed));
            } catch (ParseException e) {
                dateHeading.setText(mapEntry.getKey());
            }
            dateHeading.setTextColor(ContextCompat.getColor(this, R.color.slate_900));
            dateHeading.setTextSize(15f);
            dateHeading.setTypeface(dateHeading.getTypeface(), android.graphics.Typeface.BOLD);
            dateHeading.setPadding(0, 0, 0, dp(8));
            groupLayout.addView(dateHeading);

            for (ScheduleEntry entry : mapEntry.getValue()) {
                groupLayout.addView(createItemRow(entry, false));
            }

            llTimelineContainer.addView(groupLayout);
        }
    }

    private View createItemRow(ScheduleEntry entry, boolean compact) {
        MaterialCardView itemCard = new MaterialCardView(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        lp.topMargin = dp(6);
        itemCard.setLayoutParams(lp);
        itemCard.setRadius(dp(12));
        itemCard.setCardElevation(0f);
        itemCard.setStrokeWidth(dp(1));
        itemCard.setStrokeColor(ContextCompat.getColor(this, R.color.slate_200));
        itemCard.setCardBackgroundColor(ContextCompat.getColor(this, R.color.white));

        boolean isTask = entry.isTask;
        boolean done = isTask && entry.task.completed;
        String title = isTask ? entry.task.title : entry.project.title;
        String badge = isTask ? entry.task.category : entry.project.label;

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        int pad = compact ? dp(8) : dp(12);
        row.setPadding(pad, pad, pad, pad);

        if (isTask) {
            TextView statusIcon = new TextView(this);
            statusIcon.setText(done ? "✓" : "○");
            statusIcon.setTextSize(compact ? 13f : 16f);
            statusIcon.setTextColor(ContextCompat.getColor(
                    this, done ? R.color.slate_500 : R.color.slate_900));
            statusIcon.setPadding(0, 0, dp(8), 0);
            row.addView(statusIcon);

            itemCard.setClickable(true);
            itemCard.setFocusable(true);
            itemCard.setOnClickListener(v -> handleToggleTask(entry.task));
        }

        TextView titleTv = new TextView(this);
        titleTv.setText(title);
        titleTv.setTextSize(compact ? 12f : 14f);
        titleTv.setTextColor(ContextCompat.getColor(
                this, done ? R.color.slate_500 : R.color.slate_900));
        if (done) {
            titleTv.setPaintFlags(titleTv.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
        }
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        titleTv.setLayoutParams(titleLp);
        row.addView(titleTv);

        TextView badgeTv = new TextView(this);
        badgeTv.setText(badge != null ? badge : "Item");
        badgeTv.setTextSize(10f);
        badgeTv.setTextColor(ContextCompat.getColor(this, R.color.slate_900));
        badgeTv.setBackgroundColor(ContextCompat.getColor(this, R.color.sky_100));
        badgeTv.setPadding(dp(7), dp(2), dp(7), dp(2));
        row.addView(badgeTv);

        itemCard.addView(row);
        return itemCard;
    }

    private Calendar getStartOfWeekMonday(Date date) {
        Calendar cal = Calendar.getInstance();
        cal.setTime(date);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        int dayOfWeek = cal.get(Calendar.DAY_OF_WEEK);
        int offset = (dayOfWeek == Calendar.SUNDAY) ? -6 : (Calendar.MONDAY - dayOfWeek);
        cal.add(Calendar.DAY_OF_MONTH, offset);
        return cal;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onDestroy() {
        if (dbHelper != null) {
            dbHelper.close();
        }
        super.onDestroy();
    }
}