package com.example.arewethereyet;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class TripMenuActivity extends AppCompatActivity {

    private TextView tripNameTextView, tripCodeTextView, leaderTextView, driverTextView;
    private Button changeDriverButton, endTripButton;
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

    private ListenerRegistration gameStateListener;
    private boolean isAlphabetGameLaunched = false;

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
        setupGameStateListener();
    }

    private void initViews() {
        tripNameTextView = findViewById(R.id.tripNameTextView);
        tripCodeTextView = findViewById(R.id.tripCodeTextView);
        leaderTextView = findViewById(R.id.leaderTextView);
        driverTextView = findViewById(R.id.driverTextView);
        changeDriverButton = findViewById(R.id.changeDriverButton);
        endTripButton = findViewById(R.id.endTripButton);

        membersRecyclerView = findViewById(R.id.membersRecyclerView);

        alphabetGameButton = findViewById(R.id.alphabetGameButton);
        licensePlateGameButton = findViewById(R.id.licensePlateGameButton);
        iSpyGameButton = findViewById(R.id.iSpyGameButton);
        viewLeaderboardButton = findViewById(R.id.viewLeaderboardButton);
    }

    private void setupClickListeners() {
        changeDriverButton.setOnClickListener(v -> {
            if (!currentUserId.equals(leaderId)) {
                Toast.makeText(this, "Only the leader can change drivers", Toast.LENGTH_SHORT).show();
                return;
            }
            showChangeDriverDialog();
        });

        endTripButton.setOnClickListener(v -> {
            if (!currentUserId.equals(leaderId)) {
                Toast.makeText(this, "Only the leader can complete the trip", Toast.LENGTH_SHORT).show();
                return;
            }

            db.collection("trips").document(tripCode)
                    .update("active", false)
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(this, "Trip ended!", Toast.LENGTH_SHORT).show();
                        endTripButton.setEnabled(false);
                        endTripButton.setAlpha(0.5f);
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

        alphabetGameButton.setOnClickListener(v -> {
            // Reference the shared alphabet game state for this trip
            DocumentReference gameStateRef = db.collection("trips").document(tripCode)
                    .collection("alphabetGame").document("state");

            gameStateRef.get().addOnSuccessListener(snapshot -> {
                if (!snapshot.exists()) {
                    // First player starts the game - generate a valid random letter
                    Random random = new Random();
                    char initialLetter = (char) ('A' + random.nextInt(26));

                    Map<String, Object> state = new HashMap<>();
                    state.put("letter", String.valueOf(initialLetter));
                    state.put("round", 1); // Start at round 1

                    gameStateRef.set(state)
                            .addOnSuccessListener(aVoid -> {
                                Log.d("TripMenu", "Alphabet game initialized with letter: " + initialLetter);
                                isAlphabetGameLaunched = true;
                                Intent intent = new Intent(this, AlphabetGame.class);
                                intent.putExtra("tripCode", tripCode);
                                startActivity(intent);
                            })
                            .addOnFailureListener(e ->
                                    Toast.makeText(this, "Failed to start Alphabet game: " + e.getMessage(), Toast.LENGTH_LONG).show()
                            );
                } else {
                    // Game already initialized, just open it
                    isAlphabetGameLaunched = true;
                    Intent intent = new Intent(this, AlphabetGame.class);
                    intent.putExtra("tripCode", tripCode);
                    startActivity(intent);
                }
            }).addOnFailureListener(e ->
                    Toast.makeText(this, "Failed to load Alphabet game: " + e.getMessage(), Toast.LENGTH_LONG).show()
            );
        });

        licensePlateGameButton.setOnClickListener(v -> {
            Intent intent = new Intent(this, LicensePlateGame.class);
            intent.putExtra("tripCode", tripCode);
            startActivity(intent);
        });

//        iSpyGameButton.setOnClickListener(v -> {
//            Intent intent = new Intent(this, ISpyGameActivity.class);
//            intent.putExtra("tripCode", tripCode);
//            startActivityForResult(intent, 0);
//        });

        viewLeaderboardButton.setOnClickListener(v -> {
            Intent intent = new Intent(this, LeaderboardActivity.class);
            intent.putExtra("tripCode", tripCode);
            startActivity(intent);
        });
    }

    private void setupGameStateListener() {
        DocumentReference gameStateRef = db.collection("trips").document(tripCode)
                .collection("alphabetGame").document("state");

        gameStateListener = gameStateRef.addSnapshotListener((snapshot, error) -> {
            if (error != null) {
                Log.e("TripMenu", "Game state listener error", error);
                return;
            }

            if (snapshot != null && snapshot.exists() && !isAlphabetGameLaunched) {
                String letter = snapshot.getString("letter");
                Long round = snapshot.getLong("round");

                // Check if game is active (has a valid letter and round)
                if (letter != null && !letter.isEmpty() && round != null && round > 0) {
                    // Game is active and we haven't launched it yet - auto-launch
                    runOnUiThread(() -> {
                        isAlphabetGameLaunched = true;
                        Intent intent = new Intent(this, AlphabetGame.class);
                        intent.putExtra("tripCode", tripCode);
                        startActivity(intent);
                        Toast.makeText(this, "Alphabet game started!", Toast.LENGTH_SHORT).show();
                    });
                }
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Reset flag when returning to menu
        isAlphabetGameLaunched = false;
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode == RESULT_OK && data != null) {
            int pointsEarned = data.getIntExtra("pointsEarned", 0);
            if (pointsEarned > 0) {
                String userId = FirebaseAuth.getInstance().getUid();
                addPoints(tripCode, userId, pointsEarned);
                Toast.makeText(this, "You earned " + pointsEarned + " points!", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void initMembersRecycler() {
        memberList = new ArrayList<>();
        membersAdapter = new MembersAdapter(memberList);
        membersRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        membersRecyclerView.setAdapter(membersAdapter);
    }

    private void loadTripInfo() {
        db.collection("trips").document(tripCode)
                .get()
                .addOnSuccessListener(doc -> {
                    if (!doc.exists()) return;

                    tripNameTextView.setText(doc.getString("name"));
                    tripCodeTextView.setText("Trip Code: " + tripCode);
                    leaderId = doc.getString("leaderId");
                    driverId = doc.contains("driverId") ? doc.getString("driverId") : leaderId;
                    leaderTextView.setText("Leader: " + doc.getString("leaderName"));
                    loadDriverName(driverId);

                    if (!currentUserId.equals(leaderId)) {
                        changeDriverButton.setEnabled(false);
                        changeDriverButton.setAlpha(0.5f);

                        endTripButton.setEnabled(false);
                        endTripButton.setAlpha(0.5f);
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
                        driverTextView.setText("Driver: " + doc.getString("username"));
                    }
                });
    }

    private void disableGamesForDriver() {
        alphabetGameButton.setEnabled(false);
        licensePlateGameButton.setEnabled(false);
        iSpyGameButton.setEnabled(false);

        alphabetGameButton.setBackgroundColor(getResources().getColor(android.R.color.darker_gray));
        licensePlateGameButton.setBackgroundColor(getResources().getColor(android.R.color.darker_gray));
        iSpyGameButton.setBackgroundColor(getResources().getColor(android.R.color.darker_gray));

        Toast.makeText(this, "Driver mode: Eyes on the road!", Toast.LENGTH_LONG).show();
    }

    private void loadMembers(List<String> memberIds) {
        memberList.clear();
        List<User> tempList = new ArrayList<>();
        final int totalMembers = memberIds.size();

        for (String uid : memberIds) {
            db.collection("users").document(uid)
                    .get()
                    .addOnSuccessListener(doc -> {
                        if (doc.exists()) {
                            String name = doc.getString("username");
                            if (name == null || name.isEmpty()) name = uid;
                            tempList.add(new User(uid, name));
                        }

                        if (tempList.size() == totalMembers) {
                            tempList.sort((u1, u2) -> {
                                if (u1.id.equals(currentUserId)) return -1;
                                if (u2.id.equals(currentUserId)) return 1;
                                return u1.name.compareTo(u2.name);
                            });

                            memberList.clear();
                            memberList.addAll(tempList);
                            membersAdapter.notifyDataSetChanged();
                        }
                    });
        }
    }

    public static void addPoints(String tripCode, String userId, int pointsEarned) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        db.collection("trips").document(tripCode)
                .update("tripScores." + userId, FieldValue.increment(pointsEarned))
                .addOnSuccessListener(aVoid -> Log.d("TripMenu", "Trip score updated for " + userId))
                .addOnFailureListener(e -> Log.e("TripMenu", "Failed to update trip score: " + e.getMessage()));

        db.collection("users").document(userId)
                .update("globalScore", FieldValue.increment(pointsEarned))
                .addOnSuccessListener(aVoid -> Log.d("TripMenu", "Global score updated for " + userId))
                .addOnFailureListener(e -> Log.e("TripMenu", "Failed to update global score: " + e.getMessage()));
    }

    private void showChangeDriverDialog() {
        if (memberList == null || memberList.isEmpty()) return;

        String[] memberNames = new String[memberList.size()];
        for (int i = 0; i < memberList.size(); i++) memberNames[i] = memberList.get(i).name;

        new AlertDialog.Builder(this)
                .setTitle("Select a new driver")
                .setItems(memberNames, (dialog, which) -> {
                    User selectedUser = memberList.get(which);
                    String newDriverId = selectedUser.id;

                    if (newDriverId.equals(driverId)) {
                        Toast.makeText(this, "This user is already the driver", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    db.collection("trips").document(tripCode)
                            .update("driverId", newDriverId)
                            .addOnSuccessListener(aVoid -> {
                                driverId = newDriverId;
                                loadDriverName(driverId);
                                Toast.makeText(this, "Driver changed to " + selectedUser.name, Toast.LENGTH_SHORT).show();

                                if (currentUserId.equals(driverId)) disableGamesForDriver();
                                else enableGamesForNonDriver();
                            })
                            .addOnFailureListener(e ->
                                    Toast.makeText(this, "Failed to change driver: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                            );
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void enableGamesForNonDriver() {
        alphabetGameButton.setEnabled(true);
        licensePlateGameButton.setEnabled(true);
        iSpyGameButton.setEnabled(true);

        alphabetGameButton.setBackgroundColor(getResources().getColor(android.R.color.black));
        licensePlateGameButton.setBackgroundColor(getResources().getColor(android.R.color.black));
        iSpyGameButton.setBackgroundColor(getResources().getColor(android.R.color.black));
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (gameStateListener != null) {
            gameStateListener.remove();
        }
    }
}