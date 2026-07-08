package com.example.cinenow;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * App shell: toolbar + Options Menu on top, BottomNavigationView below,
 * swapping between the three sections (Movies, TV Shows, Search).
 * The Movies and TV Shows sections each host their own TabLayout +
 * ViewPager pair; Search results are handed back here so the matching
 * details tab can be opened.
 */
public class MainActivity extends AppCompatActivity
        implements SearchFragment.SearchResultListener {

    private static final int REQUEST_NOTIFICATIONS = 100;
    private static final String TAG_MOVIES = "host_movies";
    private static final String TAG_TV = "host_tv";
    private static final String TAG_SEARCH = "host_search";
    private static final String TAG_PROFILE = "host_profile";
    private static final String STATE_ACTIVE_TAG = "state_active_tag";

    private BottomNavigationView bottomNav;
    private Fragment moviesHost;
    private Fragment tvHost;
    private Fragment searchFragment;
    private Fragment profileFragment;
    private Fragment activeFragment;
    private TextView toolbarTitle;
    private TextView toolbarSubtitle;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        // The toolbar shows a custom styled title, so hide the default one.
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }
        toolbarTitle = findViewById(R.id.toolbar_title);
        toolbarSubtitle = findViewById(R.id.toolbar_subtitle);

        FragmentManager fm = getSupportFragmentManager();
        if (savedInstanceState == null) {
            moviesHost = new MoviesHostFragment();
            tvHost = new TvHostFragment();
            searchFragment = new SearchFragment();
            profileFragment = new ProfileFragment();
            // All sections are added once and shown/hidden afterwards,
            // so their state (scroll position, loaded pages) is preserved
            // when the user switches between them.
            fm.beginTransaction()
                    .add(R.id.nav_container, moviesHost, TAG_MOVIES)
                    .add(R.id.nav_container, tvHost, TAG_TV)
                    .hide(tvHost)
                    .add(R.id.nav_container, searchFragment, TAG_SEARCH)
                    .hide(searchFragment)
                    .add(R.id.nav_container, profileFragment, TAG_PROFILE)
                    .hide(profileFragment)
                    .commit();
            activeFragment = moviesHost;
        } else {
            moviesHost = fm.findFragmentByTag(TAG_MOVIES);
            tvHost = fm.findFragmentByTag(TAG_TV);
            searchFragment = fm.findFragmentByTag(TAG_SEARCH);
            profileFragment = fm.findFragmentByTag(TAG_PROFILE);
            String activeTag = savedInstanceState.getString(STATE_ACTIVE_TAG, TAG_MOVIES);
            activeFragment = fm.findFragmentByTag(activeTag);
            if (activeFragment == null) {
                activeFragment = moviesHost;
            }
        }

        bottomNav = findViewById(R.id.bottom_nav);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_movies) {
                switchTo(moviesHost);
            } else if (id == R.id.nav_tv) {
                switchTo(tvHost);
            } else if (id == R.id.nav_search) {
                switchTo(searchFragment);
            } else if (id == R.id.nav_profile) {
                switchTo(profileFragment);
            }
            return true;
        });

        updateToolbarFor(activeFragment);
        requestNotificationPermissionIfNeeded();
    }

    /** Shows the target section and hides the previous one. */
    private void switchTo(Fragment target) {
        if (target == null || target == activeFragment) {
            return;
        }
        getSupportFragmentManager().beginTransaction()
                .hide(activeFragment)
                .show(target)
                .commit();
        activeFragment = target;
        updateToolbarFor(target);
    }

    private void updateToolbarFor(Fragment section) {
        if (section == tvHost) {
            toolbarTitle.setText(R.string.title_tv);
            toolbarSubtitle.setText(R.string.subtitle_tv);
        } else if (section == searchFragment) {
            toolbarTitle.setText(R.string.title_search);
            toolbarSubtitle.setText(R.string.subtitle_search);
        } else if (section == profileFragment) {
            toolbarTitle.setText(R.string.title_profile);
            toolbarSubtitle.setText(R.string.subtitle_profile);
        } else {
            toolbarTitle.setText(R.string.now_showing);
            toolbarSubtitle.setText(R.string.toolbar_subtitle);
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        String activeTag = TAG_MOVIES;
        if (activeFragment == tvHost) {
            activeTag = TAG_TV;
        } else if (activeFragment == searchFragment) {
            activeTag = TAG_SEARCH;
        } else if (activeFragment == profileFragment) {
            activeTag = TAG_PROFILE;
        }
        outState.putString(STATE_ACTIVE_TAG, activeTag);
    }

    // ---------------------------------------------------------------
    // Search results -> the matching details tab
    // ---------------------------------------------------------------

    @Override
    public void openMovieDetails(Movie movie) {
        bottomNav.setSelectedItemId(R.id.nav_movies); // Triggers switchTo().
        ((MoviesHostFragment) moviesHost).onMovieSelected(movie, true);
    }

    @Override
    public void openTvDetails(TvSeries series) {
        bottomNav.setSelectedItemId(R.id.nav_tv);
        ((TvHostFragment) tvHost).onSeriesSelected(series, true);
    }

    // ---------------------------------------------------------------
    // Options Menu (course requirement: at least one menu)
    // ---------------------------------------------------------------

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_refresh) {
            // Refresh whichever section is currently visible.
            if (activeFragment instanceof Refreshable) {
                ((Refreshable) activeFragment).refreshContent();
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
