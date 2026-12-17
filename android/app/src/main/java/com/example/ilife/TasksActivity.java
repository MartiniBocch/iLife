package com.example.ilife;

import android.app.DatePickerDialog;
import android.database.Cursor;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Space;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.Toolbar;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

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
    private TextView txtEmpty;
    private TextView activeFilter;
    private LinearLayout taskGrid;
    private LinearLayout filterContainer;
    private ImageButton btnPriorityFilter;
    private ScrollView scroll;

    // Task filter options
    private static final int TODAY = 0;
    private static final int UPCOMING = 1;
    private static final int COMPLETED = 2;
    private static final int ALL = 3;
    private static final int OVERDUE = 4;
    private static final int PROJECTS = 5;
    private static final int TODO = 6;
    private static final int IN_PROGRESS = 7;

    private String[] views;

    private int selectedFilter = TODAY;
    private int selectedPriority = -1;

    private final ArrayList<Task> allTasks = new ArrayList<>();
    private final ArrayList<Task> visibleTasks = new ArrayList<>();

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private final DateTimeFormatter dateFormat =
            DateTimeFormatter.ofPattern(
                    "dd/MM/yyyy",
                    Locale.getDefault()
            );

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
    }

    // Initialise Task Manager
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        WindowCompat.setDecorFitsSystemWindows(
                getWindow(), false
        );

        setContentView(R.layout.activity_tasks);

        // Existing navigation drawer
        Toolbar toolbar = findViewById(R.id.toolbar);
        setupDrawer(toolbar, R.id.nav_tasks);

        if (getSupportActionBar() != null) {
            getSupportActionBar()
                    .setDisplayShowTitleEnabled(false);
        }

        dbHelper = new DatabaseHelper(this);

        // Connect XML components
        editSearch = findViewById(R.id.editTaskSearch);
        txtEmpty = findViewById(R.id.txtEmptyTasks);

        activeFilter = findViewById(
                R.id.activeTaskFilter
        );

        taskGrid = findViewById(R.id.taskGrid);

        filterContainer = findViewById(
                R.id.filterContainer
        );

        btnPriorityFilter = findViewById(
                R.id.btnPriorityFilter
        );

        scroll = findViewById(R.id.taskScroll);

        // Restore selected filters
        if (state != null) {

            selectedFilter = state.getInt(
                    "selectedFilter", TODAY
            );

            selectedPriority = state.getInt(
                    "selectedPriority", -1
            );
        }

        // Filter names
        String[] filters = getResources()
                .getStringArray(R.array.task_filters);

        views = new String[]{
                getString(R.string.tm_today),
                getString(R.string.tm_next),
                getString(R.string.tm_done),
                filters[0],
                getString(R.string.tm_overdue),
                filters[1],
                filters[2],
                filters[3]
        };

        // Add Task button
        findViewById(R.id.btnAddTask)
                .setOnClickListener(
                        v -> showTaskDialog(new Task())
                );

        // Filter button
        btnPriorityFilter.setOnClickListener(
                v -> showFilters()
        );

        // Clear additional filters
        activeFilter.setOnClickListener(v ->
                selectView(
                        selectedFilter > COMPLETED
                                ? TODAY
                                : selectedFilter,
                        -1
                )
        );

        setupSystemBars();
        setupTabs();
        setupSearch();

        // Adjust grid when screen width changes
        taskGrid.addOnLayoutChangeListener(
                (v, l, t, r, b, oldL, oldT, oldR, oldB) -> {

                    if (r - l != oldR - oldL) {
                        taskGrid.post(this::renderTasks);
                    }
                }
        );
    }

    // Prevent content overlapping system bars
    private void setupSystemBars() {

        View page = findViewById(R.id.taskPage);

        getWindow().setStatusBarColor(
                android.graphics.Color.TRANSPARENT
        );

        getWindow().setNavigationBarColor(
                getColor(R.color.white)
        );

        WindowCompat.getInsetsController(getWindow(), page)
                .setAppearanceLightStatusBars(true);

        WindowCompat.getInsetsController(getWindow(), page)
                .setAppearanceLightNavigationBars(true);

        ViewCompat.setOnApplyWindowInsetsListener(
                page,
                (view, insets) -> {

                    Insets bars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                                    | WindowInsetsCompat.Type.displayCutout()
                                    | WindowInsetsCompat.Type.ime()
                    );

                    view.setPadding(
                            bars.left,
                            bars.top,
                            bars.right,
                            bars.bottom
                    );

                    return insets;
                }
        );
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

                    task.id = cursor.getLong(
                            cursor.getColumnIndexOrThrow("id")
                    );

                    task.title = cursor.getString(
                            cursor.getColumnIndexOrThrow("title")
                    );

                    task.category = cursor.getString(
                            cursor.getColumnIndexOrThrow("category")
                    );

                    task.notes = cursor.getString(
                            cursor.getColumnIndexOrThrow("notes")
                    );

                    task.priority = cursor.getInt(
                            cursor.getColumnIndexOrThrow("priority")
                    );

                    task.completed = cursor.getInt(
                            cursor.getColumnIndexOrThrow("completed")
                    ) == 1;

                    task.started = cursor.getInt(
                            cursor.getColumnIndexOrThrow("started")
                    ) == 1;

                    task.project = cursor.getInt(
                            cursor.getColumnIndexOrThrow("is_project")
                    ) == 1;

                    String date = cursor.getString(
                            cursor.getColumnIndexOrThrow("due_date")
                    );

                    // Convert database date into LocalDate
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

                // Update the screen
                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    allTasks.clear();
                    allTasks.addAll(results);

                    applyFilters();
                });

            } catch (RuntimeException e) {

                android.util.Log.e(
                        "Tasks",
                        "Unable to load tasks",
                        e
                );

                runOnUiThread(() -> {

                    if (!isFinishing() && !isDestroyed()) {
                        showMessage("Unable to load tasks");
                    }
                });
            }
        });
    }

    // Live search
    private void setupSearch() {

        editSearch.addTextChangedListener(
                new TextWatcher() {

                    @Override
                    public void beforeTextChanged(
                            CharSequence s,
                            int start,
                            int count,
                            int after
                    ) {
                    }

                    @Override
                    public void onTextChanged(
                            CharSequence s,
                            int start,
                            int before,
                            int count
                    ) {
                        applyFilters();
                    }

                    @Override
                    public void afterTextChanged(Editable s) {
                    }
                }
        );
    }

    // Generate Today, Upcoming and Completed tabs
    private void setupTabs() {

        for (int i = TODAY; i <= COMPLETED; i++) {

            final int index = i;

            TextView tab = new TextView(this);

            tab.setText(views[i]);
            tab.setGravity(Gravity.CENTER);
            tab.setTextSize(15);
            tab.setMinHeight(dp(48));
            tab.setFocusable(true);

            tab.setOnClickListener(
                    v -> selectView(index, selectedPriority)
            );

            float weight = i == TODAY ? 0.8f : 1.1f;

            filterContainer.addView(
                    tab,
                    new LinearLayout.LayoutParams(
                            0,
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            weight
                    )
            );
        }

        updateTabs();
    }

    // Change selected filter
    private void selectView(int filter, int priority) {

        selectedFilter = filter;
        selectedPriority = priority;

        updateTabs();
        applyFilters();

        scroll.scrollTo(0, 0);
    }

    // Update selected tab appearance
    private void updateTabs() {

        for (int i = 0; i < filterContainer.getChildCount(); i++) {

            TextView tab = (TextView)
                    filterContainer.getChildAt(i);

            boolean selected = i == selectedFilter;

            GradientDrawable pill = new GradientDrawable();

            pill.setCornerRadius(dp(12));

            pill.setColor(
                    getColor(
                            selected
                                    ? R.color.slate_500
                                    : android.R.color.transparent
                    )
            );

            tab.setBackground(
                    new android.graphics.drawable.InsetDrawable(
                            pill,
                            dp(3),
                            dp(4),
                            dp(3),
                            dp(4)
                    )
            );

            tab.setTextColor(
                    getColor(
                            selected
                                    ? android.R.color.white
                                    : R.color.slate_500
                    )
            );

            tab.setSelected(selected);
        }

        // Display additional selected filters
        String label = selectedFilter > COMPLETED
                ? views[selectedFilter]
                : "";

        if (selectedPriority >= 0) {

            if (!label.isEmpty()) {
                label += " · ";
            }

            label += getResources()
                    .getStringArray(R.array.task_priorities)
                    [selectedPriority];
        }

        activeFilter.setText(
                getString(R.string.tm_extra, label)
        );

        activeFilter.setVisibility(
                label.isEmpty() ? View.GONE : View.VISIBLE
        );

        btnPriorityFilter.setColorFilter(
                getColor(
                        label.isEmpty()
                                ? R.color.slate_400
                                : R.color.slate_900
                )
        );
    }

    // Additional task and priority filters
    private void showFilters() {

        LinearLayout content = new LinearLayout(this);

        content.setOrientation(LinearLayout.VERTICAL);

        content.setPadding(
                dp(24),
                dp(16),
                dp(24),
                dp(8)
        );

        // Calculate overall completion
        int completed = 0;

        for (Task task : allTasks) {

            if (task.completed) {
                completed++;
            }
        }

        TextView summary = new TextView(this);

        summary.setText(
                getString(
                        R.string.task_summary,
                        completed,
                        allTasks.size()
                )
        );

        summary.setTextColor(
                getColor(R.color.slate_500)
        );

        content.addView(summary);

        // Task type filter
        Spinner view = addSpinner(
                content,
                R.string.tm_view,
                views,
                selectedFilter
        );

        // Priority filter
        String[] priorities = getResources()
                .getStringArray(R.array.task_priorities);

        String[] options = {
                getString(R.string.task_priority_all),
                priorities[0],
                priorities[1],
                priorities[2]
        };

        Spinner priority = addSpinner(
                content,
                R.string.tm_priority_filter,
                options,
                selectedPriority + 1
        );

        ScrollView container = new ScrollView(this);
        container.addView(content);

        new AlertDialog.Builder(this)
                .setTitle(R.string.tm_filters)
                .setView(container)
                .setPositiveButton(
                        android.R.string.ok,
                        (d, which) -> selectView(
                                view.getSelectedItemPosition(),
                                priority.getSelectedItemPosition() - 1
                        )
                )
                .setNegativeButton(
                        android.R.string.cancel,
                        null
                )
                .show();
    }

    // Generate dropdown menus for filters
    private Spinner addSpinner(
            LinearLayout content,
            int label,
            String[] choices,
            int selected
    ) {

        TextView heading = new TextView(this);

        heading.setText(label);
        heading.setPadding(0, dp(16), 0, 0);

        heading.setTextColor(
                getColor(R.color.slate_900)
        );

        content.addView(heading);

        Spinner spinner = new Spinner(this);

        spinner.setId(View.generateViewId());
        heading.setLabelFor(spinner.getId());

        ArrayAdapter<String> adapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        choices
                );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinner.setAdapter(adapter);
        spinner.setSelection(selected);

        content.addView(
                spinner,
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        dp(48)
                )
        );

        return spinner;
    }

    // Determine whether task matches selected view
    private boolean matchesView(Task task, LocalDate today) {

        switch (selectedFilter) {

            case TODAY:
                return task.date.equals(today);

            case UPCOMING:
                return task.date.isAfter(today);

            case COMPLETED:
                return task.completed;

            case OVERDUE:
                return !task.completed
                        && task.date.isBefore(today);

            case PROJECTS:
                return task.project;

            case TODO:
                return !task.completed && !task.started;

            case IN_PROGRESS:
                return !task.completed && task.started;

            default:
                return true;
        }
    }

    // Apply search and filters
    private void applyFilters() {

        LocalDate today = LocalDate.now();

        String query = editSearch.getText()
                .toString()
                .trim()
                .toLowerCase(Locale.ROOT);

        visibleTasks.clear();

        for (Task task : allTasks) {

            if (!matchesView(task, today)) {
                continue;
            }

            if (selectedPriority != -1
                    && task.priority != selectedPriority) {

                continue;
            }

            boolean matchesSearch =
                    task.title.toLowerCase(Locale.ROOT).contains(query)
                            || task.notes.toLowerCase(Locale.ROOT).contains(query)
                            || task.category.toLowerCase(Locale.ROOT).contains(query);

            if (matchesSearch) {
                visibleTasks.add(task);
            }
        }

        renderTasks();
    }

    // Display task cards in a responsive grid
    private void renderTasks() {

        if (isFinishing() || isDestroyed()) {
            return;
        }

        taskGrid.removeAllViews();

        txtEmpty.setVisibility(
                visibleTasks.isEmpty()
                        ? View.VISIBLE
                        : View.GONE
        );

        // Empty state
        if (visibleTasks.isEmpty()) {

            boolean emptyToday =
                    selectedFilter == TODAY
                            && selectedPriority == -1
                            && editSearch.length() == 0
                            && !allTasks.isEmpty();

            txtEmpty.setText(
                    emptyToday
                            ? R.string.tm_empty_today
                            : R.string.task_empty
            );

            return;
        }

        // Use one column for narrow screens or large text
        int columns = taskGrid.getWidth() >= dp(294)
                && getResources().getConfiguration().fontScale <= 1.2f
                ? 2 : 1;

        for (int i = 0; i < visibleTasks.size(); i += columns) {

            LinearLayout row = new LinearLayout(this);

            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setBaselineAligned(false);
            row.setClipChildren(false);

            LinearLayout.LayoutParams params =
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                    );

            params.bottomMargin = dp(13);

            taskGrid.addView(row, params);

            // First task card
            row.addView(
                    createTaskCard(visibleTasks.get(i), row)
            );

            if (columns == 2) {

                // Space between cards
                row.addView(
                        new Space(this),
                        new LinearLayout.LayoutParams(dp(13), 1)
                );

                // Second task card
                if (i + 1 < visibleTasks.size()) {

                    row.addView(
                            createTaskCard(
                                    visibleTasks.get(i + 1),
                                    row
                            )
                    );

                } else {

                    // Keep odd final card at half width
                    row.addView(
                            new Space(this),
                            new LinearLayout.LayoutParams(
                                    0, 1, 1f
                            )
                    );
                }
            }
        }
    }

    // Populate individual task card
    private View createTaskCard(Task task, LinearLayout row) {

        View card = getLayoutInflater().inflate(
                R.layout.item_task,
                row,
                false
        );

        card.setLayoutParams(
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1f
                )
        );

        TextView title = card.findViewById(
                R.id.txtTaskTitle
        );

        TextView date = card.findViewById(
                R.id.txtTaskDate
        );

        TextView priority = card.findViewById(
                R.id.txtTaskPriority
        );

        CheckBox checkbox = card.findViewById(
                R.id.checkTask
        );

        // Task title and deadline
        title.setText(task.title);

        date.setText(
                task.date.format(dateFormat)
        );

        // Highlight overdue deadlines
        if (!task.completed
                && task.date.isBefore(LocalDate.now())) {

            date.setTextColor(
                    getColor(R.color.red_600)
            );
        }

        // Priority
        String[] priorities = getResources()
                .getStringArray(R.array.task_priorities);

        priority.setText(
                task.priority == 1
                        ? getString(R.string.tm_mid)
                        : priorities[task.priority]
        );

        // Completion checkbox
        checkbox.setChecked(task.completed);

        checkbox.setText(
                task.completed
                        ? R.string.task_done
                        : R.string.task_mark_done
        );

        checkbox.setContentDescription(
                checkbox.getText() + ": " + task.title
        );

        // Tap card to edit task
        card.setOnClickListener(
                v -> showTaskDialog(task)
        );

        // Update task completion
        checkbox.setOnCheckedChangeListener(
                (button, checked) -> {

                    checkbox.setEnabled(false);

                    runDatabaseAction(
                            () -> dbHelper.updateTaskCompleted(
                                    task.id,
                                    checked
                            ),
                            success -> loadTasks()
                    );
                }
        );

        return card;
    }

    // Add and edit task popup
    private void showTaskDialog(Task task) {

        boolean editing = task.id != -1;

        View form = getLayoutInflater().inflate(
                R.layout.dialog_task,
                null
        );

        EditText title = form.findViewById(
                R.id.editTaskTitle
        );

        EditText notes = form.findViewById(
                R.id.editTaskNotes
        );

        Spinner category = form.findViewById(
                R.id.spinnerCategory
        );

        Spinner priority = form.findViewById(
                R.id.spinnerPriority
        );

        Spinner status = form.findViewById(
                R.id.spinnerStatus
        );

        CheckBox project = form.findViewById(
                R.id.checkProject
        );

        Button dateButton = form.findViewById(
                R.id.btnTaskDate
        );

        // Pre-fill task information
        title.setText(task.title);
        notes.setText(task.notes);

        project.setChecked(task.project);

        priority.setSelection(task.priority);

        status.setSelection(
                task.completed ? 2 : task.started ? 1 : 0
        );

        // Select saved category
        for (int i = 0; i < category.getCount(); i++) {

            if (category.getItemAtPosition(i)
                    .toString()
                    .equalsIgnoreCase(task.category)) {

                category.setSelection(i);
                break;
            }
        }

        // Date picker
        LocalDate[] selectedDate = {task.date};

        dateButton.setText(
                selectedDate[0].format(dateFormat)
        );

        dateButton.setOnClickListener(v -> {

            LocalDate date = selectedDate[0];

            DatePickerDialog picker =
                    new DatePickerDialog(
                            this,
                            (view, year, month, day) -> {

                                selectedDate[0] = LocalDate.of(
                                        year,
                                        month + 1,
                                        day
                                );

                                dateButton.setText(
                                        selectedDate[0].format(dateFormat)
                                );
                            },
                            date.getYear(),
                            date.getMonthValue() - 1,
                            date.getDayOfMonth()
                    );

            picker.show();
        });

        // Create popup
        AlertDialog.Builder builder =
                new AlertDialog.Builder(this);

        builder.setTitle(
                editing ? "Edit Task" : "Add Task"
        );

        builder.setView(form);

        builder.setNegativeButton("Cancel", null);

        builder.setPositiveButton(
                editing ? "Update" : "Save",
                null
        );

        if (editing) {
            builder.setNeutralButton("Delete", null);
        }

        AlertDialog dialog = builder.create();

        dialog.show();

        // Save or update task
        Button saveButton = dialog.getButton(
                AlertDialog.BUTTON_POSITIVE
        );

        saveButton.setOnClickListener(v -> {

            String taskTitle = title.getText()
                    .toString()
                    .trim();

            // Input validation
            if (taskTitle.isEmpty()) {

                title.setError("Please enter a task title");
                title.requestFocus();

                return;
            }

            String taskNotes = notes.getText()
                    .toString()
                    .trim();

            String taskCategory = category
                    .getSelectedItem()
                    .toString();

            int taskPriority =
                    priority.getSelectedItemPosition();

            int taskStatus =
                    status.getSelectedItemPosition();

            boolean completed = taskStatus == 2;

            boolean started = taskStatus == 1
                    || (completed && task.started);

            boolean isProject = project.isChecked();

            String dueDate = selectedDate[0].toString();

            // Prevent duplicate submissions
            saveButton.setEnabled(false);

            if (editing) {

                dialog.getButton(AlertDialog.BUTTON_NEUTRAL)
                        .setEnabled(false);
            }

            runDatabaseAction(() -> {

                if (editing) {

                    return dbHelper.updateTask(
                            task.id,
                            taskTitle,
                            dueDate,
                            taskCategory,
                            taskPriority,
                            taskNotes,
                            isProject,
                            started,
                            completed
                    );

                } else {

                    return dbHelper.addTask(
                            taskTitle,
                            dueDate,
                            taskCategory,
                            taskPriority,
                            taskNotes,
                            isProject,
                            started,
                            completed
                    );
                }

            }, success -> {

                if (success) {

                    // Keep saved task visible when its
                    // deadline or status changes
                    Task saved = new Task();

                    saved.date = selectedDate[0];
                    saved.started = started;
                    saved.completed = completed;
                    saved.project = isProject;

                    if (!matchesView(saved, LocalDate.now())) {

                        if (completed) {

                            selectedFilter = COMPLETED;

                        } else if (saved.date.isBefore(LocalDate.now())) {

                            selectedFilter = OVERDUE;

                        } else {

                            selectedFilter =
                                    saved.date.equals(LocalDate.now())
                                            ? TODAY
                                            : UPCOMING;
                        }
                    }

                    if (selectedPriority != taskPriority) {
                        selectedPriority = -1;
                    }

                    editSearch.setText("");

                    updateTabs();

                    scroll.scrollTo(0, 0);

                    showMessage(
                            editing ? "Task updated" : "Task added"
                    );

                    dialog.dismiss();

                } else {

                    saveButton.setEnabled(true);

                    if (editing) {

                        dialog.getButton(
                                AlertDialog.BUTTON_NEUTRAL
                        ).setEnabled(true);
                    }
                }

                loadTasks();
            });
        });

        // Delete button appears only when editing
        if (editing) {

            Button deleteButton = dialog.getButton(
                    AlertDialog.BUTTON_NEUTRAL
            );

            deleteButton.setTextColor(
                    getColor(R.color.red_600)
            );

            deleteButton.setOnClickListener(
                    v -> confirmDelete(task, dialog)
            );
        }
    }

    // Confirm task deletion
    private void confirmDelete(Task task, AlertDialog editor) {

        new AlertDialog.Builder(this)
                .setTitle("Delete task?")
                .setMessage(
                        "Delete \"" + task.title + "\"?"
                )
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> {

                    editor.getButton(
                            AlertDialog.BUTTON_POSITIVE
                    ).setEnabled(false);

                    editor.getButton(
                            AlertDialog.BUTTON_NEUTRAL
                    ).setEnabled(false);

                    runDatabaseAction(
                            () -> dbHelper.deleteTask(task.id),
                            success -> {

                                if (success) {

                                    editor.dismiss();

                                    showMessage("Task deleted");

                                } else {

                                    editor.getButton(
                                            AlertDialog.BUTTON_POSITIVE
                                    ).setEnabled(true);

                                    editor.getButton(
                                            AlertDialog.BUTTON_NEUTRAL
                                    ).setEnabled(true);
                                }

                                loadTasks();
                            }
                    );
                })
                .show();
    }

    // Execute database operations in the background
    private void runDatabaseAction(
            BooleanSupplier action,
            Consumer<Boolean> callback
    ) {

        executor.execute(() -> {

            boolean success;

            try {

                success = action.getAsBoolean();

            } catch (RuntimeException e) {

                android.util.Log.e(
                        "Tasks",
                        "Database operation failed",
                        e
                );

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

        return Math.round(
                value * getResources()
                        .getDisplayMetrics().density
        );
    }

    // Display feedback message
    private void showMessage(String message) {

        Toast.makeText(
                this,
                message,
                Toast.LENGTH_SHORT
        ).show();
    }

    // Preserve filters during screen rotation
    @Override
    protected void onSaveInstanceState(Bundle outState) {

        outState.putInt(
                "selectedFilter",
                selectedFilter
        );

        outState.putInt(
                "selectedPriority",
                selectedPriority
        );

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