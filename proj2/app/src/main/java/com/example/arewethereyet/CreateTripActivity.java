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

public class CreateTripActivity extends AppCompatActivity {

    private EditText tripNameEditText;
    private TextView tripCodeTextView;
    private Button createTripButton;
    private FirebaseFirestore db;
    private FirebaseUser currentUser;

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

    private String generateTripCode() {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        StringBuilder code = new StringBuilder();
        Random random = new Random();
        for (int i = 0; i < 6; i++) {
            code.append(chars.charAt(random.nextInt(chars.length())));
        }
        return code.toString();
    }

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

//    private void openTripMenu(String tripCode, String tripName) {
//        // TODO: start TripMenuActivity and pass tripCode/tripName
//        Toast.makeText(this, "Open trip menu for " + tripName, Toast.LENGTH_SHORT).show();
//    }

    private void openTripMenu(String tripCode, String tripName) {
        Intent intent = new Intent(this, TripMenuActivity.class);
        intent.putExtra("tripCode", tripCode);
        intent.putExtra("tripName", tripName);
        startActivity(intent);
        finish();
    }

}
