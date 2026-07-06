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

/** Vertical list of episode cards for the selected season in TV details. */
public class EpisodeAdapter extends RecyclerView.Adapter<EpisodeAdapter.EpisodeViewHolder> {

    private final List<Episode> episodes = new ArrayList<>();

    public void setEpisodes(List<Episode> newEpisodes) {
        episodes.clear();
        episodes.addAll(newEpisodes);
        notifyDataSetChanged();
    }

    public void clear() {
        episodes.clear();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public EpisodeViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_episode, parent, false);
        return new EpisodeViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull EpisodeViewHolder holder, int position) {
        Episode episode = episodes.get(position);

        holder.title.setText(String.format(Locale.US, "%d. %s",
                episode.getEpisodeNumber(), episode.getName()));

        String airDate = episode.getAirDate();
        String meta = String.format(Locale.US, "★ %.1f", episode.getVoteAverage());
        if (airDate != null && !airDate.isEmpty()) {
            meta = airDate + "  ·  " + meta;
        }
        holder.meta.setText(meta);

        String overview = episode.getOverview();
        holder.overview.setText(overview == null || overview.isEmpty()
                ? holder.itemView.getContext().getString(R.string.details_no_overview)
                : overview);

        Glide.with(holder.still)
                .load(episode.getStillUrl())
                .placeholder(R.drawable.poster_placeholder)
                .error(R.drawable.poster_placeholder)
                .centerCrop()
                .into(holder.still);
    }

    @Override
    public int getItemCount() {
        return episodes.size();
    }

    static class EpisodeViewHolder extends RecyclerView.ViewHolder {
        final ImageView still;
        final TextView title;
        final TextView meta;
        final TextView overview;

        EpisodeViewHolder(@NonNull View itemView) {
            super(itemView);
            still = itemView.findViewById(R.id.episode_still);
            title = itemView.findViewById(R.id.episode_title);
            meta = itemView.findViewById(R.id.episode_meta);
            overview = itemView.findViewById(R.id.episode_overview);
        }
    }
}
