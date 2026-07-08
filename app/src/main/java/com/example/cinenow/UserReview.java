package com.example.cinenow;

/**
 * One custom review written by the user, stored in Firestore at
 * users/{uid}/reviews/{mediaId}.
 * Firestore requires the public empty constructor and getters/setters.
 */
public class UserReview {

    private String mediaId;   // "movie_123" or "tv_456"
    private String title;
    private float rating;     // 0..5 stars
    private String reviewText;
    private long timestamp;

    public UserReview() {
        // Required by Firestore deserialization.
    }

    public UserReview(String mediaId, String title, float rating,
                      String reviewText, long timestamp) {
        this.mediaId = mediaId;
        this.title = title;
        this.rating = rating;
        this.reviewText = reviewText;
        this.timestamp = timestamp;
    }

    public String getMediaId() {
        return mediaId;
    }

    public void setMediaId(String mediaId) {
        this.mediaId = mediaId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public float getRating() {
        return rating;
    }

    public void setRating(float rating) {
        this.rating = rating;
    }

    public String getReviewText() {
        return reviewText;
    }

    public void setReviewText(String reviewText) {
        this.reviewText = reviewText;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }
}
