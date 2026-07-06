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
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Tab 1 — fetches movies from the TMDB API with an AsyncTask (course
 * requirement) and shows them in a RecyclerView grid. Features: genre
 * category chips, infinite scrolling (pagination), pull-to-refresh and
 * search filtering.
 */
public class MoviesFragment extends Fragment {

    private static final String API_BASE_URL = "https://api.themoviedb.org/3";
    private static final String STATE_GENRE_ID = "state_genre_id";
    /** Trigger the next page when within this many items of the bottom. */
    private static final int PAGINATION_THRESHOLD = 5;

    private SwipeRefreshLayout swipeRefresh;
    private RecyclerView recyclerView;
    private ProgressBar progressBar;
    private TextView emptyView;
    private MovieAdapter adapter;
    private OnMovieSelectedListener selectionListener;

    /** Currently selected category. The first entry ("All") = now_playing. */
    private Genre currentGenre = Genre.defaultGenres().get(0);

    /** Pagination state. */
    private boolean isLoading = false;
    private int currentPage = 1;
    private int totalPages = Integer.MAX_VALUE;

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

        // Restore the selected category after a configuration change.
        if (savedInstanceState != null) {
            currentGenre = findGenreById(
                    savedInstanceState.getInt(STATE_GENRE_ID, Genre.ALL_ID));
        }

        swipeRefresh = view.findViewById(R.id.movies_swipe_refresh);
        recyclerView = view.findViewById(R.id.movies_recycler);
        progressBar = view.findViewById(R.id.movies_progress);
        emptyView = view.findViewById(R.id.movies_empty);

        // Genre chip row (horizontal), with the restored chip pre-selected.
        RecyclerView genresRecycler = view.findViewById(R.id.genres_recycler);
        genresRecycler.setLayoutManager(new LinearLayoutManager(
                requireContext(), LinearLayoutManager.HORIZONTAL, false));
        genresRecycler.setAdapter(new GenreAdapter(
                Genre.defaultGenres(), currentGenre.getId(), this::onGenreSelected));

        adapter = new MovieAdapter(movie -> {
            if (selectionListener != null) {
                selectionListener.onMovieSelected(movie, true);
            }
        });
        recyclerView.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        recyclerView.setAdapter(adapter);

        // Infinite scrolling: fetch the next page near the bottom.
        recyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
                if (dy <= 0) {
                    return; // Only react to downward scrolling.
                }
                // Paused while a request is running, while a search query is
                // filtering the list, or when TMDB has no more pages.
                if (isLoading || adapter.hasActiveQuery() || currentPage >= totalPages) {
                    return;
                }
                GridLayoutManager layoutManager = (GridLayoutManager) rv.getLayoutManager();
                if (layoutManager == null) {
                    return;
                }
                int visibleCount = layoutManager.getChildCount();
                int totalCount = layoutManager.getItemCount();
                int firstVisible = layoutManager.findFirstVisibleItemPosition();
                if (totalCount > 0
                        && visibleCount + firstVisible >= totalCount - PAGINATION_THRESHOLD) {
                    loadNextPage();
                }
            }
        });

        // Pull-to-refresh, themed with the signature pink spinner.
        swipeRefresh.setColorSchemeResources(R.color.pink);
        swipeRefresh.setProgressBackgroundColorSchemeResource(R.color.card);
        swipeRefresh.setOnRefreshListener(this::loadMovies);

        loadMovies();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_GENRE_ID, currentGenre.getId());
    }

    private Genre findGenreById(int id) {
        for (Genre genre : Genre.defaultGenres()) {
            if (genre.getId() == id) {
                return genre;
            }
        }
        return Genre.defaultGenres().get(0);
    }

    /** Switches category: clears the grid, shows the loader, refetches. */
    private void onGenreSelected(Genre genre) {
        currentGenre = genre;
        emptyView.setVisibility(View.GONE);
        adapter.setMovies(new ArrayList<>());
        loadMovies();
    }

    /** Builds the endpoint URL for the selected category and given page. */
    private String buildRequestUrl(int page) {
        String url;
        if (currentGenre.isAll()) {
            url = API_BASE_URL + "/movie/now_playing?api_key=" + BuildConfig.TMDB_API_KEY;
        } else {
            url = API_BASE_URL + "/discover/movie?api_key=" + BuildConfig.TMDB_API_KEY
                    + "&with_genres=" + currentGenre.getId()
                    + "&sort_by=popularity.desc";
        }
        return url + "&page=" + page;
    }

    /** Fresh load (page 1) of the active category. Called on start, by the
     *  Refresh menu item, by pull-to-refresh, and on genre chip taps. */
    public void loadMovies() {
        currentPage = 1;
        new FetchMoviesTask().execute();
    }

    /** Fetches the next page and appends it (infinite scroll). */
    private void loadNextPage() {
        currentPage++;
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

        // Snapshots taken on the main thread at creation time, so a genre
        // switch or refresh mid-flight cannot cross-wire this request.
        private final int requestPage = currentPage;
        private final int requestGenreId = currentGenre.getId();
        private final String requestUrl = buildRequestUrl(currentPage);

        @Override
        protected void onPreExecute() {
            isLoading = true;
            // Page 1: show the big loader (unless the pull-to-refresh spinner
            // is already visible) and blank the list only when it is empty.
            // Page 2+: no loader — new posters simply appear at the bottom.
            if (requestPage == 1 && !swipeRefresh.isRefreshing()) {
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
                URL url = new URL(requestUrl);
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

            isLoading = false;
            progressBar.setVisibility(View.GONE);
            swipeRefresh.setRefreshing(false);

            // A genre switch or refresh started after this request did —
            // its response is stale, so drop it silently.
            if (requestGenreId != currentGenre.getId() || requestPage != currentPage) {
                return;
            }

            if (json == null) {
                onFetchFailed();
                return;
            }

            try {
                List<Movie> movies = Movie.parseResults(json);
                totalPages = new JSONObject(json).optInt("total_pages", Integer.MAX_VALUE);

                if (requestPage == 1) {
                    adapter.setMovies(movies); // Re-applies any active search query.
                } else {
                    adapter.appendMovies(movies); // Seamless infinite scroll.
                }
                recyclerView.setVisibility(View.VISIBLE);
                updateEmptyState();

                if (requestPage == 1) {
                    // Rubric requirement: Tab 2 defaults to the first item
                    // when the user hasn't selected anything yet.
                    if (!movies.isEmpty() && selectionListener != null) {
                        selectionListener.onMovieSelected(movies.get(0), false);
                    }
                    NotificationHelper.showSuccess(requireContext(), movies.size());
                }
            } catch (JSONException e) {
                onFetchFailed();
            }
        }

        private void onFetchFailed() {
            // Keep any previously loaded movies on screen.
            if (adapter.getItemCount() > 0) {
                recyclerView.setVisibility(View.VISIBLE);
            }
            if (requestPage > 1) {
                // Roll back so the next scroll retries the same page; no
                // notification spam for background pagination failures.
                currentPage = requestPage - 1;
                Toast.makeText(requireContext(), R.string.error_loading_more,
                        Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(requireContext(), R.string.error_loading,
                        Toast.LENGTH_LONG).show();
                NotificationHelper.showError(requireContext());
            }
        }
    }
}
