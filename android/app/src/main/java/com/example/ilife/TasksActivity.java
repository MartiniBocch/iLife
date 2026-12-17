package com.example.ilife;

import android.app.DatePickerDialog;
import android.database.Cursor;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Space;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.Toolbar;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public class TasksActivity extends BaseDrawerActivity {

    private DatabaseHelper dbHelper;

    private EditText editSearch;
    private TextView txtSummary;
    private TextView txtEmpty;
    private ProgressBar progressBar;

    private LinearLayout taskGrid;
    private LinearLayout filterContainer;
    private ImageButton btnPriorityFilter;

    private int selectedFilter = 0;
    private int selectedPriority = -1;

    private final ArrayList<Task> allTasks = new ArrayList<>();
    private final ArrayList<Task> visibleTasks = new ArrayList<>();

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.getDefault());

    // Task model
    private static class Task {

        long id = -1;
        String title = "";
        String category = "Personal";
        String notes = "";
        LocalDate date = LocalDate.now();
        int priority = 1;
        boolean completed;
        boolean started;
        boolean project;

        String getStatus() {
            if (completed) return "Completed";
            if (started) return "In Progress";
            return "To Do";
        }

        String getSection() {
            LocalDate today = LocalDate.now();
            if (date.isBefore(today)) {
                return completed ? "Earlier" : "Overdue";
            }
            if (date.equals(today)) {
                return "Today";
            }
            return "Upcoming";
        }
    }

    // Initialise Task Manager
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tasks);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setupDrawer(toolbar, R.id.nav_tasks);

        // Use the centred title from XML
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }

        dbHelper = new DatabaseHelper(this);

        // Connect XML components
        editSearch = findViewById(R.id.editTaskSearch);
        txtSummary = findViewById(R.id.txtTaskSummary);
        txtEmpty = findViewById(R.id.txtEmptyTasks);
        progressBar = findViewById(R.id.taskProgress);

        taskGrid = findViewById(R.id.taskGrid);
        filterContainer = findViewById(R.id.filterContainer);
        btnPriorityFilter = findViewById(R.id.btnPriorityFilter);

        Button btnAdd = findViewById(R.id.btnAddTask);

        // Restore selected filters
        if (savedInstanceState != null) {
            selectedFilter = savedInstanceState.getInt("selectedFilter", 0);
            selectedPriority = savedInstanceState.getInt("selectedPriority", -1);
        }

        // Open Add Task popup
        btnAdd.setOnClickListener(v -> showTaskDialog(new Task()));

        // Open priority filter
        btnPriorityFilter.setOnClickListener(v -> showPriorityFilter());

        setupSearch();
        setupFilter();
        updatePriorityIcon();

        // Adjust grid when screen width changes
        taskGrid.addOnLayoutChangeListener((v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            if (right - left != oldRight - oldLeft) {
                taskGrid.post(this::renderTasks);
            }
        });
    }

    // Refresh tasks when returning to the screen
    @Override
    protected void onResume() {
        super.onResume();
        loadTasks();
    }

    // Retrieve all tasks from SQLite
    private void loadTasks() {
        executor.execute(() -> {
            ArrayList<Task> results = new ArrayList<>();

            try (Cursor cursor = dbHelper.getAllTasks()) {
                while (cursor.moveToNext()) {
                    Task task = new Task();
                    task.id = cursor.getLong(cursor.getColumnIndexOrThrow("id"));
                    task.title = cursor.getString(cursor.getColumnIndexOrThrow("title"));
                    task.category = cursor.getString(cursor.getColumnIndexOrThrow("category"));
                    task.notes = cursor.getString(cursor.getColumnIndexOrThrow("notes"));
                    task.priority = cursor.getInt(cursor.getColumnIndexOrThrow("priority"));
                    task.completed = cursor.getInt(cursor.getColumnIndexOrThrow("completed")) == 1;
                    task.started = cursor.getInt(cursor.getColumnIndexOrThrow("started")) == 1;
                    task.project = cursor.getInt(cursor.getColumnIndexOrThrow("is_project")) == 1;

                    String date = cursor.getString(cursor.getColumnIndexOrThrow("due_date"));
                    try {
                        if (date != null) {
                            task.date = LocalDate.parse(date);
                        }
                    } catch (DateTimeParseException e) {
                        task.date = LocalDate.now();
                    }

                    // Handle incomplete older records
                    if (task.title == null) {
                        task.title = "";
                    }
                    if (task.notes == null) {
                        task.notes = "";
                    }
                    if (task.category == null) {
                        task.category = "Personal";
                    }
                    if (task.priority < 0 || task.priority > 2) {
                        task.priority = 1;
                    }

                    results.add(task);
                }

                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    allTasks.clear();
                    allTasks.addAll(results);

                    updateSummary();
                    applyFilters();
                });

            } catch (RuntimeException e) {
                android.util.Log.e("Tasks", "Unable to load tasks", e);
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        showMessage("Unable to load tasks");
                    }
                });
            }
        });
    }

    // Calculate overall completion progress
    private void updateSummary() {
        int completed = 0;
        for (Task task : allTasks) {
            if (task.completed) {
                completed++;
            }
        }

        int total = allTasks.size();
        txtSummary.setText(getString(R.string.task_summary, completed, total));

        int percentage = total == 0 ? 0 : completed * 100 / total;
        progressBar.setProgress(percentage);
    }

    // Live search
    private void setupSearch() {
        editSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                applyFilters();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    // Generate horizontal filter tabs
    private void setupFilter() {
        filterContainer.removeAllViews();
        String[] filters = getResources().getStringArray(R.array.task_filters);

        for (int i = 0; i < filters.length; i++) {
            final int index = i;
            TextView tab = new TextView(this);

            tab.setText(filters[i]);
            tab.setTextSize(13);
            tab.setGravity(Gravity.CENTER);
            tab.setMinHeight(dp(48));
            tab.setPadding(dp(14), dp(8), dp(14), dp(8));

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            params.setMarginEnd(dp(6));
            tab.setLayoutParams(params);

            tab.setClickable(true);
            tab.setFocusable(true);
            tab.setOnClickListener(v -> {
                selectedFilter = index;
                updateFilterTabs();
                applyFilters();
            });

            filterContainer.addView(tab);
        }

        updateFilterTabs();
    }

    // Highlight selected filter tab
    private void updateFilterTabs() {
        for (int i = 0; i < filterContainer.getChildCount(); i++) {
            TextView tab = (TextView) filterContainer.getChildAt(i);
            boolean selected = i == selectedFilter;

            GradientDrawable background = new GradientDrawable();
            background.setCornerRadius(dp(12));
            background.setColor(getColor(selected ? R.color.slate_900 : R.color.slate_50));

            tab.setBackground(background);
            tab.setTextColor(getColor(selected ? R.color.white : R.color.slate_500));
            tab.setTypeface(Typeface.DEFAULT, selected ? Typeface.BOLD : Typeface.NORMAL);
            tab.setSelected(selected);
        }
    }

    // Priority filter popup
    private void showPriorityFilter() {
        String[] priorities = getResources().getStringArray(R.array.task_priorities);
        String[] options = {
                getString(R.string.task_priority_all),
                priorities[0],
                priorities[1],
                priorities[2]
        };

        new AlertDialog.Builder(this)
                .setTitle(R.string.task_filter_priority)
                .setSingleChoiceItems(options, selectedPriority + 1, (dialog, which) -> {
                    selectedPriority = which - 1;
                    updatePriorityIcon();
                    applyFilters();
                    dialog.dismiss();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // Highlight priority filter icon when active
    private void updatePriorityIcon() {
        boolean active = selectedPriority != -1;
        btnPriorityFilter.setColorFilter(getColor(active ? R.color.slate_900 : R.color.slate_500));

        GradientDrawable background = new GradientDrawable();
        background.setCornerRadius(dp(12));
        background.setColor(getColor(active ? R.color.sky_100 : R.color.white));
        btnPriorityFilter.setBackground(background);

        String description = getString(R.string.task_filter_priority);
        if (active) {
            String[] priorities = getResources().getStringArray(R.array.task_priorities);
            description += ": " + priorities[selectedPriority];
        }
        btnPriorityFilter.setContentDescription(description);
    }

    // Apply search, status and priority filters
    private void applyFilters() {
        String query = editSearch.getText().toString().trim().toLowerCase(Locale.ROOT);
        visibleTasks.clear();

        for (Task task : allTasks) {
            boolean matchesSearch = task.title.toLowerCase(Locale.ROOT).contains(query)
                    || task.notes.toLowerCase(Locale.ROOT).contains(query)
                    || task.category.toLowerCase(Locale.ROOT).contains(query);

            boolean matchesPriority = selectedPriority == -1 || task.priority == selectedPriority;
            boolean matchesFilter;

            switch (selectedFilter) {
                case 1:
                    matchesFilter = task.project;
                    break;
                case 2:
                    matchesFilter = !task.started && !task.completed;
                    break;
                case 3:
                    matchesFilter = task.started && !task.completed;
                    break;
                case 4:
                    matchesFilter = task.completed;
                    break;
                default:
                    matchesFilter = true;
            }

            if (matchesSearch && matchesPriority && matchesFilter) {
                visibleTasks.add(task);
            }
        }

        renderTasks();
    }

    // Generate grouped task cards
    private void renderTasks() {
        if (isFinishing() || isDestroyed()) {
            return;
        }

        taskGrid.removeAllViews();

        if (visibleTasks.isEmpty()) {
            txtEmpty.setVisibility(View.VISIBLE);
            if (allTasks.isEmpty()) {
                txtEmpty.setText("No tasks yet. Add your first task!");
            } else {
                txtEmpty.setText("No matching tasks found.");
            }
            return;
        }

        txtEmpty.setVisibility(View.GONE);

        // Responsive layout
        int availableWidth = taskGrid.getWidth();
        float fontScale = getResources().getConfiguration().fontScale;
        int columns = availableWidth >= dp(320) && fontScale <= 1.2f ? 2 : 1;

        String[] sections = {"Overdue", "Today", "Upcoming", "Earlier"};

        for (String section : sections) {
            ArrayList<Task> group = new ArrayList<>();
            for (Task task : visibleTasks) {
                if (task.getSection().equals(section)) {
                    group.add(task);
                }
            }

            if (group.isEmpty()) {
                continue;
            }

            addSectionHeading(section, group.size());

            for (int i = 0; i < group.size(); i += columns) {
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setBaselineAligned(false);

                LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                rowParams.bottomMargin = dp(12);
                row.setLayoutParams(rowParams);

                // First task card
                row.addView(createTaskCard(group.get(i), row));

                if (columns == 2) {
                    // Space between cards
                    Space gap = new Space(this);
                    row.addView(gap, new LinearLayout.LayoutParams(dp(12), 1));

                    // Second task card
                    if (i + 1 < group.size()) {
                        row.addView(createTaskCard(group.get(i + 1), row));
                    } else {
                        // Keep an odd final card at half width
                        Space emptySpace = new Space(this);
                        row.addView(emptySpace, new LinearLayout.LayoutParams(0, 1, 1f));
                    }
                }

                taskGrid.addView(row);
            }
        }
    }

    // Create section headings
    private void addSectionHeading(String section, int count) {
        TextView heading = new TextView(this);
        heading.setText(section + " (" + count + ")");
        heading.setTextSize(16);
        heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        heading.setTextColor(getColor(section.equals("Overdue") ? R.color.red_600 : R.color.slate_900));
        heading.setPadding(0, dp(16), 0, dp(12));
        taskGrid.addView(heading);
    }

    // Populate an individual task card
    private View createTaskCard(Task task, LinearLayout row) {
        View card = getLayoutInflater().inflate(R.layout.item_task, row, false);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        card.setLayoutParams(params);

        TextView title = card.findViewById(R.id.txtTaskTitle);
        TextView category = card.findViewById(R.id.txtTaskCategory);
        TextView date = card.findViewById(R.id.txtTaskDate);
        TextView priority = card.findViewById(R.id.txtTaskPriority);
        TextView status = card.findViewById(R.id.txtTaskStatus);
        CheckBox checkbox = card.findViewById(R.id.checkTask);

        // Task title
        title.setText(task.title);

        // Category badge
        category.setText(task.project ? "Project • " + task.category : task.category);
        GradientDrawable badge = new GradientDrawable();
        badge.setCornerRadius(dp(8));
        badge.setColor(getColor(R.color.sky_100));
        category.setBackground(badge);

        // Deadline
        date.setText(task.date.format(dateFormat));
        if (task.getSection().equals("Overdue")) {
            date.setTextColor(getColor(R.color.red_600));
        } else {
            date.setTextColor(getColor(R.color.slate_900));
        }

        // Priority
        String[] priorities = getResources().getStringArray(R.array.task_priorities);
        priority.setText(priorities[task.priority]);
        switch (task.priority) {
            case 0:
                priority.setTextColor(getColor(R.color.green_700));
                break;
            case 2:
                priority.setTextColor(getColor(R.color.red_600));
                break;
            default:
                priority.setTextColor(getColor(R.color.slate_800));
        }

        // Task status
        status.setText(task.getStatus());
        status.setTextColor(getColor(task.completed ? R.color.green_700 : R.color.slate_500));

        // Completion checkbox
        checkbox.setChecked(task.completed);
        checkbox.setText(task.completed ? R.string.task_done : R.string.task_mark_done);
        checkbox.setContentDescription(checkbox.getText() + ": " + task.title);

        // Completed task appearance
        if (task.completed) {
            title.setPaintFlags(title.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            title.setTextColor(getColor(R.color.slate_500));
        }

        // Tap card to edit
        card.setOnClickListener(v -> showTaskDialog(task));

        // Update task completion
        checkbox.setOnCheckedChangeListener((button, checked) -> {
            checkbox.setEnabled(false);
            runDatabaseAction(() -> dbHelper.updateTaskCompleted(task.id, checked), success -> loadTasks());
        });

        return card;
    }

    // Add and edit task popup
    private void showTaskDialog(Task task) {
        boolean editing = task.id != -1;
        View form = getLayoutInflater().inflate(R.layout.dialog_task, null);

        EditText title = form.findViewById(R.id.editTaskTitle);
        EditText notes = form.findViewById(R.id.editTaskNotes);
        Spinner category = form.findViewById(R.id.spinnerCategory);
        Spinner priority = form.findViewById(R.id.spinnerPriority);
        Spinner status = form.findViewById(R.id.spinnerStatus);
        CheckBox project = form.findViewById(R.id.checkProject);
        Button dateButton = form.findViewById(R.id.btnTaskDate);

        // Pre-fill task information
        title.setText(task.title);
        notes.setText(task.notes);
        project.setChecked(task.project);
        priority.setSelection(task.priority);
        status.setSelection(task.completed ? 2 : task.started ? 1 : 0);

        // Select saved category
        for (int i = 0; i < category.getCount(); i++) {
            if (category.getItemAtPosition(i).toString().equalsIgnoreCase(task.category)) {
                category.setSelection(i);
                break;
            }
        }

        // Date picker
        LocalDate[] selectedDate = {task.date};
        dateButton.setText(selectedDate[0].format(dateFormat));

        dateButton.setOnClickListener(v -> {
            LocalDate date = selectedDate[0];
            DatePickerDialog picker = new DatePickerDialog(this, (view, year, month, day) -> {
                selectedDate[0] = LocalDate.of(year, month + 1, day);
                dateButton.setText(selectedDate[0].format(dateFormat));
            }, date.getYear(), date.getMonthValue() - 1, date.getDayOfMonth());
            picker.show();
        });

        // Create popup
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(editing ? "Edit Task" : "Add Task");
        builder.setView(form);
        builder.setNegativeButton("Cancel", null);
        builder.setPositiveButton(editing ? "Update" : "Save", null);

        if (editing) {
            builder.setNeutralButton("Delete", null);
        }

        AlertDialog dialog = builder.create();
        dialog.show();

        // Save or update task
        Button saveButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        saveButton.setOnClickListener(v -> {
            String taskTitle = title.getText().toString().trim();

            // Input validation
            if (taskTitle.isEmpty()) {
                title.setError("Please enter a task title");
                title.requestFocus();
                return;
            }

            String taskNotes = notes.getText().toString().trim();
            String taskCategory = category.getSelectedItem().toString();
            int taskPriority = priority.getSelectedItemPosition();
            int taskStatus = status.getSelectedItemPosition();

            boolean completed = taskStatus == 2;
            boolean started = taskStatus == 1 || (completed && task.started);
            boolean isProject = project.isChecked();
            String dueDate = selectedDate[0].toString();

            // Prevent duplicate submissions
            saveButton.setEnabled(false);
            if (editing) {
                dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setEnabled(false);
            }

            runDatabaseAction(() -> {
                if (editing) {
                    return dbHelper.updateTask(task.id, taskTitle, dueDate, taskCategory,
                            taskPriority, taskNotes, isProject, started, completed);
                } else {
                    return dbHelper.addTask(taskTitle, dueDate, taskCategory,
                            taskPriority, taskNotes, isProject, started, completed);
                }
            }, success -> {
                if (success) {
                    showMessage(editing ? "Task updated" : "Task added");
                    dialog.dismiss();
                } else {
                    saveButton.setEnabled(true);
                    if (editing) {
                        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setEnabled(true);
                    }
                }
                loadTasks();
            });
        });

        // Delete button appears only when editing
        if (editing) {
            Button deleteButton = dialog.getButton(AlertDialog.BUTTON_NEUTRAL);
            deleteButton.setTextColor(getColor(R.color.red_600));
            deleteButton.setOnClickListener(v -> confirmDelete(task, dialog));
        }
    }

    // Confirm deletion
    private void confirmDelete(Task task, AlertDialog editor) {
        new AlertDialog.Builder(this)
                .setTitle("Delete task?")
                .setMessage("Delete \"" + task.title + "\"?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> {
                    editor.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
                    editor.getButton(AlertDialog.BUTTON_NEUTRAL).setEnabled(false);

                    runDatabaseAction(() -> dbHelper.deleteTask(task.id), success -> {
                        if (success) {
                            editor.dismiss();
                            showMessage("Task deleted");
                        } else {
                            editor.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                            editor.getButton(AlertDialog.BUTTON_NEUTRAL).setEnabled(true);
                        }
                        loadTasks();
                    });
                })
                .show();
    }

    // Execute database operations in the background
    private void runDatabaseAction(BooleanSupplier action, Consumer<Boolean> callback) {
        executor.execute(() -> {
            boolean success;
            try {
                success = action.getAsBoolean();
            } catch (RuntimeException e) {
                android.util.Log.e("Tasks", "Database operation failed", e);
                success = false;
            }

            final boolean result = success;
            runOnUiThread(() -> {
                if (isDestroyed() || isFinishing()) {
                    return;
                }
                if (!result) {
                    showMessage("Unable to save changes");
                }
                callback.accept(result);
            });
        });
    }

    // Convert dp to pixels
    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    // Display feedback message
    private void showMessage(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    // Preserve filters during screen rotation
    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putInt("selectedFilter", selectedFilter);
        outState.putInt("selectedPriority", selectedPriority);
        super.onSaveInstanceState(outState);
    }

    // Close database when activity is destroyed
    @Override
    protected void onDestroy() {
        executor.execute(dbHelper::close);
        executor.shutdown();
        super.onDestroy();
    }
}