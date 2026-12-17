package com.example.ilife;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class WellnessActivity extends BaseDrawerActivity {

    private DatabaseHelper dbHelper;
    private AmbientSoundManager soundManager;

    private TextView tvOverloadStatusBadge;
    private TextView tvOverloadMessage;
    private MaterialCardView cardOverloadBanner;

    private TextView tvTodayMood;
    private TextView tvTodaySleep;
    private TextView tvTodayWater;
    private TextView tvAudioStatus;
    private LinearLayout layoutDiaryEntries;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_wellness);

        setupDrawer(R.id.nav_wellness, "Personal Wellness");

        dbHelper = new DatabaseHelper(this);
        soundManager = new AmbientSoundManager();

        bindViews();
        setupListeners();
        refreshDashboard();
    }

    private void bindViews() {
        TextView tvDate = findViewById(R.id.tv_wellness_date);
        String todayHeader = new SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(new Date());
        tvDate.setText(todayHeader.toUpperCase(Locale.getDefault()));

        cardOverloadBanner = findViewById(R.id.card_overload_banner);
        tvOverloadStatusBadge = findViewById(R.id.tv_overload_status_badge);
        tvOverloadMessage = findViewById(R.id.tv_overload_message);

        tvTodayMood = findViewById(R.id.tv_today_mood);
        tvTodaySleep = findViewById(R.id.tv_today_sleep);
        tvTodayWater = findViewById(R.id.tv_today_water);
        tvAudioStatus = findViewById(R.id.tv_audio_status);
        layoutDiaryEntries = findViewById(R.id.layout_diary_entries);
    }

    private void setupListeners() {
        MaterialButton btnCheckIn = findViewById(R.id.btn_open_checkin);
        btnCheckIn.setOnClickListener(v -> showCheckInDialog());

        MaterialButton btnAddDiary = findViewById(R.id.btn_add_diary);
        btnAddDiary.setOnClickListener(v -> showDiaryDialog());

        MaterialButton btnRain = findViewById(R.id.btn_sound_rain);
        MaterialButton btnForest = findViewById(R.id.btn_sound_forest);
        MaterialButton btnWaves = findViewById(R.id.btn_sound_waves);
        MaterialButton btnStop = findViewById(R.id.btn_sound_stop);

        btnRain.setOnClickListener(v -> playAmbientTrack(R.raw.rain_ambient, "Rain"));
        btnForest.setOnClickListener(v -> playAmbientTrack(R.raw.forest_ambient, "Forest"));
        btnWaves.setOnClickListener(v -> playAmbientTrack(R.raw.waves_ambient, "Waves"));
        btnStop.setOnClickListener(v -> {
            soundManager.stop();
            tvAudioStatus.setText("Stopped");
        });
    }

    private void playAmbientTrack(int rawResId, String label) {
        soundManager.playSound(this, rawResId, label);
        if (soundManager.isPlaying()) {
            tvAudioStatus.setText("Playing: " + label);
        } else {
            tvAudioStatus.setText("Audio unavailable");
            Toast.makeText(this, "Add " + label.toLowerCase(Locale.getDefault()) + "_ambient.mp3 to res/raw/", Toast.LENGTH_SHORT).show();
        }
    }

    private void refreshDashboard() {
        // 1. Update Overload Banner
        OverloadDetector.OverloadStatus status = OverloadDetector.evaluate(dbHelper);
        tvOverloadMessage.setText(status.message);
        if (status.isOverloaded) {
            tvOverloadStatusBadge.setText("Overload Alert");
            tvOverloadStatusBadge.setTextColor(getColor(R.color.red_600));
            cardOverloadBanner.setStrokeColor(getColor(R.color.red_600));
        } else {
            tvOverloadStatusBadge.setText("Balanced");
            tvOverloadStatusBadge.setTextColor(getColor(R.color.green_700));
            cardOverloadBanner.setStrokeColor(getColor(R.color.slate_200));
        }

        // 2. Update Today's Metrics
        DatabaseHelper.WellnessLog todayLog = dbHelper.getTodayWellnessLog();
        if (todayLog != null) {
            tvTodayMood.setText(todayLog.mood);
            tvTodaySleep.setText(String.format(Locale.getDefault(), "%.1f hrs", todayLog.sleepHours));
            tvTodayWater.setText(todayLog.waterGlasses + " / 8");
        } else {
            tvTodayMood.setText("Not set");
            tvTodaySleep.setText("0.0 hrs");
            tvTodayWater.setText("0 / 8");
        }

        // 3. Render Diary Entries
        renderDiaryEntries();
    }

    private void renderDiaryEntries() {
        layoutDiaryEntries.removeAllViews();
        List<DatabaseHelper.WellnessLog> logs = dbHelper.getRecentWellnessLogs(10);
        boolean hasNotes = false;

        for (DatabaseHelper.WellnessLog log : logs) {
            if (log.diaryNote != null && !log.diaryNote.trim().isEmpty()) {
                hasNotes = true;
                LinearLayout entryCard = new LinearLayout(this);
                entryCard.setOrientation(LinearLayout.VERTICAL);
                entryCard.setBackgroundColor(getColor(R.color.slate_50));
                entryCard.setPadding(32, 24, 32, 24);

                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
                params.setMargins(0, 0, 0, 20);
                entryCard.setLayoutParams(params);

                TextView tvMeta = new TextView(this);
                tvMeta.setText(log.date + "  •  Mood: " + log.mood);
                tvMeta.setTextColor(getColor(R.color.slate_500));
                tvMeta.setTextSize(11f);

                TextView tvBody = new TextView(this);
                tvBody.setText(log.diaryNote);
                tvBody.setTextColor(getColor(R.color.slate_900));
                tvBody.setTextSize(14f);
                tvBody.setPadding(0, 8, 0, 0);

                entryCard.addView(tvMeta);
                entryCard.addView(tvBody);
                layoutDiaryEntries.addView(entryCard);
            }
        }

        if (!hasNotes) {
            TextView tvEmpty = new TextView(this);
            tvEmpty.setText("No reflection notes yet. Tap '+ New Note' to write your first entry.");
            tvEmpty.setTextColor(getColor(R.color.slate_500));
            tvEmpty.setTextSize(13f);
            layoutDiaryEntries.addView(tvEmpty);
        }
    }

    private void showCheckInDialog() {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_wellness_checkin, null);

        Spinner spinnerMood = dialogView.findViewById(R.id.spinner_mood);
        String[] moods = {"Energized", "Calm", "Neutral", "Tired", "Stressed"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, moods);
        spinnerMood.setAdapter(adapter);

        SeekBar seekSleep = dialogView.findViewById(R.id.seekbar_sleep);
        TextView tvSleepLabel = dialogView.findViewById(R.id.tv_sleep_slider_label);
        seekSleep.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                float hours = progress * 0.5f;
                tvSleepLabel.setText(String.format(Locale.getDefault(), "Sleep Duration: %.1f hours", hours));
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        SeekBar seekWater = dialogView.findViewById(R.id.seekbar_water);
        TextView tvWaterLabel = dialogView.findViewById(R.id.tv_water_slider_label);
        seekWater.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                tvWaterLabel.setText("Water Intake: " + progress + " glasses");
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        EditText etNote = dialogView.findViewById(R.id.et_checkin_note);

        new AlertDialog.Builder(this)
                .setTitle("Daily Wellness Check-In")
                .setView(dialogView)
                .setPositiveButton("Save", (dialog, which) -> {
                    String mood = spinnerMood.getSelectedItem().toString();
                    float sleepHours = seekSleep.getProgress() * 0.5f;
                    int waterGlasses = seekWater.getProgress();
                    String note = etNote.getText().toString().trim();

                    String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
                    dbHelper.saveOrUpdateWellnessLog(today, mood, sleepHours, waterGlasses, note);
                    refreshDashboard();
                    Toast.makeText(this, "Wellness check-in saved!", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showDiaryDialog() {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_diary_entry, null);
        EditText etDiary = dialogView.findViewById(R.id.et_diary_content);

        new AlertDialog.Builder(this)
                .setTitle("New Reflection Entry")
                .setView(dialogView)
                .setPositiveButton("Save Note", (dialog, which) -> {
                    String note = etDiary.getText().toString().trim();
                    if (!note.isEmpty()) {
                        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
                        DatabaseHelper.WellnessLog existing = dbHelper.getTodayWellnessLog();
                        String mood = existing != null ? existing.mood : "Neutral";
                        float sleep = existing != null ? existing.sleepHours : 7.0f;
                        int water = existing != null ? existing.waterGlasses : 4;

                        dbHelper.saveOrUpdateWellnessLog(today, mood, sleep, water, note);
                        refreshDashboard();
                        Toast.makeText(this, "Reflection saved!", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (soundManager != null) {
            soundManager.stop();
        }
        if (dbHelper != null) dbHelper.close();
    }
}