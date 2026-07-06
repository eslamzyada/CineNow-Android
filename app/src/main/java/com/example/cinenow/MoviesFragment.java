package com.example.cinenow;

import android.content.Context;
import android.os.AsyncTask;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import org.json.JSONException;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Tab 1 — fetches the "Now Playing" movies from the TMDB API with an
 * AsyncTask (course requirement) and shows them in a RecyclerView grid.
 * Supports pull-to-refresh and search filtering (optional extras).
 */
public class MoviesFragment extends Fragment {

    private static final String NOW_PLAYING_URL =
            "https://api.themoviedb.org/3/movie/now_playing?api_key=" + BuildConfig.TMDB_API_KEY;

    private SwipeRefreshLayout swipeRefresh;
    private RecyclerView recyclerView;
    private ProgressBar progressBar;
    private TextView emptyView;
    private MovieAdapter adapter;
    private OnMovieSelectedListener selectionListener;

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (context instanceof OnMovieSelectedListener) {
            selectionListener = (OnMovieSelectedListener) context;
        } else {
            throw new IllegalStateException(
                    context + " must implement OnMovieSelectedListener");
        }
    }

    @Override
    public void onDetach() {
        super.onDetach();
        selectionListener = null;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_movies, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        swipeRefresh = view.findViewById(R.id.movies_swipe_refresh);
        recyclerView = view.findViewById(R.id.movies_recycler);
        progressBar = view.findViewById(R.id.movies_progress);
        emptyView = view.findViewById(R.id.movies_empty);

        adapter = new MovieAdapter(movie -> {
            if (selectionListener != null) {
                selectionListener.onMovieSelected(movie, true);
            }
        });
        recyclerView.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        recyclerView.setAdapter(adapter);

        // Pull-to-refresh, themed with the signature pink spinner.
        swipeRefresh.setColorSchemeResources(R.color.pink);
        swipeRefresh.setProgressBackgroundColorSchemeResource(R.color.card);
        swipeRefresh.setOnRefreshListener(this::loadMovies);

        loadMovies();
    }

    /** Starts (or restarts) the API fetch. Called on start, by the Refresh
     *  menu item, and by the pull-to-refresh gesture. */
    public void loadMovies() {
        new FetchMoviesTask().execute();
    }

    /** Called by MainActivity when the toolbar SearchView text changes. */
    public void filterMovies(String query) {
        if (adapter == null) {
            return;
        }
        adapter.filter(query);
        updateEmptyState();
    }

    private void updateEmptyState() {
        emptyView.setVisibility(adapter.getItemCount() == 0 ? View.VISIBLE : View.GONE);
    }

    /**
     * AsyncTask is required by the assignment. It is deprecated in modern
     * Android, but still fully functional: the network call runs on a
     * background thread and the UI is updated on the main thread.
     */
    @SuppressWarnings("deprecation")
    private class FetchMoviesTask extends AsyncTask<Void, Void, String> {

        @Override
        protected void onPreExecute() {
            // During a pull-to-refresh the SwipeRefreshLayout already shows
            // its own spinner — only use the big loader otherwise, and only
            // blank the list when there is nothing to show yet.
            if (!swipeRefresh.isRefreshing()) {
                progressBar.setVisibility(View.VISIBLE);
                if (adapter.getItemCount() == 0) {
                    recyclerView.setVisibility(View.GONE);
                }
            }
        }

        @Override
        protected String doInBackground(Void... voids) {
            HttpURLConnection connection = null;
            try {
                URL url = new URL(NOW_PLAYING_URL);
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
                return null; // Treated as a fetch failure in onPostExecute.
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

            progressBar.setVisibility(View.GONE);
            swipeRefresh.setRefreshing(false);

            if (json == null) {
                onFetchFailed();
                return;
            }

            try {
                List<Movie> movies = Movie.parseResults(json);
                adapter.setMovies(movies); // Re-applies any active search query.
                recyclerView.setVisibility(View.VISIBLE);
                updateEmptyState();

                // Rubric requirement: Tab 2 defaults to the first item
                // when the user hasn't selected anything yet.
                if (!movies.isEmpty() && selectionListener != null) {
                    selectionListener.onMovieSelected(movies.get(0), false);
                }

                NotificationHelper.showSuccess(requireContext(), movies.size());
            } catch (JSONException e) {
                onFetchFailed();
            }
        }

        private void onFetchFailed() {
            // Keep any previously loaded movies on screen.
            if (adapter.getItemCount() > 0) {
                recyclerView.setVisibility(View.VISIBLE);
            }
            Toast.makeText(requireContext(), R.string.error_loading, Toast.LENGTH_LONG).show();
            NotificationHelper.showError(requireContext());
        }
    }
}
