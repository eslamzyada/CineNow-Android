package com.example.cinenow;

import android.content.Context;
import android.widget.ImageButton;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

/**
 * Drives one bookmark ImageButton as a watchlist toggle. Shared by
 * DetailsFragment (movies) and TvDetailsFragment (TV shows):
 * - bind() points the button at the current media item and looks up
 *   whether it is already saved (to show the filled pink icon);
 * - tapping adds/removes the WatchlistItem at
 *   users/{uid}/watchlist/{mediaId};
 * - logged-out users get a "please log in" toast instead.
 */
public class WatchlistButtonController {

    private final ImageButton button;

    private String mediaId;
    private String title;
    private String posterUrl;
    private boolean inWatchlist;

    public WatchlistButtonController(ImageButton button) {
        this.button = button;
        button.setOnClickListener(v -> toggle());
    }

    /** Points the button at a new media item and refreshes its state. */
    public void bind(String mediaId, String title, String posterUrl) {
        this.mediaId = mediaId;
        this.title = title;
        this.posterUrl = posterUrl;
        this.inWatchlist = false;
        render();

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            return; // Stays in the "not saved" state until they log in.
        }
        final String requestedId = mediaId;
        UserLibrary.watchlist(user.getUid()).document(mediaId).get()
                .addOnSuccessListener(snapshot -> {
                    if (!requestedId.equals(this.mediaId)) {
                        return; // The user switched media mid-flight.
                    }
                    inWatchlist = snapshot.exists();
                    render();
                });
    }

    private void toggle() {
        Context context = button.getContext();
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            Toast.makeText(context, R.string.watchlist_login_required,
                    Toast.LENGTH_SHORT).show();
            return;
        }
        if (mediaId == null) {
            return; // Nothing bound yet.
        }

        final String requestedId = mediaId;
        if (inWatchlist) {
            UserLibrary.watchlist(user.getUid()).document(mediaId).delete()
                    .addOnSuccessListener(v -> {
                        if (!requestedId.equals(mediaId)) {
                            return;
                        }
                        inWatchlist = false;
                        render();
                        Toast.makeText(context, R.string.watchlist_removed,
                                Toast.LENGTH_SHORT).show();
                    })
                    .addOnFailureListener(e -> Toast.makeText(context,
                            R.string.watchlist_failed, Toast.LENGTH_SHORT).show());
        } else {
            WatchlistItem item = new WatchlistItem(
                    mediaId, title, posterUrl, System.currentTimeMillis());
            UserLibrary.watchlist(user.getUid()).document(mediaId).set(item)
                    .addOnSuccessListener(v -> {
                        if (!requestedId.equals(mediaId)) {
                            return;
                        }
                        inWatchlist = true;
                        render();
                        Toast.makeText(context, R.string.watchlist_added,
                                Toast.LENGTH_SHORT).show();
                    })
                    .addOnFailureListener(e -> Toast.makeText(context,
                            R.string.watchlist_failed, Toast.LENGTH_SHORT).show());
        }
    }

    private void render() {
        button.setImageResource(inWatchlist
                ? R.drawable.ic_bookmark_filled
                : R.drawable.ic_bookmark_border);
    }
}
