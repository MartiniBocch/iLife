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
    protected NavigationView navigationView;
    protected Toolbar toolbar;

    // Supports teammates' activities: setupDrawer(toolbar, R.id.nav_...)
    protected void setupDrawer(Toolbar toolbar, int currentMenuId) {
        this.toolbar = toolbar;
        initDrawer(currentMenuId, null);
    }

    // Supports WellnessActivity: setupDrawer(R.id.nav_personal, "Personal Wellness")
    protected void setupDrawer(int currentMenuId, String title) {
        this.toolbar = findViewById(R.id.toolbar);
        initDrawer(currentMenuId, title);
    }

    private void initDrawer(int currentMenuId, String title) {
        drawerLayout = findViewById(R.id.drawer_layout);
        NavigationView navigationView = findViewById(R.id.nav_view);

        if (toolbar != null) {
            if (title != null) {
                toolbar.setTitle(title);
            }
            setSupportActionBar(toolbar);
        }

        if (drawerLayout != null && toolbar != null) {
            ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                    this,
                    drawerLayout,
                    toolbar,
                    android.R.string.ok,
                    android.R.string.cancel
            );
            drawerLayout.addDrawerListener(toggle);
            toggle.syncState();
        }

        if (navigationView != null) {
            navigationView.setCheckedItem(currentMenuId);
            navigationView.setNavigationItemSelectedListener(item -> {
                int id = item.getItemId();

                if (id == R.id.nav_home) {
                    if (!(this instanceof HomeActivity)) {
                        startActivity(new Intent(this, HomeActivity.class));
                        overridePendingTransition(0, 0);
                        finish();
                    }
                } else if (id == R.id.nav_calendar) {
                    if (!(this instanceof CalendarActivity)) {
                        startActivity(new Intent(this, CalendarActivity.class));
                        overridePendingTransition(0, 0);
                        finish();
                    }
                } else if (id == R.id.nav_work) {
                    if (!(this instanceof WorkActivity)) {
                        startActivity(new Intent(this, WorkActivity.class));
                        overridePendingTransition(0, 0);
                        finish();
                    }
                } else if (id == R.id.nav_finances) {
                    if (!(this instanceof FinancesActivity)) {
                        startActivity(new Intent(this, FinancesActivity.class));
                        overridePendingTransition(0, 0);
                        finish();
                    }
                } else if (id == R.id.nav_personal) {
                    if (!(this instanceof WellnessActivity)) {
                        startActivity(new Intent(this, WellnessActivity.class));
                        overridePendingTransition(0, 0);
                        finish();
                    }
                } else {
                    Toast.makeText(this, item.getTitle() + " coming soon", Toast.LENGTH_SHORT).show();
                }

                if (drawerLayout != null) {
                    drawerLayout.closeDrawer(GravityCompat.START);
                }
                return true;
            });
        }
            finish();
        }
    }

    @Override
    public void onBackPressed() {
        if (drawerLayout != null && drawerLayout.isDrawerOpen(GravityCompat.START)) {
            drawerLayout.closeDrawer(GravityCompat.START);
        } else {
            super.onBackPressed();
        }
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
