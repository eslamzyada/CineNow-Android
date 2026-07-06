package com.example.cinenow;

import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentPagerAdapter;

/**
 * Supplies the two TV fragments (Shows list / Details) to the ViewPager
 * of the TV Shows section — mirrors TabsPagerAdapter on the movie side.
 */
public class TvTabsPagerAdapter extends FragmentPagerAdapter {

    public static final int TAB_COUNT = 2;
    public static final int TAB_SHOWS = 0;
    public static final int TAB_DETAILS = 1;

    private TvFragment tvFragment;
    private TvDetailsFragment tvDetailsFragment;

    public TvTabsPagerAdapter(@NonNull FragmentManager fm) {
        super(fm, BEHAVIOR_RESUME_ONLY_CURRENT_FRAGMENT);
    }

    @NonNull
    @Override
    public Fragment getItem(int position) {
        if (position == TAB_DETAILS) {
            return new TvDetailsFragment();
        }
        return new TvFragment();
    }

    /** Captures the instances managed by the FragmentManager (getItem()
     *  is not called again after a configuration change). */
    @NonNull
    @Override
    public Object instantiateItem(@NonNull ViewGroup container, int position) {
        Object fragment = super.instantiateItem(container, position);
        if (fragment instanceof TvFragment) {
            tvFragment = (TvFragment) fragment;
        } else if (fragment instanceof TvDetailsFragment) {
            tvDetailsFragment = (TvDetailsFragment) fragment;
        }
        return fragment;
    }

    @Nullable
    public TvFragment getTvFragment() {
        return tvFragment;
    }

    @Nullable
    public TvDetailsFragment getTvDetailsFragment() {
        return tvDetailsFragment;
    }

    @Override
    public int getCount() {
        return TAB_COUNT;
    }

    @Nullable
    @Override
    public CharSequence getPageTitle(int position) {
        return position == TAB_DETAILS ? "Details" : "Shows";
    }
}
