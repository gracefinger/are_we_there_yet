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
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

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

    // Request codes for each game
    private static final int REQUEST_ALPHABET = 1001;
    private static final int REQUEST_LICENSE_PLATE = 1002;
    private static final int REQUEST_ISPY = 1003;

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
//            Toast.makeText(this, "Change driver clicked", Toast.LENGTH_SHORT).show();
            showChangeDriverDialog();
        });

//        alphabetGameButton.setOnClickListener(v -> startGame(AlphabetGameActivity.class, REQUEST_ALPHABET));
//        licensePlateGameButton.setOnClickListener(v -> startGame(LicensePlateGameActivity.class, REQUEST_LICENSE_PLATE));
//        iSpyGameButton.setOnClickListener(v -> startGame(ISpyGameActivity.class, REQUEST_ISPY));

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

    private void startGame(Class<?> activityClass, int requestCode) {
        Intent intent = new Intent(this, activityClass);
        intent.putExtra("tripCode", tripCode);
        startActivityForResult(intent, requestCode);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode == RESULT_OK && data != null) {
            int pointsEarned = data.getIntExtra("pointsEarned", 0);
            String userId = FirebaseAuth.getInstance().getUid();

            if (pointsEarned > 0) {
                addPoints(tripCode, userId, pointsEarned);
                Toast.makeText(this, "You earned " + pointsEarned + " points!", Toast.LENGTH_SHORT).show();
            }
        }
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
        for (int i = 0; i < memberList.size(); i++) {
            memberNames[i] = memberList.get(i).name;
        }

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

                                if (currentUserId.equals(driverId)) {
                                    //you are the new driver
                                    disableGamesForDriver();
//                                    changeDriverButton.setEnabled(false);
//                                    changeDriverButton.setAlpha(0.5f);
//
//                                    markCompletedButton.setEnabled(false);
//                                    markCompletedButton.setAlpha(0.5f);
                                } else if (currentUserId.equals(leaderId)) {
                                    //leader who is not driver
                                    enableGamesForNonDriver();
                                    changeDriverButton.setEnabled(true);
                                    changeDriverButton.setAlpha(1f);

                                    markCompletedButton.setEnabled(true);
                                    markCompletedButton.setAlpha(1f);
                                } else {
                                    //regular trip member
                                    enableGamesForNonDriver();
                                    changeDriverButton.setEnabled(false);
                                    changeDriverButton.setAlpha(0.5f);

                                    markCompletedButton.setEnabled(false);
                                    markCompletedButton.setAlpha(0.5f);
                                }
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
}
