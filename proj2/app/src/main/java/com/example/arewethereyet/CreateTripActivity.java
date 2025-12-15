package com.example.arewethereyet;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FieldValue;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * Activity that allows a logged-in user to create a new trip.
 *
 * This activity:
 * - Generates a random 6-character trip code
 * - Allows the user to enter a trip name
 * - Saves the trip data to Firebase Firestore
 * - Sets the creator as the trip leader and first member
 * - Initializes trip scores and metadata
 *
 * After a successful trip creation, the user is taken to TripMenuActivity.
 */
public class CreateTripActivity extends AppCompatActivity {

    private EditText tripNameEditText;
    private TextView tripCodeTextView;
    private Button createTripButton;
    private FirebaseFirestore db;
    private FirebaseUser currentUser;

    /**
     * Called when the activity is first created.
     * Initializes Firebase, checks login status, generates a trip code,
     * and sets up UI listeners.
     *
     * @param savedInstanceState previously saved state, if any
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_trip);

        db = FirebaseFirestore.getInstance();
        currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            Toast.makeText(this, "You must be logged in", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        tripNameEditText = findViewById(R.id.tripNameEditText);
        tripCodeTextView = findViewById(R.id.tripCodeTextView);
        createTripButton = findViewById(R.id.createTripButton);

        String tripCode = generateTripCode();
        tripCodeTextView.setText("Trip Code: " + tripCode);

        createTripButton.setOnClickListener(v -> createTrip(tripCode));
    }

    /**
     * Generates a random 6-character alphanumeric trip code.
     *
     * @return generated trip code
     */
    private String generateTripCode() {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        StringBuilder code = new StringBuilder();
        Random random = new Random();
        for (int i = 0; i < 6; i++) {
            code.append(chars.charAt(random.nextInt(chars.length())));
        }
        return code.toString();
    }

    /**
     * Creates a new trip in Firestore using the provided trip code.
     * Validates input, retrieves the user's username, and stores
     * all trip-related data.
     *
     * @param tripCode unique identifier for the trip
     */
    private void createTrip(String tripCode) {
        String tripName = tripNameEditText.getText().toString().trim();
        if (tripName.isEmpty()) {
            Toast.makeText(this, "Enter a trip name", Toast.LENGTH_SHORT).show();
            return;
        }

        String userId = currentUser.getUid();
        db.collection("users").document(userId).get()
                .addOnSuccessListener(doc -> {
                    String username = doc.getString("username");
                    if (username == null) username = "Leader";

                    Map<String, Object> tripData = new HashMap<>();
                    tripData.put("tripCode", tripCode);
                    tripData.put("name", tripName);
                    tripData.put("leaderId", userId);
                    tripData.put("leaderName", username);
                    tripData.put("members", FieldValue.arrayUnion(userId));
                    tripData.put("completed", false);
                    tripData.put("timestamp", FieldValue.serverTimestamp());

                    Map<String, Long> tripScores = new HashMap<>();
                    tripScores.put(userId, 0L);
                    tripData.put("tripScores", tripScores);

                    db.collection("trips").document(tripCode)
                            .set(tripData)
                            .addOnSuccessListener(aVoid -> {
                                Toast.makeText(this, "Trip created!", Toast.LENGTH_SHORT).show();
                                openTripMenu(tripCode, tripName);
                            })
                            .addOnFailureListener(e -> {
                                Toast.makeText(this, "Failed to create trip: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                            });

                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Failed to get username: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    /**
     * Opens the TripMenuActivity for the newly created trip.
     *
     * @param tripCode the trip code
     * @param tripName the trip name
     */
    private void openTripMenu(String tripCode, String tripName) {
        Intent intent = new Intent(this, TripMenuActivity.class);
        intent.putExtra("tripCode", tripCode);
        intent.putExtra("tripName", tripName);
        startActivity(intent);
        finish();
    }

}
