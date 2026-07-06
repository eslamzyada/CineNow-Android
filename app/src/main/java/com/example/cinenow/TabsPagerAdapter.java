package com.example.cinenow;

import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentPagerAdapter;

/**
 * Supplies the two fragments (Movies list / Details) to the ViewPager
 * and the tab titles to the TabLayout.
 */
public class TabsPagerAdapter extends FragmentPagerAdapter {

    public static final int TAB_COUNT = 2;
    public static final int TAB_MOVIES = 0;
    public static final int TAB_DETAILS = 1;

    private MoviesFragment moviesFragment;
    private DetailsFragment detailsFragment;

    public TabsPagerAdapter(@NonNull FragmentManager fm) {
        super(fm, BEHAVIOR_RESUME_ONLY_CURRENT_FRAGMENT);
    }

    @NonNull
    @Override
    public Fragment getItem(int position) {
        if (position == TAB_DETAILS) {
            return new DetailsFragment();
        }
        return new MoviesFragment();
    }

    /**
     * Captures the fragment instances actually managed by the
     * FragmentManager — after a configuration change getItem() is NOT
     * called again, so this is the only reliable way to reference them.
     */
    @NonNull
    @Override
    public Object instantiateItem(@NonNull ViewGroup container, int position) {
        Object fragment = super.instantiateItem(container, position);
        if (fragment instanceof MoviesFragment) {
            moviesFragment = (MoviesFragment) fragment;
        } else if (fragment instanceof DetailsFragment) {
            detailsFragment = (DetailsFragment) fragment;
        }
        return fragment;
    }

    @Nullable
    public MoviesFragment getMoviesFragment() {
        return moviesFragment;
    }

    @Nullable
    public DetailsFragment getDetailsFragment() {
        return detailsFragment;
    }

    @Override
    public int getCount() {
        return TAB_COUNT;
    }

    @Nullable
    @Override
    public CharSequence getPageTitle(int position) {
        return position == TAB_DETAILS ? "Details" : "Movies";
    }
}
