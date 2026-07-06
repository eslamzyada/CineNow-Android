package com.example.cinenow;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

/**
 * Horizontal chip row of genre categories above the movie grid.
 * Tracks the selected chip and notifies the fragment on change.
 */
public class GenreAdapter extends RecyclerView.Adapter<GenreAdapter.GenreViewHolder> {

    public interface OnGenreClickListener {
        void onGenreClick(Genre genre);
    }

    private final List<Genre> genres;
    private final OnGenreClickListener listener;
    private int selectedPosition = 0;

    public GenreAdapter(List<Genre> genres, int selectedGenreId, OnGenreClickListener listener) {
        this.genres = genres;
        this.listener = listener;
        // Restore the selected chip (e.g. after a screen rotation).
        for (int i = 0; i < genres.size(); i++) {
            if (genres.get(i).getId() == selectedGenreId) {
                selectedPosition = i;
                break;
            }
        }
    }

    @NonNull
    @Override
    public GenreViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_genre, parent, false);
        return new GenreViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull GenreViewHolder holder, int position) {
        Genre genre = genres.get(position);
        holder.chip.setText(genre.getName());
        holder.chip.setSelected(position == selectedPosition);

        holder.itemView.setOnClickListener(v -> {
            int clicked = holder.getBindingAdapterPosition();
            if (clicked == RecyclerView.NO_POSITION || clicked == selectedPosition) {
                return; // Already showing this category.
            }
            int previous = selectedPosition;
            selectedPosition = clicked;
            notifyItemChanged(previous);
            notifyItemChanged(clicked);
            listener.onGenreClick(genres.get(clicked));
        });
    }

    @Override
    public int getItemCount() {
        return genres.size();
    }

    static class GenreViewHolder extends RecyclerView.ViewHolder {
        final TextView chip;

        GenreViewHolder(@NonNull View itemView) {
            super(itemView);
            chip = (TextView) itemView;
        }
    }
}
