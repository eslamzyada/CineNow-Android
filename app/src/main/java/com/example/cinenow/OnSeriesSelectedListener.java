package com.example.cinenow;

/**
 * Implemented by TvHostFragment so TvFragment (TV Tab 1) can hand the
 * selected series over to TvDetailsFragment (TV Tab 2) — the same
 * pattern as OnMovieSelectedListener on the movie side.
 */
public interface OnSeriesSelectedListener {

    /**
     * @param series        the series to show in the Details tab
     * @param fromUserClick true when the user tapped a card (the app then
     *                      switches to the Details tab); false for the
     *                      automatic default selection of the first item.
     */
    void onSeriesSelected(TvSeries series, boolean fromUserClick);
}
