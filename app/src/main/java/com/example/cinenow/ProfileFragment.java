package com.example.cinenow;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.List;

/**
 * Profile bottom-navigation tab. Firebase email/password authentication
 * with two UI states, plus the user's personal library read live from
 * Cloud Firestore: the watchlist and custom reviews update in real time
 * through snapshot listeners (attached on login, detached on sign-out
 * and in onDestroyView to avoid leaks).
 */
public class ProfileFragment extends Fragment {

    private FirebaseAuth auth;

    private View loggedOutGroup;
    private View loggedInGroup;
    private TextInputEditText emailInput;
    private TextInputEditText passwordInput;
    private MaterialButton loginButton;
    private TextView registerText;
    private TextView userEmail;
    private TextView watchlistEmpty;
    private TextView reviewsEmpty;
    private WatchlistAdapter watchlistAdapter;
    private UserReviewAdapter reviewAdapter;

    /** Live Firestore listeners — must be removed when not needed. */
    private ListenerRegistration watchlistRegistration;
    private ListenerRegistration reviewsRegistration;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        auth = FirebaseAuth.getInstance();

        loggedOutGroup = view.findViewById(R.id.profile_logged_out);
        loggedInGroup = view.findViewById(R.id.profile_logged_in);
        emailInput = view.findViewById(R.id.profile_email);
        passwordInput = view.findViewById(R.id.profile_password);
        loginButton = view.findViewById(R.id.profile_login);
        registerText = view.findViewById(R.id.profile_register);
        userEmail = view.findViewById(R.id.profile_user_email);
        watchlistEmpty = view.findViewById(R.id.profile_watchlist_empty);
        reviewsEmpty = view.findViewById(R.id.profile_reviews_empty);

        // Watchlist: horizontal poster cards.
        RecyclerView watchlistRecycler = view.findViewById(R.id.profile_watchlist);
        watchlistRecycler.setLayoutManager(new LinearLayoutManager(
                requireContext(), LinearLayoutManager.HORIZONTAL, false));
        watchlistAdapter = new WatchlistAdapter();
        watchlistRecycler.setAdapter(watchlistAdapter);

        // Reviews: vertical cards inside the ScrollView.
        RecyclerView reviewsRecycler = view.findViewById(R.id.profile_reviews);
        reviewsRecycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        reviewsRecycler.setNestedScrollingEnabled(false);
        reviewAdapter = new UserReviewAdapter();
        reviewsRecycler.setAdapter(reviewAdapter);

        loginButton.setOnClickListener(v -> attemptAuth(true));
        registerText.setOnClickListener(v -> attemptAuth(false));

        view.findViewById(R.id.profile_sign_out).setOnClickListener(v -> {
            auth.signOut();
            updateUiForCurrentUser();
        });

        // Firebase persists the session, so a returning user goes
        // straight to State 2 even after the app was killed.
        updateUiForCurrentUser();
    }

    @Override
    public void onDestroyView() {
        // Crucial: stop listening when the view goes away, otherwise the
        // Firestore listeners would leak and touch destroyed views.
        detachListeners();
        super.onDestroyView();
    }

    /** Shows State 1 (login form) or State 2 (profile) based on auth. */
    private void updateUiForCurrentUser() {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            detachListeners();
            loggedInGroup.setVisibility(View.GONE);
            loggedOutGroup.setVisibility(View.VISIBLE);
        } else {
            userEmail.setText(user.getEmail());
            loggedOutGroup.setVisibility(View.GONE);
            loggedInGroup.setVisibility(View.VISIBLE);
            attachListeners(user.getUid());
        }
    }

    // ---------------------------------------------------------------
    // Real-time Firestore reads
    // ---------------------------------------------------------------

    /** Streams users/{uid}/watchlist and /reviews, newest first. */
    private void attachListeners(String uid) {
        detachListeners(); // Never stack duplicate listeners.

        watchlistRegistration = UserLibrary.watchlist(uid)
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null || snapshot == null || getView() == null) {
                        return;
                    }
                    List<WatchlistItem> items = snapshot.toObjects(WatchlistItem.class);
                    watchlistAdapter.setItems(items);
                    watchlistEmpty.setVisibility(
                            items.isEmpty() ? View.VISIBLE : View.GONE);
                });

        reviewsRegistration = UserLibrary.reviews(uid)
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null || snapshot == null || getView() == null) {
                        return;
                    }
                    List<UserReview> reviews = snapshot.toObjects(UserReview.class);
                    reviewAdapter.setReviews(reviews);
                    reviewsEmpty.setVisibility(
                            reviews.isEmpty() ? View.VISIBLE : View.GONE);
                });
    }

    private void detachListeners() {
        if (watchlistRegistration != null) {
            watchlistRegistration.remove();
            watchlistRegistration = null;
        }
        if (reviewsRegistration != null) {
            reviewsRegistration.remove();
            reviewsRegistration = null;
        }
    }

    // ---------------------------------------------------------------
    // Authentication
    // ---------------------------------------------------------------

    /**
     * Runs Firebase sign-in (login=true) or account creation (login=false)
     * with the form contents. Inputs are disabled while in flight.
     */
    private void attemptAuth(boolean login) {
        String email = textOf(emailInput);
        String password = textOf(passwordInput);
        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(requireContext(), R.string.auth_fill_fields,
                    Toast.LENGTH_SHORT).show();
            return;
        }

        setFormEnabled(false);
        (login
                ? auth.signInWithEmailAndPassword(email, password)
                : auth.createUserWithEmailAndPassword(email, password))
                .addOnCompleteListener(task -> {
                    if (!isAdded()) {
                        return; // Fragment gone — don't touch its views.
                    }
                    setFormEnabled(true);
                    if (task.isSuccessful()) {
                        passwordInput.setText("");
                        updateUiForCurrentUser();
                    } else {
                        // Surface Firebase's reason (weak password, no
                        // account, bad credentials, ...) when available.
                        String message = task.getException() != null
                                && task.getException().getLocalizedMessage() != null
                                ? task.getException().getLocalizedMessage()
                                : getString(R.string.auth_failed);
                        Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void setFormEnabled(boolean enabled) {
        loginButton.setEnabled(enabled);
        registerText.setEnabled(enabled);
        emailInput.setEnabled(enabled);
        passwordInput.setEnabled(enabled);
    }

    private String textOf(TextInputEditText field) {
        return field.getText() == null ? "" : field.getText().toString().trim();
    }
}
