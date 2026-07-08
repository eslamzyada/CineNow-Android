package com.example.cinenow;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.RatingBar;
import android.widget.Toast;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

/**
 * The "Write a Review" dialog (RatingBar + text field), shared by the
 * movie and TV details screens. Submitting writes a UserReview to
 * users/{uid}/reviews/{mediaId} — one review per media item, so
 * re-reviewing simply updates the previous one.
 */
public final class ReviewDialog {

    private ReviewDialog() {
        // Static utility class — not instantiable.
    }

    public static void show(Context context, String mediaId, String mediaTitle) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            Toast.makeText(context, R.string.review_login_required,
                    Toast.LENGTH_SHORT).show();
            return;
        }

        View view = LayoutInflater.from(context).inflate(R.layout.dialog_review, null);
        RatingBar ratingBar = view.findViewById(R.id.review_rating);
        TextInputEditText input = view.findViewById(R.id.review_text);

        new MaterialAlertDialogBuilder(context)
                .setTitle(context.getString(R.string.review_dialog_title, mediaTitle))
                .setView(view)
                .setPositiveButton(R.string.action_submit, (dialog, which) -> {
                    float rating = ratingBar.getRating();
                    String text = input.getText() == null
                            ? "" : input.getText().toString().trim();

                    UserReview review = new UserReview(
                            mediaId, mediaTitle, rating, text, System.currentTimeMillis());
                    UserLibrary.reviews(user.getUid()).document(mediaId).set(review)
                            .addOnSuccessListener(v -> Toast.makeText(context,
                                    R.string.review_saved, Toast.LENGTH_SHORT).show())
                            .addOnFailureListener(e -> Toast.makeText(context,
                                    R.string.review_failed, Toast.LENGTH_SHORT).show());
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }
}
