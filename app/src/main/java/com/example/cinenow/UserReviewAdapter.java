package com.example.cinenow;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Vertical cards for the user's own Firestore reviews. */
public class UserReviewAdapter extends RecyclerView.Adapter<UserReviewAdapter.UserReviewViewHolder> {

    private final List<UserReview> reviews = new ArrayList<>();

    public void setReviews(List<UserReview> newReviews) {
        reviews.clear();
        reviews.addAll(newReviews);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public UserReviewViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_user_review, parent, false);
        return new UserReviewViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull UserReviewViewHolder holder, int position) {
        UserReview review = reviews.get(position);
        holder.title.setText(review.getTitle());
        holder.rating.setText(String.format(Locale.US, "★ %.1f", review.getRating()));

        String text = review.getReviewText();
        holder.text.setVisibility(text == null || text.isEmpty() ? View.GONE : View.VISIBLE);
        holder.text.setText(text);
    }

    @Override
    public int getItemCount() {
        return reviews.size();
    }

    static class UserReviewViewHolder extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView rating;
        final TextView text;

        UserReviewViewHolder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.user_review_title);
            rating = itemView.findViewById(R.id.user_review_rating);
            text = itemView.findViewById(R.id.user_review_text);
        }
    }
}
