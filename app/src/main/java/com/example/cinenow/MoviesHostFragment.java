package com.example.cinenow;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.viewpager.widget.ViewPager;

import com.google.android.material.tabs.TabLayout;

/**
 * The Movies section of the bottom navigation. Hosts the course-required
 * TabLayout + ViewPager pair (Movies list / Details) and relays movie
 * selections from Tab 1 to Tab 2 — the role MainActivity played before
 * the bottom navigation was introduced.
 */
public class MoviesHostFragment extends Fragment
        implements OnMovieSelectedListener, Refreshable {

    private static final String STATE_HAS_SELECTION = "state_has_selection";

    private ViewPager viewPager;
    private TabsPagerAdapter pagerAdapter;

    /** True once any movie has been shown in the Details tab. */
    private boolean hasSelection = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_media_host, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (savedInstanceState != null) {
            hasSelection = savedInstanceState.getBoolean(STATE_HAS_SELECTION, false);
        }

        viewPager = view.findViewById(R.id.host_view_pager);
        TabLayout tabLayout = view.findViewById(R.id.host_tab_layout);

        pagerAdapter = new TabsPagerAdapter(getChildFragmentManager());
        viewPager.setAdapter(pagerAdapter);
        tabLayout.setupWithViewPager(viewPager);
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(STATE_HAS_SELECTION, hasSelection);
    }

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
        if (fromUserClick && viewPager != null) {
            viewPager.setCurrentItem(TabsPagerAdapter.TAB_DETAILS, true);
        }
    }

    /** Toolbar Refresh menu item, routed here by MainActivity. */
    @Override
    public void refreshContent() {
        MoviesFragment movies = pagerAdapter != null
                ? pagerAdapter.getMoviesFragment() : null;
        if (movies != null) {
            movies.loadMovies();
        }
    }
}
