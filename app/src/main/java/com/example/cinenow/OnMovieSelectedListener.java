package com.example.cinenow;

/**
 * Implemented by MainActivity so MoviesFragment (Tab 1) can hand the
 * selected Movie over to DetailsFragment (Tab 2). This is the classic
 * "fragment → activity → fragment" communication pattern.
 */
public interface OnMovieSelectedListener {

    /**
     * @param movie         the movie to show in the Details tab
     * @param fromUserClick true when the user tapped a movie card (the app
     *                      then switches to the Details tab); false for the
     *                      automatic default selection of the first item
     *                      after the list loads (no tab switch).
     */
    void onMovieSelected(Movie movie, boolean fromUserClick);
}
