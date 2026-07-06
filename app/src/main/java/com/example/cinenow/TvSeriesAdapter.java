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
 * Binds TvSeries objects to the same poster cards used for movies
 * (item_movie.xml) in the TV grid and TV search results.
 */
public class TvSeriesAdapter extends RecyclerView.Adapter<TvSeriesAdapter.SeriesViewHolder> {

    /** Notifies the fragment when the user taps a series card. */
    public interface OnSeriesClickListener {
        void onSeriesClick(TvSeries series);
    }

    private final List<TvSeries> seriesList = new ArrayList<>();
    private final OnSeriesClickListener listener;

    public TvSeriesAdapter(OnSeriesClickListener listener) {
        this.listener = listener;
    }

    /** Replaces the whole data set (page-1 loads). */
    public void setSeries(List<TvSeries> newSeries) {
        seriesList.clear();
        seriesList.addAll(newSeries);
        notifyDataSetChanged();
    }

    /** Appends a page of results to the bottom (infinite scroll). */
    public void appendSeries(List<TvSeries> newSeries) {
        int start = seriesList.size();
        seriesList.addAll(newSeries);
        notifyItemRangeInserted(start, newSeries.size());
    }

    @NonNull
    @Override
    public SeriesViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_movie, parent, false);
        return new SeriesViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull SeriesViewHolder holder, int position) {
        TvSeries series = seriesList.get(position);

        holder.title.setText(series.getName());
        holder.rating.setText(String.format(Locale.US, "%.1f", series.getVoteAverage()));
        holder.year.setText(series.getFirstAirYear());

        Glide.with(holder.poster)
                .load(series.getPosterUrl())
                .placeholder(R.drawable.poster_placeholder)
                .error(R.drawable.poster_placeholder)
                .centerCrop()
                .into(holder.poster);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onSeriesClick(series);
            }
        });
    }

    @Override
    public int getItemCount() {
        return seriesList.size();
    }

    static class SeriesViewHolder extends RecyclerView.ViewHolder {
        final ImageView poster;
        final TextView title;
        final TextView rating;
        final TextView year;

        SeriesViewHolder(@NonNull View itemView) {
            super(itemView);
            poster = itemView.findViewById(R.id.movie_poster);
            title = itemView.findViewById(R.id.movie_title);
            rating = itemView.findViewById(R.id.movie_rating);
            year = itemView.findViewById(R.id.movie_year);
        }
    }
}
