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
import java.io.UnsupportedEncodingException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Tab 1 — fetches movies from the TMDB API with an AsyncTask (course
 * requirement) and shows them in a RecyclerView grid. Three server-side
 * data sources share one pipeline: now_playing ("All" chip), genre
 * discover queries, and full-text search — all with infinite scrolling
 * pagination and pull-to-refresh.
 */
public class MoviesFragment extends Fragment {

    private static final String API_BASE_URL = "https://api.themoviedb.org/3";
    private static final String STATE_GENRE_ID = "state_genre_id";
    private static final String STATE_SEARCH_QUERY = "state_search_query";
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
    /** Active server-side search query, or null when browsing categories. */
    private String currentSearchQuery = null;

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

        // Restore the selected category and search query after a
        // configuration change.
        if (savedInstanceState != null) {
            currentGenre = findGenreById(
                    savedInstanceState.getInt(STATE_GENRE_ID, Genre.ALL_ID));
            currentSearchQuery = savedInstanceState.getString(STATE_SEARCH_QUERY);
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

        // Infinite scrolling: fetch the next page near the bottom. Works for
        // now_playing, genre discover AND search results alike.
        recyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
                if (dy <= 0) {
                    return; // Only react to downward scrolling.
                }
                if (isLoading || currentPage >= totalPages) {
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
        outState.putString(STATE_SEARCH_QUERY, currentSearchQuery);
    }

    private Genre findGenreById(int id) {
        for (Genre genre : Genre.defaultGenres()) {
            if (genre.getId() == id) {
                return genre;
            }
        }
        return Genre.defaultGenres().get(0);
    }

    // ---------------------------------------------------------------
    // Data source switching (genres + server-side search)
    // ---------------------------------------------------------------

    /** Switches category. Tapping a chip also exits search mode. */
    private void onGenreSelected(Genre genre) {
        currentGenre = genre;
        currentSearchQuery = null;
        startFreshLoad();
    }

    /** Runs a server-side search for the given query (page 1). */
    public void submitSearch(String query) {
        String trimmed = query == null ? "" : query.trim();
        if (trimmed.isEmpty()) {
            clearSearch();
            return;
        }
        currentSearchQuery = trimmed;
        startFreshLoad();
    }

    /** Exits search mode and reloads the selected category. Idempotent:
     *  SearchView fires several clear/collapse events, only the first
     *  one triggers a reload. */
    public void clearSearch() {
        if (currentSearchQuery == null || currentSearchQuery.isEmpty()) {
            return;
        }
        currentSearchQuery = null;
        startFreshLoad();
    }

    /** Used by MainActivity to restore the SearchView text after rotation. */
    @Nullable
    public String getActiveSearchQuery() {
        return currentSearchQuery;
    }

    /** Clears the grid, hides the empty state and fetches page 1. */
    private void startFreshLoad() {
        emptyView.setVisibility(View.GONE);
        adapter.setMovies(new ArrayList<>());
        loadMovies();
    }

    // ---------------------------------------------------------------
    // Networking
    // ---------------------------------------------------------------

    /** Builds the endpoint URL for the active data source and given page. */
    private String buildRequestUrl(int page) {
        String url;
        if (currentSearchQuery != null && !currentSearchQuery.isEmpty()) {
            String encoded;
            try {
                // Encode so spaces and special characters can't break the URL.
                encoded = URLEncoder.encode(currentSearchQuery, "UTF-8");
            } catch (UnsupportedEncodingException e) {
                encoded = currentSearchQuery; // Unreachable: UTF-8 always exists.
            }
            url = API_BASE_URL + "/search/movie?api_key=" + BuildConfig.TMDB_API_KEY
                    + "&query=" + encoded;
        } else if (currentGenre.isAll()) {
            url = API_BASE_URL + "/movie/now_playing?api_key=" + BuildConfig.TMDB_API_KEY;
        } else {
            url = API_BASE_URL + "/discover/movie?api_key=" + BuildConfig.TMDB_API_KEY
                    + "&with_genres=" + currentGenre.getId()
                    + "&sort_by=popularity.desc";
        }
        return url + "&page=" + page;
    }

    /** Fresh load (page 1) of the active data source. Called on start, by
     *  the Refresh menu item, by pull-to-refresh, chip taps and searches. */
    public void loadMovies() {
        currentPage = 1;
        new FetchMoviesTask().execute();
    }

    /** Fetches the next page and appends it (infinite scroll). */
    private void loadNextPage() {
        currentPage++;
        new FetchMoviesTask().execute();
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
        // switch, new search or refresh mid-flight cannot cross-wire this
        // request with the current UI state.
        private final int requestPage = currentPage;
        private final int requestGenreId = currentGenre.getId();
        private final String requestQuery = currentSearchQuery;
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

            // A genre switch, new search or refresh started after this
            // request did — its response is stale, so drop it silently.
            if (requestGenreId != currentGenre.getId()
                    || requestPage != currentPage
                    || !Objects.equals(requestQuery, currentSearchQuery)) {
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
                    adapter.setMovies(movies);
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
