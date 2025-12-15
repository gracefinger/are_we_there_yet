package com.example.arewethereyet;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

public class JoinTripActivity extends AppCompatActivity {

    private EditText tripCodeEditText;
    private Button joinTripButton;
    private FirebaseFirestore db;

    /**
     * Called when the activity is created.
     * Initializes the UI, applies edge-to-edge window insets,
     * and sets up the join trip button listener.
     *
     * @param savedInstanceState previously saved state, if any
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_join_trip);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        tripCodeEditText = findViewById(R.id.tripCodeEditText);
        joinTripButton = findViewById(R.id.joinTripButton);
        db = FirebaseFirestore.getInstance();

        joinTripButton.setOnClickListener(v -> joinTrip());
    }

    /**
     * Handles the logic for joining a trip.
     * Validates the trip code, checks user authentication,
     * verifies that the trip exists, and adds the user to the trip.
     */
    private void joinTrip() {
        String tripCode = tripCodeEditText.getText().toString().trim();
        if (tripCode.isEmpty()) {
            Toast.makeText(this, "Please enter a trip code", Toast.LENGTH_SHORT).show();
            return;
        }

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            Toast.makeText(this, "You must be logged in to join a trip", Toast.LENGTH_SHORT).show();
            return;
        }

        checkTripExists(tripCode, exists -> {
            if (exists) {
                addUserToTrip(tripCode, user.getUid());
                Intent intent = new Intent(JoinTripActivity.this, TripMenuActivity.class);
                intent.putExtra("tripCode", tripCode);
                startActivity(intent);
            } else {
                Toast.makeText(this, "Invalid trip code", Toast.LENGTH_SHORT).show();
            }
        });
    }

    /**
     * Checks whether a trip with the given code exists in Firestore.
     *
     * @param tripCode the trip code to check
     * @param callback callback used to return the result
     */
    private void checkTripExists(String tripCode, TripExistsCallback callback) {
        db.collection("trips").document(tripCode).get()
                .addOnSuccessListener(documentSnapshot -> callback.onCheckComplete(documentSnapshot.exists()))
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error checking trip: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    callback.onCheckComplete(false);
                });
    }

    /**
     * Adds the current user to the specified trip.
     * Updates the trip's member list and initializes the user's trip score,
     * then updates the user's record with the joined trip.
     *
     * @param tripCode the trip code
     * @param userId   the user's unique ID
     */
    private void addUserToTrip(String tripCode, String userId) {
        db.collection("trips").document(tripCode)
                .update("members", FieldValue.arrayUnion(userId),
                        "tripScores." + userId, 0)
                .addOnSuccessListener(aVoid -> {
                    db.collection("users").document(userId)
                            .update("trips", FieldValue.arrayUnion(tripCode))
                            .addOnSuccessListener(aVoid2 -> {
                                Toast.makeText(this, "You have joined the trip!", Toast.LENGTH_SHORT).show();
                                finish();
                            })
                            .addOnFailureListener(e2 ->
                                    Toast.makeText(this, "Joined trip but failed to update your record: " + e2.getMessage(), Toast.LENGTH_LONG).show()
                            );
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Failed to join trip: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                );
    }

    /**
     * Callback interface used to return whether a trip exists.
     */
    private interface TripExistsCallback {
        /**
         * Called when the trip existence check is complete.
         *
         * @param exists true if the trip exists, false otherwise
         */
        void onCheckComplete(boolean exists);
    }
}
