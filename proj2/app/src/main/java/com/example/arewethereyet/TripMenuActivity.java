package com.example.arewethereyet;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
//import com.google.firebase.firestore.auth.User;

import java.util.ArrayList;
import java.util.List;

import com.example.arewethereyet.User;


public class TripMenuActivity extends AppCompatActivity {

    private TextView tripNameTextView, tripCodeTextView, leaderTextView, driverTextView;
    private Button changeDriverButton, markCompletedButton;
    private RecyclerView membersRecyclerView;
    private Button alphabetGameButton, licensePlateGameButton, iSpyGameButton;
    private Button viewLeaderboardButton;

    private FirebaseFirestore db;
    private String currentUserId;
    private String tripCode;
    private String leaderId;
    private String driverId;

    private List<User> memberList;
    private MembersAdapter membersAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_trip_menu);

        db = FirebaseFirestore.getInstance();
        currentUserId = FirebaseAuth.getInstance().getUid();

        tripCode = getIntent().getStringExtra("tripCode");

        initViews();
        initMembersRecycler();
        setupClickListeners();

        loadTripInfo();
    }

    private void initViews() {
        tripNameTextView = findViewById(R.id.tripNameTextView);
        tripCodeTextView = findViewById(R.id.tripCodeTextView);
        leaderTextView = findViewById(R.id.leaderTextView);
        driverTextView = findViewById(R.id.driverTextView);
        changeDriverButton = findViewById(R.id.changeDriverButton);
        markCompletedButton = findViewById(R.id.markCompletedButton);

        membersRecyclerView = findViewById(R.id.membersRecyclerView);

        alphabetGameButton = findViewById(R.id.alphabetGameButton);
        licensePlateGameButton = findViewById(R.id.licensePlateGameButton);
        iSpyGameButton = findViewById(R.id.iSpyGameButton);
        viewLeaderboardButton = findViewById(R.id.viewLeaderboardButton);
    }

    private void setupClickListeners() {
        changeDriverButton.setOnClickListener(v -> {
            // TODO: Implement ChangeDriverActivity
            Toast.makeText(this, "Change driver clicked", Toast.LENGTH_SHORT).show();
        });

//        alphabetGameButton.setOnClickListener(v -> openGameActivity(AlphabetGameActivity.class));
//          int pointsEarned = calculatePoints(); // your game logic
//          String tripCode = getIntent().getStringExtra("tripCode");
//          String userId = FirebaseAuth.getInstance().getUid();
//
//          TripMenuActivity.updateTripScore(tripCode, userId, pointsEarned);

//        licensePlateGameButton.setOnClickListener(v -> openGameActivity(LicensePlateGameActivity.class));
//        iSpyGameButton.setOnClickListener(v -> openGameActivity(ISpyGameActivity.class));
//        viewLeaderboardButton.setOnClickListener(v -> openGameActivity(LeaderboardActivity.class));

        markCompletedButton.setOnClickListener(v -> {
            if (!currentUserId.equals(leaderId)) {
                Toast.makeText(this, "Only the leader can complete the trip", Toast.LENGTH_SHORT).show();
                return;
            }

            db.collection("trips").document(tripCode)
                    .update("active", false)
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(this, "Trip marked as completed!", Toast.LENGTH_SHORT).show();
                        markCompletedButton.setEnabled(false);
                        markCompletedButton.setAlpha(0.5f);

                        alphabetGameButton.setEnabled(false);
                        licensePlateGameButton.setEnabled(false);
                        iSpyGameButton.setEnabled(false);

                        Intent result = new Intent();
                        result.putExtra("tripCode", tripCode);
                        result.putExtra("completed", true);
                        setResult(RESULT_OK, result);
                        finish();
                    })
                    .addOnFailureListener(e ->
                            Toast.makeText(this, "Failed to mark trip as completed: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                    );
        });

        viewLeaderboardButton.setOnClickListener(v -> {
            Intent intent = new Intent(TripMenuActivity.this, LeaderboardActivity.class);
            intent.putExtra("tripCode", tripCode);
            startActivity(intent);
        });

    }

    private void openGameActivity(Class<?> activityClass) {
        Intent intent = new Intent(this, activityClass);
        intent.putExtra("tripCode", tripCode);
        startActivity(intent);
    }

    private void initMembersRecycler() {
        memberList = new ArrayList<>();
        membersAdapter = new MembersAdapter(memberList);

        LinearLayoutManager layoutManager = new LinearLayoutManager(this, LinearLayoutManager.VERTICAL, false);
        membersRecyclerView.setLayoutManager(layoutManager);
        membersRecyclerView.setAdapter(membersAdapter);
    }

    private void loadTripInfo() {
        db.collection("trips").document(tripCode)
                .get()
                .addOnSuccessListener(doc -> {
                    if (!doc.exists()) return;

                    String tripName = doc.getString("name");
                    leaderId = doc.getString("leaderId");
                    driverId = doc.contains("driverId") ? doc.getString("driverId") : leaderId;

                    tripNameTextView.setText(tripName);
                    tripCodeTextView.setText("Trip Code: " + tripCode);
                    leaderTextView.setText("Leader: " + doc.getString("leaderName"));

                    loadDriverName(driverId);

                    if (!currentUserId.equals(leaderId)) {
//                        changeDriverButton.setEnabled(false);
//                        changeDriverButton.setAlpha(0.4f);
                        changeDriverButton.setBackgroundColor(getResources().getColor(android.R.color.darker_gray));
                        changeDriverButton.setEnabled(false);

                        markCompletedButton.setBackgroundColor(getResources().getColor(android.R.color.darker_gray));
                        markCompletedButton.setEnabled(false);

                    }

                    if (currentUserId.equals(driverId)) {
                        disableGamesForDriver();
                    }

                    List<String> members = (List<String>) doc.get("members");
                    loadMembers(members);
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Failed to load trip info: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                );
    }

    private void loadDriverName(String driverUid) {
        db.collection("users").document(driverUid)
                .get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        String driverName = doc.getString("username");
                        driverTextView.setText("Driver: " + driverName);
                    }
                });
    }

    private void disableGamesForDriver() {
        alphabetGameButton.setEnabled(false);
        licensePlateGameButton.setEnabled(false);
        iSpyGameButton.setEnabled(false);

//        alphabetGameButton.setAlpha(0.3f);
//        licensePlateGameButton.setAlpha(0.3f);
//        iSpyGameButton.setAlpha(0.3f);

        alphabetGameButton.setBackgroundColor(getResources().getColor(android.R.color.darker_gray));
        licensePlateGameButton.setBackgroundColor(getResources().getColor(android.R.color.darker_gray));
        iSpyGameButton.setBackgroundColor(getResources().getColor(android.R.color.darker_gray));

        Toast.makeText(this, "Driver mode: Eyes on the road!", Toast.LENGTH_LONG).show();
    }

    private void loadMembers(List<String> memberIds) {
        memberList.clear();
        List<User> tempList = new ArrayList<>();
        final int totalMembers = memberIds.size();

        android.util.Log.d("TripMenu", "Loading members for trip: " + tripCode);
        android.util.Log.d("TripMenu", "Member IDs: " + memberIds);

        for (String uid : memberIds) {
            db.collection("users").document(uid)
                    .get()
                    .addOnSuccessListener(doc -> {
                        if (doc.exists()) {
                            String name = doc.getString("username");
                            if (name == null || name.isEmpty()) name = uid;
                            tempList.add(new User(uid, name));
                            android.util.Log.d("TripMenu", "Loaded user: " + name + " (uid: " + uid + ")");
                        } else {
                            android.util.Log.d("TripMenu", "User doc does not exist: " + uid);
                        }

                        if (tempList.size() == totalMembers) {
                            android.util.Log.d("TripMenu", "All members loaded. Sorting and updating adapter.");
                            tempList.sort((u1, u2) -> {
                                if (u1.id.equals(currentUserId)) return -1;
                                if (u2.id.equals(currentUserId)) return 1;
                                return u1.name.compareTo(u2.name);
                            });

                            memberList.clear();
                            memberList.addAll(tempList);
                            membersAdapter.notifyDataSetChanged();

                            android.util.Log.d("TripMenu", "Final member list:");
                            for (User u : memberList) {
                                android.util.Log.d("TripMenu", " - " + u.name + " (" + u.id + ")");
                            }
                        }
                    })
                    .addOnFailureListener(e -> {
                        android.util.Log.e("TripMenu", "Failed to load user: " + uid + " Error: " + e.getMessage());
                    });
        }
    }

    public static void updateTripScore(String tripCode, String userId, int pointsEarned) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("trips").document(tripCode)
                .update("tripScores." + userId, FieldValue.increment(pointsEarned))
                .addOnSuccessListener(aVoid ->
                        Log.d("TripMenu", "Score updated for " + userId)
                )
                .addOnFailureListener(e ->
                        Log.e("TripMenu", "Failed to update score: " + e.getMessage())
                );
    }



}
