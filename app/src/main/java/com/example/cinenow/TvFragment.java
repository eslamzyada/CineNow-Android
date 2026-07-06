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

import java.util.ArrayList;
import java.util.List;

/**
 * TV Tab 1 — mirrors MoviesFragment for TV series: genre chips on top,
 * a poster grid with infinite scrolling, pull-to-refresh, and the same
 * AsyncTask + stale-response-guard architecture. Reuses the
 * fragment_movies.xml layout (identical structure).
 */
public class TvFragment extends Fragment {

    private static final String STATE_GENRE_ID = "state_tv_genre_id";
    private static final int PAGINATION_THRESHOLD = 5;

    private SwipeRefreshLayout swipeRefresh;
    private RecyclerView recyclerView;
    private ProgressBar progressBar;
    private TextView emptyView;
    private TvSeriesAdapter adapter;
    private OnSeriesSelectedListener selectionListener;

    /** Currently selected TV category ("All" = popular discover). */
    private Genre currentGenre = Genre.tvGenres().get(0);

    /** Pagination state. */
    private boolean isLoading = false;
    private int currentPage = 1;
    private int totalPages = Integer.MAX_VALUE;

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (getParentFragment() instanceof OnSeriesSelectedListener) {
            selectionListener = (OnSeriesSelectedListener) getParentFragment();
        } else if (context instanceof OnSeriesSelectedListener) {
            selectionListener = (OnSeriesSelectedListener) context;
        } else {
            throw new IllegalStateException(
                    "Host of TvFragment must implement OnSeriesSelectedListener");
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

        if (savedInstanceState != null) {
            currentGenre = findGenreById(
                    savedInstanceState.getInt(STATE_GENRE_ID, Genre.ALL_ID));
        }

        swipeRefresh = view.findViewById(R.id.movies_swipe_refresh);
        recyclerView = view.findViewById(R.id.movies_recycler);
        progressBar = view.findViewById(R.id.movies_progress);
        emptyView = view.findViewById(R.id.movies_empty);

        RecyclerView genresRecycler = view.findViewById(R.id.genres_recycler);
        genresRecycler.setLayoutManager(new LinearLayoutManager(
                requireContext(), LinearLayoutManager.HORIZONTAL, false));
        genresRecycler.setAdapter(new GenreAdapter(
                Genre.tvGenres(), currentGenre.getId(), this::onGenreSelected));

        adapter = new TvSeriesAdapter(series -> {
            if (selectionListener != null) {
                selectionListener.onSeriesSelected(series, true);
            }
        });
        recyclerView.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        recyclerView.setAdapter(adapter);

        recyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
                if (dy <= 0) {
                    return;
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

        swipeRefresh.setColorSchemeResources(R.color.pink);
        swipeRefresh.setProgressBackgroundColorSchemeResource(R.color.card);
        swipeRefresh.setOnRefreshListener(this::loadShows);

        loadShows();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_GENRE_ID, currentGenre.getId());
    }

    private Genre findGenreById(int id) {
        for (Genre genre : Genre.tvGenres()) {
            if (genre.getId() == id) {
                return genre;
            }
        }
        return Genre.tvGenres().get(0);
    }

    private void onGenreSelected(Genre genre) {
        currentGenre = genre;
        emptyView.setVisibility(View.GONE);
        adapter.setSeries(new ArrayList<>());
        loadShows();
    }

    /** Builds the discover URL for the selected TV category and page. */
    private String buildRequestUrl(int page) {
        String url = Api.BASE_URL + "/discover/tv?api_key=" + BuildConfig.TMDB_API_KEY
                + "&sort_by=popularity.desc";
        if (!currentGenre.isAll()) {
            url += "&with_genres=" + currentGenre.getId();
        }
        return url + "&page=" + page;
    }

    /** Fresh load (page 1) of the active TV category. */
    public void loadShows() {
        currentPage = 1;
        new FetchShowsTask().execute();
    }

    private void loadNextPage() {
        currentPage++;
        new FetchShowsTask().execute();
    }

    private void updateEmptyState() {
        emptyView.setVisibility(adapter.getItemCount() == 0 ? View.VISIBLE : View.GONE);
    }

    @SuppressWarnings("deprecation")
    private class FetchShowsTask extends AsyncTask<Void, Void, String> {

        private final int requestPage = currentPage;
        private final int requestGenreId = currentGenre.getId();
        private final String requestUrl = buildRequestUrl(currentPage);

        @Override
        protected void onPreExecute() {
            isLoading = true;
            if (requestPage == 1 && !swipeRefresh.isRefreshing()) {
                progressBar.setVisibility(View.VISIBLE);
                if (adapter.getItemCount() == 0) {
                    recyclerView.setVisibility(View.GONE);
                }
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
            swipeRefresh.setRefreshing(false);

            if (requestGenreId != currentGenre.getId() || requestPage != currentPage) {
                return; // Stale response.
            }

            if (json == null) {
                onFetchFailed();
                return;
            }

            try {
                List<TvSeries> shows = TvSeries.parseResults(json);
                totalPages = new JSONObject(json).optInt("total_pages", Integer.MAX_VALUE);

                if (requestPage == 1) {
                    adapter.setSeries(shows);
                } else {
                    adapter.appendSeries(shows);
                }
                recyclerView.setVisibility(View.VISIBLE);
                updateEmptyState();

                if (requestPage == 1) {
                    // Default-to-first-item rule, same as the movie tab.
                    if (!shows.isEmpty() && selectionListener != null) {
                        selectionListener.onSeriesSelected(shows.get(0), false);
                    }
                    NotificationHelper.showTvSuccess(requireContext(), shows.size());
                }
            } catch (JSONException e) {
                onFetchFailed();
            }
        }

        private void onFetchFailed() {
            if (adapter.getItemCount() > 0) {
                recyclerView.setVisibility(View.VISIBLE);
            }
            if (requestPage > 1) {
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
