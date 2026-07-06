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
import androidx.appcompat.widget.SearchView;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButtonToggleGroup;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.List;
import java.util.Objects;

/**
 * Search bottom-navigation tab: server-side search against
 * /search/movie or /search/tv (selected by a MaterialButtonToggleGroup),
 * with the same infinite scrolling pagination as the browse grids.
 * Tapping a result hands it to MainActivity, which opens the matching
 * details tab.
 */
public class SearchFragment extends Fragment implements Refreshable {

    /** Implemented by MainActivity to open a tapped search result. */
    public interface SearchResultListener {
        void openMovieDetails(Movie movie);

        void openTvDetails(TvSeries series);
    }

    private static final String STATE_QUERY = "state_search_query";
    private static final String STATE_TARGET_TV = "state_search_target_tv";
    private static final int PAGINATION_THRESHOLD = 5;

    private SearchResultListener resultListener;
    private SearchView searchInput;
    private RecyclerView resultsRecycler;
    private ProgressBar progressBar;
    private TextView emptyView;
    private MovieAdapter movieAdapter;
    private TvSeriesAdapter tvAdapter;

    /** Active query, or null when nothing has been searched yet. */
    private String currentQuery = null;
    /** false = /search/movie, true = /search/tv. */
    private boolean searchTv = false;

