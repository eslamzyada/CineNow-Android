package com.example.cinenow;

import android.os.AsyncTask;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import org.json.JSONException;

import java.util.List;
import java.util.Locale;

/**
 * TV Tab 2 — the drill-down details screen with three levels of data:
 * Level 1: the show itself (backdrop, title, rating, overview),
 * Level 2: its seasons (horizontal cards, fetched from /tv/{id}),
 * Level 3: the episodes of the selected season
 *          (fetched from /tv/{id}/season/{n}),
 * plus the show's reviews at the bottom — all via AsyncTasks.
 */
public class TvDetailsFragment extends Fragment {

    private static final String STATE_SERIES = "state_series";
    private static final String STATE_SEASON_NUMBER = "state_season_number";

    private View placeholderGroup;
    private ScrollView contentGroup;
    private ImageView backdrop;
    private TextView title;
    private TextView rating;
    private TextView airDate;
    private TextView overview;
    private TextView seasonsEmpty;
    private TextView episodesEmpty;
    private TextView reviewsEmpty;
    private ProgressBar episodesProgress;
    private SeasonAdapter seasonAdapter;
    private EpisodeAdapter episodeAdapter;
    private ReviewAdapter reviewAdapter;
    private WatchlistButtonController watchlistController;

    /** Series delivered before the view existed — bound in onViewCreated. */
    private TvSeries pendingSeries;
    /** Series currently on screen (saved across configuration changes). */
    private TvSeries currentSeries;
    /** Season number whose episodes are currently shown / being fetched. */
    private int selectedSeasonNumber = -1;
    /** Season to re-select after a configuration change. */
    private int pendingSeasonNumber = -1;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_tv_details, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        placeholderGroup = view.findViewById(R.id.tv_details_placeholder);
        contentGroup = view.findViewById(R.id.tv_details_content);
        backdrop = view.findViewById(R.id.tv_details_backdrop);
        title = view.findViewById(R.id.tv_details_title);
        rating = view.findViewById(R.id.tv_details_rating);
        airDate = view.findViewById(R.id.tv_details_air_date);
        overview = view.findViewById(R.id.tv_details_overview);
        seasonsEmpty = view.findViewById(R.id.tv_details_seasons_empty);
        episodesEmpty = view.findViewById(R.id.tv_details_episodes_empty);
        reviewsEmpty = view.findViewById(R.id.tv_details_reviews_empty);
        episodesProgress = view.findViewById(R.id.tv_details_episodes_progress);

        // Firestore actions: watchlist bookmark + custom review dialog.
        watchlistController = new WatchlistButtonController(
                (ImageButton) view.findViewById(R.id.tv_details_bookmark));
        view.findViewById(R.id.tv_details_write_review).setOnClickListener(v -> {
            if (currentSeries != null) {
                ReviewDialog.show(requireContext(),
                        "tv_" + currentSeries.getId(), currentSeries.getName());
            }
        });

        // Level 2: horizontal seasons row.
        RecyclerView seasonsRecycler = view.findViewById(R.id.tv_details_seasons);
        seasonsRecycler.setLayoutManager(new LinearLayoutManager(
                requireContext(), LinearLayoutManager.HORIZONTAL, false));
        seasonAdapter = new SeasonAdapter(this::onSeasonSelected);
        seasonsRecycler.setAdapter(seasonAdapter);

        // Level 3: vertical episodes list inside the ScrollView.
        RecyclerView episodesRecycler = view.findViewById(R.id.tv_details_episodes);
        episodesRecycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        episodesRecycler.setNestedScrollingEnabled(false);
        episodeAdapter = new EpisodeAdapter();
        episodesRecycler.setAdapter(episodeAdapter);

        // Reviews at the bottom (same adapter as the movie details).
        RecyclerView reviewsRecycler = view.findViewById(R.id.tv_details_reviews);
        reviewsRecycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        reviewsRecycler.setNestedScrollingEnabled(false);
        reviewAdapter = new ReviewAdapter();
        reviewsRecycler.setAdapter(reviewAdapter);

