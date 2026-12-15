package com.example.ilife;

import android.database.Cursor;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.RadioButton;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.Toolbar;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

public class FinancesActivity extends BaseDrawerActivity {
    DatabaseHelper dbHelper;
    TextView txtBalance,txtIncome,txtExpense;
    EditText editTitle, editAmount;
    RadioButton rbIncome,rbExpense;
    Spinner spnCategory;
    Button btnSave;
    ListView lstFinances;

    ArrayList<Integer> financeIds = new ArrayList<>();
    ArrayList<String> financeRows = new ArrayList<>();
    int editingId = -1; // -1 means we're adding, not editing

    //categories for the spinner
    String[] categories = {"Salary","Gig","Allowance","Food","Transport","Rent","Study","Other"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_finances);

        Toolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle("Finances");
        setupDrawer(toolbar, R.id.nav_finances);

        dbHelper = new DatabaseHelper(this);

        txtBalance = findViewById(R.id.txtBalance);
        txtIncome = findViewById(R.id.txtIncome);
        txtExpense = findViewById(R.id.txtExpense);
        editTitle = findViewById(R.id.editTitle);
        editAmount = findViewById(R.id.editAmount);
        rbIncome = findViewById(R.id.rbIncome);
        rbExpense = findViewById(R.id.rbExpense);
        spnCategory = findViewById(R.id.spnCategory);
        btnSave = findViewById(R.id.btnSave);
        lstFinances = findViewById(R.id.lstFinances);

        spnCategory.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item, categories));
        //TODO maybe add a date picker later

        btnSave.setOnClickListener(v -> saveFinance());

        // tap = edit
        lstFinances.setOnItemClickListener((parent, view, position, id) -> editFinance(position));

        // long press = delete
        lstFinances.setOnItemLongClickListener((parent, view, position, id) -> {
            deleteFinance(position);
            return true;
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadFinances();
    }

    void loadFinances() {
        financeIds.clear();
        financeRows.clear();
        double income=0, expense=0;

        Cursor cursor = dbHelper.getAllFinances();
        // go through every row and add up income/expense as we go
        while (cursor.moveToNext()) {
            int id = cursor.getInt(cursor.getColumnIndexOrThrow("id"));
            String title = cursor.getString(cursor.getColumnIndexOrThrow("title"));
            String type = cursor.getString(cursor.getColumnIndexOrThrow("type"));
            String category = cursor.getString(cursor.getColumnIndexOrThrow("category"));
            double amount = cursor.getDouble(cursor.getColumnIndexOrThrow("amount"));
            String date = cursor.getString(cursor.getColumnIndexOrThrow("date"));

            String sign;
            if(type.equals("income")){
                income += amount;
                sign = "+";
            } else {
                expense += amount;
                sign = "-";
            }

            financeIds.add(id);
            financeRows.add(String.format("%sRM %.2f   %s\n%s - %s", sign, amount, title, category, date));
        }
        cursor.close();

        lstFinances.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, financeRows));
        txtBalance.setText(String.format("RM %.2f", income - expense));
        txtIncome.setText(String.format("Income: RM %.2f", income));
        txtExpense.setText(String.format("Expenses: RM %.2f", expense));
    }

    void clearForm() {
        editingId = -1;
        editTitle.setText("");
        editAmount.setText("");
        rbExpense.setChecked(true);
        spnCategory.setSelection(0);
        btnSave.setText("Add");
    }

    void saveFinance() {
        String title = editTitle.getText().toString().trim();
        String amountText = editAmount.getText().toString().trim();

        if(title.isEmpty()){
            editTitle.setError("Enter a title");
            return;
        }
        double amount;
        try {
            amount = Double.parseDouble(amountText);
        } catch (NumberFormatException e) {
            editAmount.setError("Amount?");
            return;
        }
        //Log.d("FIN", "amount = " + amount);
        if (amount<=0) {
            editAmount.setError("Amount cant be 0 or less");
            return;
        }

        String type = rbIncome.isChecked() ? "income" : "expense";
        String category = spnCategory.getSelectedItem().toString();

        if (editingId == -1) {
            // new records just use today's date
            String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
            dbHelper.addFinance(title, type, category, amount, today);
            Toast.makeText(this, "Added!", Toast.LENGTH_SHORT).show();
        } else {
            dbHelper.updateFinance(editingId, title, type, category, amount);
            Toast.makeText(this, "Record updated", Toast.LENGTH_SHORT).show();
        }

        clearForm();
        loadFinances();
    }

    void editFinance(int position) {
        editingId = financeIds.get(position);

        // list is in the same order as the query so position matches
        Cursor cursor = dbHelper.getAllFinances();
        cursor.moveToPosition(position);
        editTitle.setText(cursor.getString(cursor.getColumnIndexOrThrow("title")));
        editAmount.setText(String.valueOf(cursor.getDouble(cursor.getColumnIndexOrThrow("amount"))));
        String type = cursor.getString(cursor.getColumnIndexOrThrow("type"));
        String category = cursor.getString(cursor.getColumnIndexOrThrow("category"));
        cursor.close();

        rbIncome.setChecked(type.equals("income"));
        rbExpense.setChecked(type.equals("expense"));
        // find the category in the spinner
        for (int i = 0; i < categories.length; i++) {
            if (categories[i].equals(category)) spnCategory.setSelection(i);
        }
        btnSave.setText("Update");
        // btnSave.setText("Save changes");
    }

    void deleteFinance(int position) {
        int id = financeIds.get(position);
        new AlertDialog.Builder(this)
                .setTitle("Delete record?")
                .setMessage("Are you sure?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    dbHelper.deleteFinance(id);
                    Toast.makeText(this, "Record deleted", Toast.LENGTH_SHORT).show();
                    clearForm();
                    loadFinances();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        dbHelper.close();
    }
}
