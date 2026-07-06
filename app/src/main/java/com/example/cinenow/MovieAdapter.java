package com.example.cinenow;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Binds Movie objects to the custom poster cards (item_movie.xml)
 * shown in the RecyclerView grid of Tab 1. Supports case-insensitive
 * title filtering for the search feature.
 */
public class MovieAdapter extends RecyclerView.Adapter<MovieAdapter.MovieViewHolder> {

    /** Notifies the fragment when the user taps a movie card. */
    public interface OnMovieClickListener {
        void onMovieClick(Movie movie);
    }

    /** Currently displayed (possibly filtered) movies. */
    private final List<Movie> movies = new ArrayList<>();
    /** Full unfiltered copy of the fetched data. */
    private final List<Movie> moviesFull = new ArrayList<>();

    private final OnMovieClickListener listener;
    private String currentQuery = "";

    public MovieAdapter(OnMovieClickListener listener) {
        this.listener = listener;
    }

    /** Replaces the data set; an active search query is re-applied. */
    public void setMovies(List<Movie> newMovies) {
        moviesFull.clear();
        moviesFull.addAll(newMovies);
        applyFilter();
    }

    /** Appends a page of results to the existing data (infinite scroll). */
    public void appendMovies(List<Movie> newMovies) {
        moviesFull.addAll(newMovies);
        applyFilter();
    }

    /** Shows only movies whose title contains the query (case-insensitive). */
    public void filter(String query) {
        currentQuery = query == null ? "" : query.trim();
        applyFilter();
    }

    /** True while a search query is filtering the list (pagination pauses). */
    public boolean hasActiveQuery() {
        return !currentQuery.isEmpty();
    }

    private void applyFilter() {
        movies.clear();
        if (currentQuery.isEmpty()) {
            movies.addAll(moviesFull);
        } else {
            String q = currentQuery.toLowerCase(Locale.ROOT);
            for (Movie movie : moviesFull) {
                if (movie.getTitle() != null
                        && movie.getTitle().toLowerCase(Locale.ROOT).contains(q)) {
                    movies.add(movie);
                }
            }
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public MovieViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_movie, parent, false);
        return new MovieViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MovieViewHolder holder, int position) {
        Movie movie = movies.get(position);

        holder.title.setText(movie.getTitle());
        holder.rating.setText(String.format(Locale.US, "%.1f", movie.getVoteAverage()));
        holder.year.setText(movie.getReleaseYear());

        Glide.with(holder.poster)
                .load(movie.getPosterUrl())
                .placeholder(R.drawable.poster_placeholder)
                .error(R.drawable.poster_placeholder)
                .centerCrop()
                .into(holder.poster);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onMovieClick(movie);
            }
        });
    }

    @Override
    public int getItemCount() {
        return movies.size();
    }

    static class MovieViewHolder extends RecyclerView.ViewHolder {
        final ImageView poster;
        final TextView title;
        final TextView rating;
        final TextView year;

        MovieViewHolder(@NonNull View itemView) {
            super(itemView);
            poster = itemView.findViewById(R.id.movie_poster);
            title = itemView.findViewById(R.id.movie_title);
            rating = itemView.findViewById(R.id.movie_rating);
            year = itemView.findViewById(R.id.movie_year);
        }
    }
}