        TvSeries toShow = pendingSeries;
        if (toShow == null && savedInstanceState != null) {
            toShow = (TvSeries) savedInstanceState.getSerializable(STATE_SERIES);
            pendingSeasonNumber = savedInstanceState.getInt(STATE_SEASON_NUMBER, -1);
        }
        if (toShow != null) {
            bind(toShow);
            pendingSeries = null;
        }
    }

    /**
     * Public entry point used by TvHostFragment to pass the selected show.
     * Safe to call before the view exists (the series is bound later).
     */
    public void updateSeriesDetails(TvSeries series) {
        if (getView() == null) {
            pendingSeries = series;
            return;
        }
        bind(series);
    }

    private void bind(TvSeries series) {
        currentSeries = series;
        selectedSeasonNumber = -1;

        placeholderGroup.setVisibility(View.GONE);
        contentGroup.setVisibility(View.VISIBLE);
        contentGroup.scrollTo(0, 0); // New show — start at the top.

        title.setText(series.getName());
        rating.setText(String.format(Locale.US, "%.1f / 10", series.getVoteAverage()));
        airDate.setText(series.getFirstAirDate());

        String synopsis = series.getOverview();
        overview.setText(synopsis == null || synopsis.isEmpty()
                ? getString(R.string.details_no_overview)
                : synopsis);

        String imageUrl = series.getBackdropUrl() != null
                ? series.getBackdropUrl()
                : series.getPosterUrl();
        Glide.with(this)
                .load(imageUrl)
                .placeholder(R.drawable.poster_placeholder)
                .error(R.drawable.poster_placeholder)
                .centerCrop()
                .into(backdrop);

        // Point the watchlist bookmark at this show.
        watchlistController.bind("tv_" + series.getId(),
                series.getName(), series.getPosterUrl());

        // Reset all drill-down sections before refetching them.
        seasonAdapter.clear();
        episodeAdapter.clear();
        reviewAdapter.clear();
        seasonsEmpty.setVisibility(View.GONE);
        episodesEmpty.setVisibility(View.GONE);
        reviewsEmpty.setVisibility(View.GONE);
        episodesProgress.setVisibility(View.GONE);

        new FetchSeriesDetailTask().execute(series.getId());
        new FetchTvReviewsTask().execute(series.getId());
    }

    /** Level 2 -> Level 3: a season card was tapped (or auto-selected). */
    private void onSeasonSelected(Season season) {
        if (currentSeries == null) {
            return;
        }
        selectedSeasonNumber = season.getSeasonNumber();
        episodeAdapter.clear();
        episodesEmpty.setVisibility(View.GONE);
        episodesProgress.setVisibility(View.VISIBLE);
        new FetchEpisodesTask(currentSeries.getId(), season.getSeasonNumber()).execute();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (currentSeries != null) {
            outState.putSerializable(STATE_SERIES, currentSeries);
            outState.putInt(STATE_SEASON_NUMBER, selectedSeasonNumber);
        }
    }

    // ---------------------------------------------------------------
    // Level 2: fetch the show detail to obtain its seasons
    // ---------------------------------------------------------------

    @SuppressWarnings("deprecation")
    private class FetchSeriesDetailTask extends AsyncTask<Integer, Void, String> {

        private int requestSeriesId;

        @Override
        protected String doInBackground(Integer... ids) {
            requestSeriesId = ids[0];
            return Api.get(Api.BASE_URL + "/tv/" + requestSeriesId
                    + "?api_key=" + BuildConfig.TMDB_API_KEY);
        }

        @Override
        protected void onPostExecute(String json) {
            if (!isAdded()) {
                return;
            }
            if (currentSeries == null || currentSeries.getId() != requestSeriesId) {
                return; // Stale: another show was selected mid-flight.
            }

            if (json == null) {
                seasonsEmpty.setVisibility(View.VISIBLE);
                return;
            }

            try {
                List<Season> seasons = Season.parseFromSeriesDetail(json);
                if (seasons.isEmpty()) {
                    seasonsEmpty.setVisibility(View.VISIBLE);
                    return;
                }

                // Re-select the restored season after rotation, else the first.
                int selectIndex = 0;
                for (int i = 0; i < seasons.size(); i++) {
                    if (seasons.get(i).getSeasonNumber() == pendingSeasonNumber) {
                        selectIndex = i;
                        break;
                    }
                }
                pendingSeasonNumber = -1;

                seasonAdapter.setSeasons(seasons, selectIndex);
                // Auto-load the selected season's episodes (default-to-first
                // philosophy, applied one level deeper).
                onSeasonSelected(seasons.get(selectIndex));
            } catch (JSONException e) {
                seasonsEmpty.setVisibility(View.VISIBLE);
            }
        }
    }

    // ---------------------------------------------------------------
    // Level 3: fetch the episodes of one season
    // ---------------------------------------------------------------

    @SuppressWarnings("deprecation")
    private class FetchEpisodesTask extends AsyncTask<Void, Void, String> {

        private final int requestSeriesId;
        private final int requestSeasonNumber;

        FetchEpisodesTask(int seriesId, int seasonNumber) {
            this.requestSeriesId = seriesId;
            this.requestSeasonNumber = seasonNumber;
        }

        @Override
        protected String doInBackground(Void... voids) {
            return Api.get(Api.BASE_URL + "/tv/" + requestSeriesId
                    + "/season/" + requestSeasonNumber
                    + "?api_key=" + BuildConfig.TMDB_API_KEY);
        }

        @Override
        protected void onPostExecute(String json) {
            if (!isAdded()) {
                return;
            }
            // Stale if the show changed or another season was tapped.
            if (currentSeries == null
                    || currentSeries.getId() != requestSeriesId
                    || selectedSeasonNumber != requestSeasonNumber) {
                return;
            }

            episodesProgress.setVisibility(View.GONE);

            if (json == null) {
                episodesEmpty.setVisibility(View.VISIBLE);
                return;
            }

            try {
                List<Episode> episodes = Episode.parseFromSeasonDetail(json);
                if (episodes.isEmpty()) {
                    episodesEmpty.setVisibility(View.VISIBLE);
                } else {
                    episodesEmpty.setVisibility(View.GONE);
                    episodeAdapter.setEpisodes(episodes);
                }
            } catch (JSONException e) {
                episodesEmpty.setVisibility(View.VISIBLE);
            }
        }
    }

    // ---------------------------------------------------------------
    // Reviews (same pattern as movie details)
    // ---------------------------------------------------------------

    @SuppressWarnings("deprecation")
    private class FetchTvReviewsTask extends AsyncTask<Integer, Void, String> {

        private int requestSeriesId;

        @Override
        protected String doInBackground(Integer... ids) {
            requestSeriesId = ids[0];
            return Api.get(Api.BASE_URL + "/tv/" + requestSeriesId
                    + "/reviews?api_key=" + BuildConfig.TMDB_API_KEY);
        }

        @Override
        protected void onPostExecute(String json) {
            if (!isAdded()) {
                return;
            }
            if (currentSeries == null || currentSeries.getId() != requestSeriesId) {
                return; // Stale response.
            }

            if (json == null) {
                showEmptyReviews();
                return;
            }

            try {
                List<Review> reviews = Review.parseResults(json);
                if (reviews.isEmpty()) {
                    showEmptyReviews();
                } else {
                    reviewsEmpty.setVisibility(View.GONE);
                    reviewAdapter.setReviews(reviews);
                }
            } catch (JSONException e) {
                showEmptyReviews();
            }
        }
    }

    private void showEmptyReviews() {
        reviewAdapter.clear();
        reviewsEmpty.setVisibility(View.VISIBLE);
    }
}
