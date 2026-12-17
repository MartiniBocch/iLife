package com.example.ilife;

import android.content.Context;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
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

public class CalendarWidgetHelper {

    private final Context context;
    private final DatabaseHelper dbHelper;
    private final List<CalendarActivity.CalendarTaskItem> tasks = new ArrayList<>();
    private final List<CalendarActivity.CalendarProjectItem> projects = new ArrayList<>();

    private String viewMode = "week";
    private final Calendar currentWeekStart;

    private final LinearLayout layoutWeekSection;
    private final LinearLayout llWeekGrid;
    private final LinearLayout llTimelineContainer;
    private final MaterialCardView cardCalendarEmpty;
    private final TextView tvWeekRange;

    public CalendarWidgetHelper(Context context, View rootView, DatabaseHelper dbHelper) {
        this.context = context;
        this.dbHelper = dbHelper;
        this.currentWeekStart = getStartOfWeekMonday(new Date());

        layoutWeekSection = rootView.findViewById(R.id.layout_week_section);
        llWeekGrid = rootView.findViewById(R.id.ll_week_grid);
        llTimelineContainer = rootView.findViewById(R.id.ll_timeline_container);
        cardCalendarEmpty = rootView.findViewById(R.id.card_calendar_empty);
        tvWeekRange = rootView.findViewById(R.id.tv_week_range);

        MaterialButtonToggleGroup modeGroup = rootView.findViewById(R.id.toggle_calendar_mode);
        modeGroup.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            viewMode = (checkedId == R.id.btn_mode_timeline) ? "timeline" : "week";
            renderCurrentView();
        });

        rootView.findViewById(R.id.btn_prev_week).setOnClickListener(v -> {
            currentWeekStart.add(Calendar.DAY_OF_MONTH, -7);
            renderCurrentView();
        });

        rootView.findViewById(R.id.btn_next_week).setOnClickListener(v -> {
            currentWeekStart.add(Calendar.DAY_OF_MONTH, 7);
            renderCurrentView();
        });
    }

    public void refreshData() {
        tasks.clear();
        projects.clear();
        tasks.addAll(dbHelper.getAllCalendarTasks());
        projects.addAll(dbHelper.getAllCalendarProjects());
        renderCurrentView();
    }

    private void handleToggleTask(CalendarActivity.CalendarTaskItem target) {
        boolean nextCompleted = !target.completed;
        target.completed = nextCompleted;
        renderCurrentView();
        dbHelper.updateTaskCompleted(target.id, nextCompleted);
    }

    private void renderCurrentView() {
        Map<String, List<Object>> timeline = new LinkedHashMap<>();
        List<String> keys = new ArrayList<>();

        for (CalendarActivity.CalendarTaskItem t : tasks) {
            if (t.dueDate != null && !t.dueDate.isEmpty()) {
                timeline.computeIfAbsent(t.dueDate, k -> new ArrayList<>()).add(t);
                if (!keys.contains(t.dueDate)) keys.add(t.dueDate);
            }
        }
        for (CalendarActivity.CalendarProjectItem p : projects) {
            if (p.deadline != null && !p.deadline.isEmpty()) {
                timeline.computeIfAbsent(p.deadline, k -> new ArrayList<>()).add(p);
                if (!keys.contains(p.deadline)) keys.add(p.deadline);
            }
        }
        Collections.sort(keys);

        boolean isTimeline = "timeline".equals(viewMode);
        layoutWeekSection.setVisibility(isTimeline ? View.GONE : View.VISIBLE);
        llTimelineContainer.setVisibility(isTimeline ? View.VISIBLE : View.GONE);

        if (isTimeline) {
            renderTimeline(timeline, keys);
        } else {
            renderWeekGrid(timeline);
        }
    }

    private void renderWeekGrid(Map<String, List<Object>> timeline) {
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
            List<Object> dayItems = timeline.get(dateKey);

            MaterialCardView dayCard = new MaterialCardView(context);
            LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            cardLp.bottomMargin = dp(10);
            dayCard.setLayoutParams(cardLp);
            dayCard.setRadius(dp(14));
            dayCard.setCardElevation(0f);
            dayCard.setStrokeWidth(dp(1));
            dayCard.setStrokeColor(ContextCompat.getColor(context, isToday ? R.color.slate_900 : R.color.slate_200));
            dayCard.setCardBackgroundColor(ContextCompat.getColor(context, isToday ? R.color.sky_100 : R.color.white));

            LinearLayout inner = new LinearLayout(context);
            inner.setOrientation(LinearLayout.VERTICAL);
            inner.setPadding(dp(12), dp(12), dp(12), dp(12));

            TextView headerTv = new TextView(context);
            headerTv.setText(dayNameFmt.format(cursor.getTime()).toUpperCase(Locale.getDefault())
                    + " " + dayNumFmt.format(cursor.getTime()));
            headerTv.setTextColor(ContextCompat.getColor(context, R.color.slate_900));
            headerTv.setTextSize(13f);
            headerTv.setTypeface(null, Typeface.BOLD);
            inner.addView(headerTv);

            if (dayItems != null && !dayItems.isEmpty()) {
                for (Object item : dayItems) {
                    inner.addView(createItemRow(item, true));
                }
            } else {
                TextView emptyDay = new TextView(context);
                emptyDay.setText("No scheduled items");
                emptyDay.setTextColor(ContextCompat.getColor(context, R.color.slate_500));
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

    private void renderTimeline(Map<String, List<Object>> timeline, List<String> sortedKeys) {
        llTimelineContainer.removeAllViews();

        if (sortedKeys.isEmpty()) {
            cardCalendarEmpty.setVisibility(View.VISIBLE);
            return;
        }
        cardCalendarEmpty.setVisibility(View.GONE);

        SimpleDateFormat inputFmt = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        SimpleDateFormat weekdayFmt = new SimpleDateFormat("EEEE", Locale.getDefault());
        SimpleDateFormat fullDateFmt = new SimpleDateFormat("MMM d, yyyy", Locale.getDefault());

        for (String dateKey : sortedKeys) {
            LinearLayout groupLayout = new LinearLayout(context);
            groupLayout.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams groupLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            groupLp.bottomMargin = dp(16);
            groupLayout.setLayoutParams(groupLp);

            TextView dateHeading = new TextView(context);
            try {
                Date parsed = inputFmt.parse(dateKey);
                dateHeading.setText(weekdayFmt.format(parsed) + " • " + fullDateFmt.format(parsed));
            } catch (ParseException e) {
                dateHeading.setText(dateKey);
            }
            dateHeading.setTextColor(ContextCompat.getColor(context, R.color.slate_900));
            dateHeading.setTextSize(15f);
            dateHeading.setTypeface(null, Typeface.BOLD);
            dateHeading.setPadding(0, 0, 0, dp(8));
            groupLayout.addView(dateHeading);

            for (Object item : timeline.get(dateKey)) {
                groupLayout.addView(createItemRow(item, false));
            }
            llTimelineContainer.addView(groupLayout);
        }
    }

    private View createItemRow(Object item, boolean compact) {
        MaterialCardView itemCard = new MaterialCardView(context);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(6);
        itemCard.setLayoutParams(lp);
        itemCard.setRadius(dp(12));
        itemCard.setCardElevation(0f);
        itemCard.setStrokeWidth(dp(1));
        itemCard.setStrokeColor(ContextCompat.getColor(context, R.color.slate_200));
        itemCard.setCardBackgroundColor(ContextCompat.getColor(context, R.color.white));

        boolean isTask = item instanceof CalendarActivity.CalendarTaskItem;
        CalendarActivity.CalendarTaskItem task = isTask ? (CalendarActivity.CalendarTaskItem) item : null;
        CalendarActivity.CalendarProjectItem proj = !isTask ? (CalendarActivity.CalendarProjectItem) item : null;

        boolean done = isTask && task.completed;
        String title = isTask ? task.title : proj.title;
        String badge = isTask ? task.category : proj.label;

        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        int pad = compact ? dp(8) : dp(12);
        row.setPadding(pad, pad, pad, pad);

        if (isTask) {
            TextView statusIcon = new TextView(context);
            statusIcon.setText(done ? "✓" : "○");
            statusIcon.setTextSize(compact ? 13f : 16f);
            statusIcon.setTextColor(ContextCompat.getColor(context, done ? R.color.slate_500 : R.color.slate_900));
            statusIcon.setPadding(0, 0, dp(8), 0);
            row.addView(statusIcon);

            itemCard.setClickable(true);
            itemCard.setFocusable(true);
            //itemCard.setOnClickListener(v -> handleToggleTask(task));
        }

        TextView titleTv = new TextView(context);
        titleTv.setText(title);
        titleTv.setTextSize(compact ? 12f : 14f);
        titleTv.setTextColor(ContextCompat.getColor(context, done ? R.color.slate_500 : R.color.slate_900));
        if (done) {
            titleTv.setPaintFlags(titleTv.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
        }
        titleTv.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(titleTv);

        TextView badgeTv = new TextView(context);
        badgeTv.setText(badge != null ? badge : "Item");
        badgeTv.setTextSize(10f);
        badgeTv.setTextColor(ContextCompat.getColor(context, R.color.slate_900));
        badgeTv.setBackgroundColor(ContextCompat.getColor(context, R.color.sky_100));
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
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
}