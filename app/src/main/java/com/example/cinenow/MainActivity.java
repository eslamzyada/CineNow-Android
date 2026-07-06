package com.example.cinenow;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.appcompat.widget.Toolbar;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.viewpager.widget.ViewPager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.tabs.TabLayout;

/**
 * Hosts the TabLayout + ViewPager with the two required fragments and
 * relays movie selections from Tab 1 (list) to Tab 2 (details).
 */
public class MainActivity extends AppCompatActivity implements OnMovieSelectedListener {

    private static final int REQUEST_NOTIFICATIONS = 100;
    private static final String STATE_HAS_SELECTION = "state_has_selection";

    private ViewPager viewPager;
    private TabLayout tabLayout;
    private TabsPagerAdapter pagerAdapter;

    /** True once any movie has been shown in the Details tab. */
    private boolean hasSelection = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        if (savedInstanceState != null) {
            hasSelection = savedInstanceState.getBoolean(STATE_HAS_SELECTION, false);
        }

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        // The toolbar shows a custom styled title, so hide the default one.
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }

        viewPager = findViewById(R.id.view_pager);
        tabLayout = findViewById(R.id.tab_layout);

        pagerAdapter = new TabsPagerAdapter(getSupportFragmentManager());
        viewPager.setAdapter(pagerAdapter);
        tabLayout.setupWithViewPager(viewPager);

        requestNotificationPermissionIfNeeded();
    }

    // ---------------------------------------------------------------
    // Fragment communication (Tab 1 -> Tab 2)
    // ---------------------------------------------------------------

    @Override
    public void onMovieSelected(Movie movie, boolean fromUserClick) {
        // The automatic "default to first item" selection must not override
        // an existing choice (e.g. after a refresh or a rotation).
        if (!fromUserClick && hasSelection) {
            return;
        }
        hasSelection = true;

        DetailsFragment details = pagerAdapter.getDetailsFragment();
        if (details != null) {
            details.updateMovieDetails(movie);
        }
        if (fromUserClick) {
            viewPager.setCurrentItem(TabsPagerAdapter.TAB_DETAILS, true);
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(STATE_HAS_SELECTION, hasSelection);
    }

    // ---------------------------------------------------------------
    // Options Menu (course requirement: at least one menu)
    // ---------------------------------------------------------------

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);

        MenuItem searchItem = menu.findItem(R.id.action_search);
        SearchView searchView = (SearchView) searchItem.getActionView();
        searchView.setQueryHint(getString(R.string.search_hint));

        // Restore an active search after a configuration change — BEFORE
        // attaching the listeners, so the expand/setQuery events cannot
        // accidentally clear the restored state.
        MoviesFragment moviesForRestore = pagerAdapter.getMoviesFragment();
        String activeQuery = moviesForRestore != null
                ? moviesForRestore.getActiveSearchQuery() : null;
        if (activeQuery != null && !activeQuery.isEmpty()) {
            searchItem.expandActionView();
            searchView.setQuery(activeQuery, false);
            searchView.clearFocus();
        }

        // Server-side search: one network request per submitted query,
        // not one per keystroke.
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                MoviesFragment movies = pagerAdapter.getMoviesFragment();
                if (movies != null) {
                    movies.submitSearch(query);
                }
                searchView.clearFocus(); // Hide the keyboard.
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                // No fetch per keystroke — but when the text is cleared,
                // gracefully fall back to category browsing.
                if (newText == null || newText.trim().isEmpty()) {
                    MoviesFragment movies = pagerAdapter.getMoviesFragment();
                    if (movies != null) {
                        movies.clearSearch();
                    }
                }
                return true;
            }
        });

        // Closing the SearchView (X / back) also exits search mode.
        searchItem.setOnActionExpandListener(new MenuItem.OnActionExpandListener() {
            @Override
            public boolean onMenuItemActionExpand(MenuItem item) {
                return true;
            }

            @Override
            public boolean onMenuItemActionCollapse(MenuItem item) {
                MoviesFragment movies = pagerAdapter.getMoviesFragment();
                if (movies != null) {
                    movies.clearSearch();
                }
                return true;
            }
        });
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_refresh) {
            MoviesFragment movies = pagerAdapter.getMoviesFragment();
            if (movies != null) {
                movies.loadMovies();
            }
            return true;
        } else if (id == R.id.action_about) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.app_name)
                    .setMessage(R.string.about_message)
                    .setPositiveButton(android.R.string.ok, null)
                    .show();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    // ---------------------------------------------------------------
    // Permissions
    // ---------------------------------------------------------------

    /**
     * Android 13+ requires the POST_NOTIFICATIONS runtime permission before
     * the app can show the success / error notifications.
     */
    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.POST_NOTIFICATIONS},
                    REQUEST_NOTIFICATIONS);
        }
    }
}