    /** Pagination state. */
    private boolean isLoading = false;
    private int currentPage = 1;
    private int totalPages = Integer.MAX_VALUE;

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (context instanceof SearchResultListener) {
            resultListener = (SearchResultListener) context;
        } else {
            throw new IllegalStateException(
                    context + " must implement SearchFragment.SearchResultListener");
        }
    }

    @Override
    public void onDetach() {
        super.onDetach();
        resultListener = null;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_search, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (savedInstanceState != null) {
            currentQuery = savedInstanceState.getString(STATE_QUERY);
            searchTv = savedInstanceState.getBoolean(STATE_TARGET_TV, false);
        }

        searchInput = view.findViewById(R.id.search_input);
        resultsRecycler = view.findViewById(R.id.search_results);
        progressBar = view.findViewById(R.id.search_progress);
        emptyView = view.findViewById(R.id.search_empty);

        movieAdapter = new MovieAdapter(movie -> {
            if (resultListener != null) {
                resultListener.openMovieDetails(movie);
            }
        });
        tvAdapter = new TvSeriesAdapter(series -> {
            if (resultListener != null) {
                resultListener.openTvDetails(series);
            }
        });
        resultsRecycler.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        resultsRecycler.setAdapter(searchTv ? tvAdapter : movieAdapter);

        // Infinite scrolling for search results.
        resultsRecycler.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
                if (dy <= 0) {
                    return;
                }
                if (isLoading || currentQuery == null || currentPage >= totalPages) {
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
                    currentPage++;
                    new SearchTask().execute();
                }
            }
        });

        // Movies / TV Shows target toggle. Restore the checked button
        // BEFORE attaching the listener so restoration can't re-trigger it.
        MaterialButtonToggleGroup toggle = view.findViewById(R.id.search_toggle);
        toggle.check(searchTv ? R.id.toggle_tv : R.id.toggle_movies);
        toggle.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) {
                return;
            }
            boolean newTarget = checkedId == R.id.toggle_tv;
            if (newTarget == searchTv) {
                return;
            }
            searchTv = newTarget;
            if (currentQuery != null) {
                startFreshSearch(); // Re-run the query against the new target.
            }
        });

        // Restore the query text BEFORE attaching the listener.
        if (currentQuery != null) {
            searchInput.setQuery(currentQuery, false);
            searchInput.clearFocus();
        }
        searchInput.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                String trimmed = query == null ? "" : query.trim();
                if (trimmed.isEmpty()) {
                    return true;
                }
                currentQuery = trimmed;
                startFreshSearch();
                searchInput.clearFocus(); // Hide the keyboard.
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                // Clearing the text resets to the initial prompt state.
                if ((newText == null || newText.trim().isEmpty()) && currentQuery != null) {
                    currentQuery = null;
                    movieAdapter.setMovies(new java.util.ArrayList<>());
                    tvAdapter.setSeries(new java.util.ArrayList<>());
                    emptyView.setText(R.string.search_prompt);
                    emptyView.setVisibility(View.VISIBLE);
                }
                return true;
            }
        });

        // After a rotation with an active query, refetch the results.
        if (currentQuery != null) {
            startFreshSearch();
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_QUERY, currentQuery);
        outState.putBoolean(STATE_TARGET_TV, searchTv);
    }

    /** Refresh menu item: re-run the active search, if any. */
    @Override
    public void refreshContent() {
        if (currentQuery != null) {
            startFreshSearch();
        }
    }

    /** Clears the grid and fetches page 1 for the active query + target. */
    private void startFreshSearch() {
        currentPage = 1;
        emptyView.setVisibility(View.GONE);
        movieAdapter.setMovies(new java.util.ArrayList<>());
        tvAdapter.setSeries(new java.util.ArrayList<>());
        resultsRecycler.setAdapter(searchTv ? tvAdapter : movieAdapter);
        new SearchTask().execute();
    }

    private String buildRequestUrl(int page) {
        String encoded;
        try {
            encoded = URLEncoder.encode(currentQuery, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            encoded = currentQuery; // Unreachable: UTF-8 always exists.
        }
        String endpoint = searchTv ? "/search/tv" : "/search/movie";
        return Api.BASE_URL + endpoint + "?api_key=" + BuildConfig.TMDB_API_KEY
                + "&query=" + encoded + "&page=" + page;
    }

    @SuppressWarnings("deprecation")
    private class SearchTask extends AsyncTask<Void, Void, String> {

        // Snapshots so target/query changes mid-flight drop stale responses.
        private final int requestPage = currentPage;
        private final boolean requestTv = searchTv;
        private final String requestQuery = currentQuery;
        private final String requestUrl = buildRequestUrl(currentPage);

        @Override
        protected void onPreExecute() {
            isLoading = true;
            if (requestPage == 1) {
                progressBar.setVisibility(View.VISIBLE);
            }
        }

        @Override
        protected String doInBackground(Void... voids) {
            return Api.get(requestUrl);
        }

        @Override
        protected void onPostExecute(String json) {
            if (!isAdded()) {
                return;
            }

            isLoading = false;
            progressBar.setVisibility(View.GONE);

            if (requestTv != searchTv
                    || requestPage != currentPage
                    || !Objects.equals(requestQuery, currentQuery)) {
                return; // Stale response.
            }

            if (json == null) {
                onSearchFailed();
                return;
            }

            try {
                totalPages = new JSONObject(json).optInt("total_pages", Integer.MAX_VALUE);

                int resultCount;
                if (requestTv) {
                    List<TvSeries> shows = TvSeries.parseResults(json);
                    if (requestPage == 1) {
                        tvAdapter.setSeries(shows);
                    } else {
                        tvAdapter.appendSeries(shows);
                    }
                    resultCount = tvAdapter.getItemCount();
                } else {
                    List<Movie> movies = Movie.parseResults(json);
                    if (requestPage == 1) {
                        movieAdapter.setMovies(movies);
                    } else {
                        movieAdapter.appendMovies(movies);
                    }
                    resultCount = movieAdapter.getItemCount();
                }

                if (resultCount == 0) {
                    emptyView.setText(R.string.empty_results);
                    emptyView.setVisibility(View.VISIBLE);
                } else {
                    emptyView.setVisibility(View.GONE);
                }
            } catch (JSONException e) {
                onSearchFailed();
            }
        }

        private void onSearchFailed() {
            if (requestPage > 1) {
                currentPage = requestPage - 1; // Retry this page on next scroll.
                Toast.makeText(requireContext(), R.string.error_loading_more,
                        Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(requireContext(), R.string.error_loading,
                        Toast.LENGTH_LONG).show();
            }
        }
    }
}
