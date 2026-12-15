package com.example.ilife;

import android.os.Build;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import com.google.android.material.navigation.NavigationView;

public abstract class BaseDrawerActivity extends AppCompatActivity {

    protected DrawerLayout drawerLayout;
    private static final String TAG = "iLifeLifecycle";

    protected void setupDrawer(Toolbar toolbar, int activeMenuId) {
        setSupportActionBar(toolbar);
        drawerLayout = findViewById(R.id.drawer_layout);
        NavigationView navigationView = findViewById(R.id.nav_view);

        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this, drawerLayout, toolbar,
                R.string.navigation_drawer_open, R.string.navigation_drawer_close);
        drawerLayout.addDrawerListener(toggle);
        toggle.syncState();

        navigationView.setCheckedItem(activeMenuId);

        navigationView.setNavigationItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id != activeMenuId) {
                navigateTo(id);
            }
            drawerLayout.closeDrawer(GravityCompat.START);
            return true;
        });
    }

    private void navigateTo(int menuId) {
        Intent intent = null;
        if (menuId == R.id.nav_home) intent = new Intent(this, HomeActivity.class);
        //else if (menuId == R.id.nav_calendar) intent = new Intent(this, CalendarActivity.class);
        //else if (menuId == R.id.nav_tasks) intent = new Intent(this, TasksActivity.class);
        else if (menuId == R.id.nav_work) intent = new Intent(this, WorkActivity.class);
        else if (menuId == R.id.nav_finances) intent = new Intent(this, FinancesActivity.class);
        //else if (menuId == R.id.nav_education) intent = new Intent(this, EducationActivity.class);
        //else if (menuId == R.id.nav_personal) intent = new Intent(this, PersonalActivity.class);
        //else if (menuId == R.id.nav_cycle) intent = new Intent(this, CycleActivity.class);

        if (intent != null) {
            startActivity(intent);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(android.app.Activity.OVERRIDE_TRANSITION_OPEN, 0, 0);
        } else {
            overridePendingTransition(0, 0);
        }
            finish();
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, getClass().getSimpleName() + ": onCreate");
    }

    @Override
    protected void onStart() {
        super.onStart();
        Log.d(TAG, getClass().getSimpleName() + ": onStart");
    }

    @Override
    protected void onResume() {
        super.onResume();
        Log.d(TAG, getClass().getSimpleName() + ": onResume");
    }

    @Override
    protected void onPause() {
        super.onPause();
        Log.d(TAG, getClass().getSimpleName() + ": onPause");
    }

    @Override
    protected void onStop() {
        super.onStop();
        Log.d(TAG, getClass().getSimpleName() + ": onStop");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        Log.d(TAG, getClass().getSimpleName() + ": onDestroy");
    }
}
