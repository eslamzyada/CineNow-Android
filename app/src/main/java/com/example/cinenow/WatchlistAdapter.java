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

/** Horizontal poster cards for the user's Firestore watchlist. */
public class WatchlistAdapter extends RecyclerView.Adapter<WatchlistAdapter.WatchlistViewHolder> {

    private final List<WatchlistItem> items = new ArrayList<>();

    public void setItems(List<WatchlistItem> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public WatchlistViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_watchlist, parent, false);
        return new WatchlistViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull WatchlistViewHolder holder, int position) {
        WatchlistItem item = items.get(position);
        holder.title.setText(item.getTitle());
        Glide.with(holder.poster)
                .load(item.getPosterPath())
                .placeholder(R.drawable.poster_placeholder)
                .error(R.drawable.poster_placeholder)
                .centerCrop()
                .into(holder.poster);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class WatchlistViewHolder extends RecyclerView.ViewHolder {
        final ImageView poster;
        final TextView title;

        WatchlistViewHolder(@NonNull View itemView) {
            super(itemView);
            poster = itemView.findViewById(R.id.watchlist_poster);
            title = itemView.findViewById(R.id.watchlist_title);
        }
    }
}
