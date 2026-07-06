package com.example.cinenow;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;

import java.util.Locale;

/**
 * Tab 2 — shows the details of the movie selected in Tab 1 (or the first
 * movie by default). Receives data via updateMovieDetails(), which is
 * called by MainActivity through the OnMovieSelectedListener flow.
 */
public class DetailsFragment extends Fragment {

    private static final String STATE_MOVIE = "state_movie";

    private View placeholderGroup;
    private View contentGroup;
    private ImageView backdrop;
    private TextView title;
    private TextView rating;
    private TextView release;
    private TextView overview;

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
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (currentMovie != null) {
            outState.putSerializable(STATE_MOVIE, currentMovie);
        }
    }
}
