package com.example.cinenow;

import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.FirebaseFirestore;

/**
 * Single source of truth for the Firestore paths of the user's data:
 *   users/{uid}/watchlist/{mediaId}
 *   users/{uid}/reviews/{mediaId}
 */
public final class UserLibrary {

    private UserLibrary() {
        // Static utility class — not instantiable.
    }

    public static CollectionReference watchlist(String uid) {
        return FirebaseFirestore.getInstance()
                .collection("users").document(uid).collection("watchlist");
    }

    public static CollectionReference reviews(String uid) {
        return FirebaseFirestore.getInstance()
                .collection("users").document(uid).collection("reviews");
    }
}
