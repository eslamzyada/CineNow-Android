package com.example.cinenow;

/**
 * One saved movie or TV show in the user's watchlist, stored in
 * Firestore at users/{uid}/watchlist/{mediaId}.
 * Firestore requires the public empty constructor and getters/setters.
 */
public class WatchlistItem {

    private String mediaId;   // "movie_123" or "tv_456"
    private String title;
    private String posterPath; // full https poster URL
    private long timestamp;

    public WatchlistItem() {
        // Required by Firestore deserialization.
    }

    public WatchlistItem(String mediaId, String title, String posterPath, long timestamp) {
        this.mediaId = mediaId;
        this.title = title;
        this.posterPath = posterPath;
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

    public String getPosterPath() {
        return posterPath;
    }

    public void setPosterPath(String posterPath) {
        this.posterPath = posterPath;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }
}
