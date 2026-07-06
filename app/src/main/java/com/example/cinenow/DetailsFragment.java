package com.example.cinenow;

import android.os.AsyncTask;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import org.json.JSONException;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

/**
 * Tab 2 — shows the details of the movie selected in Tab 1 (or the first
 * movie by default), plus its user reviews fetched from the TMDB reviews
 * endpoint with a dedicated AsyncTask.
 */
public class DetailsFragment extends Fragment {

    private static final String API_BASE_URL = "https://api.themoviedb.org/3";
    private static final String STATE_MOVIE = "state_movie";

    private View placeholderGroup;
    private ScrollView contentGroup;
    private ImageView backdrop;
    private TextView title;
    private TextView rating;
    private TextView release;
    private TextView overview;
    private TextView reviewsEmpty;
    private ReviewAdapter reviewAdapter;

    /** Movie delivered before the view existed — bound in onViewCreated. */
    private Movie pendingMovie;
    /** Movie currently on screen (saved across configuration changes). */
    private Movie currentMovie;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_details, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        placeholderGroup = view.findViewById(R.id.details_placeholder);
        contentGroup = view.findViewById(R.id.details_content);
        backdrop = view.findViewById(R.id.details_backdrop);
        title = view.findViewById(R.id.details_title);
        rating = view.findViewById(R.id.details_rating);
        release = view.findViewById(R.id.details_release);
        overview = view.findViewById(R.id.details_overview);
        reviewsEmpty = view.findViewById(R.id.details_reviews_empty);

        RecyclerView reviewsRecycler = view.findViewById(R.id.details_reviews);
        reviewsRecycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        reviewsRecycler.setNestedScrollingEnabled(false);
        reviewAdapter = new ReviewAdapter();
        reviewsRecycler.setAdapter(reviewAdapter);

        // A movie may have been selected before this view existed,
        // or one may have been saved before a configuration change.
        Movie toShow = pendingMovie;
        if (toShow == null && savedInstanceState != null) {
            toShow = (Movie) savedInstanceState.getSerializable(STATE_MOVIE);
        }
        if (toShow != null) {
            bind(toShow);
            pendingMovie = null;
        }
    }

    /**
     * Public entry point used by MainActivity to pass the selected movie.
     * Safe to call at any time: if the view hierarchy is not created yet,
     * the movie is stored and bound as soon as the view is ready.
     */
    public void updateMovieDetails(Movie movie) {
        if (getView() == null) {
            pendingMovie = movie;
            return;
        }
        bind(movie);
    }

    private void bind(Movie movie) {
        currentMovie = movie;

        placeholderGroup.setVisibility(View.GONE);
        contentGroup.setVisibility(View.VISIBLE);
        contentGroup.scrollTo(0, 0); // New movie — start at the top.

        title.setText(movie.getTitle());
        rating.setText(String.format(Locale.US, "%.1f / 10", movie.getVoteAverage()));
        release.setText(movie.getReleaseDate());

        String synopsis = movie.getOverview();
        overview.setText(synopsis == null || synopsis.isEmpty()
                ? getString(R.string.details_no_overview)
                : synopsis);

        // Prefer the wide backdrop; fall back to the poster.
        String imageUrl = movie.getBackdropUrl() != null
                ? movie.getBackdropUrl()
                : movie.getPosterUrl();
        Glide.with(this)
                .load(imageUrl)
                .placeholder(R.drawable.poster_placeholder)
                .error(R.drawable.poster_placeholder)
                .centerCrop()
                .into(backdrop);

        // Reviews: clear the previous movie's reviews so they never flash
        // on screen, then fetch fresh ones for this movie.
        reviewAdapter.clear();
        reviewsEmpty.setVisibility(View.GONE);
        new FetchReviewsTask().execute(movie.getId());
    }

    private void showEmptyReviews() {
        reviewAdapter.clear();
        reviewsEmpty.setVisibility(View.VISIBLE);
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (currentMovie != null) {
            outState.putSerializable(STATE_MOVIE, currentMovie);
        }
    }

    /**
     * Fetches the reviews of one movie in the background. Same AsyncTask +
     * HttpURLConnection pattern as the movie list (course requirement).
     */
    @SuppressWarnings("deprecation")
    private class FetchReviewsTask extends AsyncTask<Integer, Void, String> {

        /** Movie id of this request, to drop stale responses. */
        private int requestMovieId;

        @Override
        protected String doInBackground(Integer... ids) {
            requestMovieId = ids[0];
            HttpURLConnection connection = null;
            try {
                URL url = new URL(API_BASE_URL + "/movie/" + requestMovieId
                        + "/reviews?api_key=" + BuildConfig.TMDB_API_KEY);
                connection = (HttpURLConnection) url.openConnection();
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(15000);

                if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) {
                    return null;
                }

                StringBuilder response = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        response.append(line);
                    }
                }
                return response.toString();
            } catch (Exception e) {
                return null;
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }
        }

        @Override
        protected void onPostExecute(String json) {
            if (!isAdded()) {
                return; // Fragment is gone — don't touch its views.
            }
            // The user switched to another movie while this request was in
            // flight — its response belongs to the old movie, drop it.
            if (currentMovie == null || currentMovie.getId() != requestMovieId) {
                return;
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
}
