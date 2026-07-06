package com.example.cinenow;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.List;

/**
 * Horizontal row of season cards in the TV details screen. The selected
 * season is highlighted with a pink stroke; tapping a card loads that
 * season's episodes.
 */
public class SeasonAdapter extends RecyclerView.Adapter<SeasonAdapter.SeasonViewHolder> {

    public interface OnSeasonClickListener {
        void onSeasonClick(Season season);
    }

    private final List<Season> seasons = new ArrayList<>();
    private final OnSeasonClickListener listener;
    private int selectedPosition = 0;

    public SeasonAdapter(OnSeasonClickListener listener) {
        this.listener = listener;
    }

    /** Replaces the seasons and pre-selects the given index. */
    public void setSeasons(List<Season> newSeasons, int selectedIndex) {
        seasons.clear();
        seasons.addAll(newSeasons);
        selectedPosition = Math.max(0, Math.min(selectedIndex, seasons.size() - 1));
        notifyDataSetChanged();
    }

    public void clear() {
        seasons.clear();
        selectedPosition = 0;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public SeasonViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_season, parent, false);
        return new SeasonViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull SeasonViewHolder holder, int position) {
        Season season = seasons.get(position);

        holder.name.setText(season.getName());
        holder.episodes.setText(holder.itemView.getContext().getString(
                R.string.season_episode_count, season.getEpisodeCount()));

        Glide.with(holder.poster)
                .load(season.getPosterUrl())
                .placeholder(R.drawable.poster_placeholder)
                .error(R.drawable.poster_placeholder)
                .centerCrop()
                .into(holder.poster);

        // Highlight the selected season with a pink stroke.
        boolean selected = position == selectedPosition;
        float density = holder.itemView.getResources().getDisplayMetrics().density;
        holder.card.setStrokeWidth(selected ? (int) (2 * density) : 0);
        holder.card.setStrokeColor(ContextCompat.getColor(
                holder.itemView.getContext(), R.color.pink));

        holder.itemView.setOnClickListener(v -> {
            int clicked = holder.getBindingAdapterPosition();
            if (clicked == RecyclerView.NO_POSITION || clicked == selectedPosition) {
                return; // Already showing this season.
            }
            int previous = selectedPosition;
            selectedPosition = clicked;
            notifyItemChanged(previous);
            notifyItemChanged(clicked);
            listener.onSeasonClick(seasons.get(clicked));
        });
    }

    @Override
    public int getItemCount() {
        return seasons.size();
    }

    static class SeasonViewHolder extends RecyclerView.ViewHolder {
        final MaterialCardView card;
        final ImageView poster;
        final TextView name;
        final TextView episodes;

        SeasonViewHolder(@NonNull View itemView) {
            super(itemView);
            card = (MaterialCardView) itemView;
            poster = itemView.findViewById(R.id.season_poster);
            name = itemView.findViewById(R.id.season_name);
            episodes = itemView.findViewById(R.id.season_episodes);
        }
    }
}
