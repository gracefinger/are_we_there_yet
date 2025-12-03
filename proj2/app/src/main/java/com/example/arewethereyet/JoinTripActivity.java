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

    private void checkTripExists(String tripCode, TripExistsCallback callback) {
        db.collection("trips").document(tripCode).get()
                .addOnSuccessListener(documentSnapshot -> callback.onCheckComplete(documentSnapshot.exists()))
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error checking trip: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    callback.onCheckComplete(false);
                });
    }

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

    private interface TripExistsCallback {
        void onCheckComplete(boolean exists);
    }
}
