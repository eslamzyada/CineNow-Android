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
 * The TV Shows section of the bottom navigation. Hosts its own
 * TabLayout + ViewPager pair (Shows list / Details) — an exact mirror
 * of MoviesHostFragment.
 */
public class TvHostFragment extends Fragment
        implements OnSeriesSelectedListener, Refreshable {

    private static final String STATE_HAS_SELECTION = "state_tv_has_selection";

    private ViewPager viewPager;
    private TvTabsPagerAdapter pagerAdapter;

    /** True once any series has been shown in the Details tab. */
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

        pagerAdapter = new TvTabsPagerAdapter(getChildFragmentManager());
        viewPager.setAdapter(pagerAdapter);
        tabLayout.setupWithViewPager(viewPager);
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(STATE_HAS_SELECTION, hasSelection);
    }

    @Override
    public void onSeriesSelected(TvSeries series, boolean fromUserClick) {
        if (!fromUserClick && hasSelection) {
            return; // Default selection must not override an existing choice.
        }
        hasSelection = true;

        TvDetailsFragment details = pagerAdapter.getTvDetailsFragment();
        if (details != null) {
            details.updateSeriesDetails(series);
        }
        if (fromUserClick && viewPager != null) {
            viewPager.setCurrentItem(TvTabsPagerAdapter.TAB_DETAILS, true);
        }
    }

    /** Toolbar Refresh menu item, routed here by MainActivity. */
    @Override
    public void refreshContent() {
        TvFragment shows = pagerAdapter != null ? pagerAdapter.getTvFragment() : null;
        if (shows != null) {
            shows.loadShows();
        }
    }
}
