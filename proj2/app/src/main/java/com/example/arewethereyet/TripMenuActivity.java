//package com.example.arewethereyet;
//
//import android.content.Intent;
//import android.os.Bundle;
//import android.util.Log;
//import android.widget.Button;
//import android.widget.TextView;
//import android.widget.Toast;
//
//import androidx.appcompat.app.AlertDialog;
//import androidx.appcompat.app.AppCompatActivity;
//import androidx.recyclerview.widget.LinearLayoutManager;
//import androidx.recyclerview.widget.RecyclerView;
//
//import com.example.arewethereyet.ispy.ISpyGameController;
//import com.example.arewethereyet.ispy.ISpyGuessActivity;
//import com.example.arewethereyet.ispy.ISpySpyActivity;
//import com.google.firebase.auth.FirebaseAuth;
//import com.google.firebase.firestore.FieldValue;
//import com.google.firebase.firestore.FirebaseFirestore;
//import com.google.firebase.firestore.ListenerRegistration;
//
//import java.util.ArrayList;
//import java.util.List;
//import java.util.Random;
//
//public class TripMenuActivity extends AppCompatActivity {
//
//    private TextView tripNameTextView, tripCodeTextView, leaderTextView, driverTextView;
//    private Button changeDriverButton, endTripButton;
//    private RecyclerView membersRecyclerView;
//    private Button alphabetGameButton, licensePlateGameButton, iSpyGameButton;
//    private Button viewLeaderboardButton;
//
//    private FirebaseFirestore db;
//    private String currentUserId;
//    private String currentUsername;
//    private String tripCode;
//    private String leaderId;
//    private String driverId;
//    private boolean isGameStarting = false;
//
//    private List<User> memberList;
//    private MembersAdapter membersAdapter;
//    private ListenerRegistration tripListener;
//
//    @Override
//    protected void onCreate(Bundle savedInstanceState) {
//        super.onCreate(savedInstanceState);
//        setContentView(R.layout.activity_trip_menu);
//
//        db = FirebaseFirestore.getInstance();
//        currentUserId = FirebaseAuth.getInstance().getUid();
//        tripCode = getIntent().getStringExtra("tripCode");
//        FirebaseFirestore.getInstance().collection("users").document(currentUserId)
//                        .get()
//                        .addOnSuccessListener(documentSnapshot -> {
//                            if (documentSnapshot.exists()) {
//                                currentUsername = documentSnapshot.getString("username");
//                            }
//                            initViews();
//                            initMembersRecycler();
//                            setupClickListeners();
//                            loadTripInfoAndListenForChanges();
//                        });
//    }
//
//    private void initViews() {
//        tripNameTextView = findViewById(R.id.tripNameTextView);
//        tripCodeTextView = findViewById(R.id.tripCodeTextView);
//        leaderTextView = findViewById(R.id.leaderTextView);
//        driverTextView = findViewById(R.id.driverTextView);
//        changeDriverButton = findViewById(R.id.changeDriverButton);
//        endTripButton = findViewById(R.id.endTripButton);
//
//        membersRecyclerView = findViewById(R.id.membersRecyclerView);
//
//        alphabetGameButton = findViewById(R.id.alphabetGameButton);
//        licensePlateGameButton = findViewById(R.id.licensePlateGameButton);
//        iSpyGameButton = findViewById(R.id.iSpyGameButton);
//        viewLeaderboardButton = findViewById(R.id.viewLeaderboardButton);
//    }
//
//    private void setupClickListeners() {
//        changeDriverButton.setOnClickListener(v -> {
//            if (!currentUserId.equals(leaderId)) {
//                Toast.makeText(this, "Only the leader can change drivers", Toast.LENGTH_SHORT).show();
//                return;
//            }
//            showChangeDriverDialog();
//        });
//
//        endTripButton.setOnClickListener(v -> {
//            if (!currentUserId.equals(leaderId)) {
//                Toast.makeText(this, "Only the leader can complete the trip", Toast.LENGTH_SHORT).show();
//                return;
//            }
//
//            db.collection("trips").document(tripCode)
//                    .update("active", false)
//                    .addOnSuccessListener(aVoid -> {
//                        Toast.makeText(this, "Trip ended!", Toast.LENGTH_SHORT).show();
//                        endTripButton.setEnabled(false);
//                        endTripButton.setAlpha(0.5f);
//                        Intent result = new Intent();
//                        result.putExtra("tripCode", tripCode);
//                        result.putExtra("completed", true);
//                        setResult(RESULT_OK, result);
//                        finish();
//                    })
//                    .addOnFailureListener(e ->
//                            Toast.makeText(this, "Failed to mark trip as completed: " + e.getMessage(), Toast.LENGTH_SHORT).show()
//                    );
//        });
//
////        alphabetGameButton.setOnClickListener(v -> {
////            Intent intent = new Intent(this, AlphabetGameActivity.class);
////            intent.putExtra("tripCode", tripCode);
////            startActivityForResult(intent, 0);
////        });
////
//        licensePlateGameButton.setOnClickListener(v -> {
//            Intent intent = new Intent(this, LicensePlateGame.class);
//            intent.putExtra("tripCode", tripCode);
//            startActivity(intent);
//        });
//
//        iSpyGameButton.setOnClickListener(v -> {
//            Toast.makeText(this, "Starting I Spy game...", Toast.LENGTH_SHORT).show();
//            iSpyGameButton.setEnabled(false);
//            iSpyGameButton.setAlpha(0.5f);
//            String game_id = generateISpyGameCode();
//            ISpyGameController game = new ISpyGameController(game_id, tripCode, driverId);
//        });
//
//        viewLeaderboardButton.setOnClickListener(v -> {
//            Intent intent = new Intent(this, LeaderboardActivity.class);
//            intent.putExtra("tripCode", tripCode);
//            startActivity(intent);
//        });
//    }
//
//    @Override
//    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
//        super.onActivityResult(requestCode, resultCode, data);
//
//        if (resultCode == RESULT_OK && data != null) {
//            int pointsEarned = data.getIntExtra("pointsEarned", 0);
//            if (pointsEarned > 0) {
//                String userId = FirebaseAuth.getInstance().getUid();
//                addPoints(tripCode, userId, pointsEarned);
//                Toast.makeText(this, "You earned " + pointsEarned + " points!", Toast.LENGTH_SHORT).show();
//            }
//        }
//    }
//
//    private String generateISpyGameCode() {
//        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
//        StringBuilder code = new StringBuilder();
//        Random random = new Random();
//        for (int i = 0; i < 10; i++) {
//            code.append(chars.charAt(random.nextInt(chars.length())));
//        }
//        return code.toString();
//    }
//
///* FOR REFERENCE
//// In ISpyGameActivity.java, TripMenuActivity.java, etc.
//import androidx.lifecycle.ViewModelProvider;
//
//public class ISpyGameActivity extends AppCompatActivity {
//
//    private GameViewModel gameViewModel;
//
//    @Override
//    protected void onCreate(Bundle savedInstanceState) {
//        super.onCreate(savedInstanceState);
//        // ...
//
//        // 1. Ask the framework for the "workshop".
//        //    'this' links the ViewModel's lifespan to the Activity's.
//        gameViewModel = new ViewModelProvider(this).get(GameViewModel.class);
//
//        // 2. Give the workshop the parts to build the machine (if it hasn't already)
//        //    (Get these IDs from the Intent that started the activity)
//        gameViewModel.init("game123", "trip456", "driver789");
//
//        // 3. Observe the "is ready" signal from the workshop
//        gameViewModel.isInitialized().observe(this, isReady -> {
//            if (isReady) {
//                // It's ready! Now we can safely get the controller and use it.
//                ISpyGameController controller = gameViewModel.getGameController();
//                controller.submitGuess(new Guess(...));
//                // Show the game UI, hide the spinner, etc.
//            } else {
//                // It's not ready yet. Show a loading spinner.
//            }
//        });
//    }
//}
// */
//
//    private void checkIfGameIsReady(String gameId) {
//        // If we are already in the process of starting the game, do nothing.
//        if (isGameStarting) {
//            return;
//        }
//
//        FirebaseFirestore.getInstance()
//                .collection("i_spy_games")
//                .document(gameId)
//                .get()
//                .addOnSuccessListener(documentSnapshot -> {
//                    if (documentSnapshot.exists() && documentSnapshot.contains("roundOrder")) {
//                        // Prevent this block from running more than once.
//                        if (isGameStarting) return;
//                        isGameStarting = true; // Set the flag immediately
//
//                        Log.d("TripMenuActivity", "Game document is ready. Starting ISpy.");
//                        iSpyGameButton.setEnabled(true);
//                        iSpyGameButton.setAlpha(1.0f);
//
//                        ArrayList<String> roundOrder = (ArrayList<String>) documentSnapshot.get("roundOrder");
//                        Intent intent;
//                        if (roundOrder.get(0).equals(currentUserId)) {
//                            intent = new Intent(this, ISpySpyActivity.class);
//                        } else {
//                            intent = new Intent(this, ISpyGuessActivity.class);
//                        }
//                        intent.putExtra("game_id", gameId);
//                        intent.putExtra("trip_id", tripCode);
//                        intent.putExtra("driver_id", driverId);
//                        intent.putExtra("username", currentUsername);
//                        startActivity(intent);
//
//                        // Reset the flag when the user returns to this screen
//                        // This can be done in onResume() or onActivityResult()
//                    } else {
//                        // If not ready and not already starting, check again
//                        Log.d("TripMenuActivity", "Game not ready yet, checking again...");
//                        new android.os.Handler().postDelayed(
//                                () -> checkIfGameIsReady(gameId),
//                                100 // Wait before the next check
//                        );
//                    }
//                })
//                .addOnFailureListener(e -> {
//                    Log.e("TripMenuActivity", "Failed to check for game document.", e);
//                    Toast.makeText(this, "Error starting game. Please try again.", Toast.LENGTH_SHORT).show();
//                });
//    }
//
//    private void initMembersRecycler() {
//        memberList = new ArrayList<>();
//        membersAdapter = new MembersAdapter(memberList);
//        membersRecyclerView.setLayoutManager(new LinearLayoutManager(this));
//        membersRecyclerView.setAdapter(membersAdapter);
//    }
//
//    private void loadTripInfoAndListenForChanges() {
//        if (tripListener != null) {
//            // remove any existing listener
//            tripListener.remove();
//        }
//        tripListener = db.collection("trips").document(tripCode)
//                .addSnapshotListener((snapshot, e) -> {
//                    if (e != null) {
//                        Log.w("TripMenuActivity", "Listen failed.", e);
//                        return;
//                    }
//                    if (snapshot != null && snapshot.exists()) {
//                        tripNameTextView.setText(snapshot.getString("name"));
//                        tripCodeTextView.setText("Trip Code: " + tripCode);
//                        leaderId = snapshot.getString("leaderId");
//                        driverId = snapshot.contains("driverId") ? snapshot.getString("driverId") : leaderId;
//                        leaderTextView.setText("Leader: " + snapshot.getString("leaderName"));
//                        loadDriverName(driverId);
//
//                        if (!currentUserId.equals(leaderId)) {
//                            changeDriverButton.setEnabled(true);
//                            changeDriverButton.setAlpha(0.5f);
//                            endTripButton.setEnabled(false);
//                            endTripButton.setAlpha(0.5f);
//                        }
//                        if (currentUserId.equals(driverId)) {
//                            disableGamesForDriver();
//                        }
//                        List<String> members = (List<String>) snapshot.get("members");
//                        if (members != null) {
//                            loadMembers(members);
//                        }
//                        if (snapshot.contains("active_game") && snapshot.getString("active_game") != null) {
//                            // Don't let the driver join
//                            if (currentUserId.equals(driverId)) {
//                                return;
//                            }
//                            String gameId = snapshot.getString("active_game");
//                            checkIfGameIsReady(gameId);
//                        }
//                    } else {
//                        Log.d("TripMenuActivity", "Current data: null");
//                        Toast.makeText(this, "This trip no longer exists.", Toast.LENGTH_SHORT).show();
//                        finish();
//                    }
//                });
//    }
//
//    private void loadDriverName(String driverUid) {
//        db.collection("users").document(driverUid)
//                .get()
//                .addOnSuccessListener(doc -> {
//                    if (doc.exists()) {
//                        driverTextView.setText("Driver: " + doc.getString("username"));
//                    }
//                });
//    }
//
//    private void disableGamesForDriver() {
//        alphabetGameButton.setEnabled(false);
//        licensePlateGameButton.setEnabled(false);
//        iSpyGameButton.setEnabled(false);
//
//        alphabetGameButton.setBackgroundColor(getResources().getColor(android.R.color.darker_gray));
//        licensePlateGameButton.setBackgroundColor(getResources().getColor(android.R.color.darker_gray));
//        iSpyGameButton.setBackgroundColor(getResources().getColor(android.R.color.darker_gray));
//
//        Toast.makeText(this, "Driver mode: Eyes on the road!", Toast.LENGTH_LONG).show();
//    }
//
//    private void loadMembers(List<String> memberIds) {
//        memberList.clear();
//        List<User> tempList = new ArrayList<>();
//        final int totalMembers = memberIds.size();
//
//        for (String uid : memberIds) {
//            db.collection("users").document(uid)
//                    .get()
//                    .addOnSuccessListener(doc -> {
//                        if (doc.exists()) {
//                            String name = doc.getString("username");
//                            if (name == null || name.isEmpty()) name = uid;
//                            tempList.add(new User(uid, name));
//                        }
//
//                        if (tempList.size() == totalMembers) {
//                            tempList.sort((u1, u2) -> {
//                                if (u1.id.equals(currentUserId)) return -1;
//                                if (u2.id.equals(currentUserId)) return 1;
//                                return u1.name.compareTo(u2.name);
//                            });
//
//                            memberList.clear();
//                            memberList.addAll(tempList);
//                            membersAdapter.notifyDataSetChanged();
//                        }
//                    });
//        }
//    }
//
//    public static void addPoints(String tripCode, String userId, int pointsEarned) {
//        FirebaseFirestore db = FirebaseFirestore.getInstance();
//
//        db.collection("trips").document(tripCode)
//                .update("tripScores." + userId, FieldValue.increment(pointsEarned))
//                .addOnSuccessListener(aVoid -> Log.d("TripMenu", "Trip score updated for " + userId))
//                .addOnFailureListener(e -> Log.e("TripMenu", "Failed to update trip score: " + e.getMessage()));
//
//        db.collection("users").document(userId)
//                .update("globalScore", FieldValue.increment(pointsEarned))
//                .addOnSuccessListener(aVoid -> Log.d("TripMenu", "Global score updated for " + userId))
//                .addOnFailureListener(e -> Log.e("TripMenu", "Failed to update global score: " + e.getMessage()));
//    }
//
//    private void showChangeDriverDialog() {
//        if (memberList == null || memberList.isEmpty()) return;
//
//        String[] memberNames = new String[memberList.size()];
//        for (int i = 0; i < memberList.size(); i++) memberNames[i] = memberList.get(i).name;
//
//        new AlertDialog.Builder(this)
//                .setTitle("Select a new driver")
//                .setItems(memberNames, (dialog, which) -> {
//                    User selectedUser = memberList.get(which);
//                    String newDriverId = selectedUser.id;
//
//                    if (newDriverId.equals(driverId)) {
//                        Toast.makeText(this, "This user is already the driver", Toast.LENGTH_SHORT).show();
//                        return;
//                    }
//
//                    db.collection("trips").document(tripCode)
//                            .update("driverId", newDriverId)
//                            .addOnSuccessListener(aVoid -> {
//                                driverId = newDriverId;
//                                loadDriverName(driverId);
//                                Toast.makeText(this, "Driver changed to " + selectedUser.name, Toast.LENGTH_SHORT).show();
//
//                                if (currentUserId.equals(driverId)) disableGamesForDriver();
//                                else enableGamesForNonDriver();
//                            })
//                            .addOnFailureListener(e ->
//                                    Toast.makeText(this, "Failed to change driver: " + e.getMessage(), Toast.LENGTH_SHORT).show()
//                            );
//                })
//                .setNegativeButton("Cancel", null)
//                .show();
//    }
//
//    private void enableGamesForNonDriver() {
//        alphabetGameButton.setEnabled(true);
//        licensePlateGameButton.setEnabled(true);
//        iSpyGameButton.setEnabled(true);
//
//        alphabetGameButton.setBackgroundColor(getResources().getColor(android.R.color.black));
//        licensePlateGameButton.setBackgroundColor(getResources().getColor(android.R.color.black));
//        iSpyGameButton.setBackgroundColor(getResources().getColor(android.R.color.black));
//    }
//
//    @Override protected void onResume() {
//        super.onResume();
//        isGameStarting = false;
//    }
//
//    @Override
//    protected void onDestroy() {
//        super.onDestroy();
//        if (tripListener != null) {
//            tripListener.remove();
//        }
//    }
//}
//
//
//package com.example.arewethereyet;
//
//import android.content.Intent;
//import android.os.Bundle;
//import android.util.Log;
//import android.widget.Button;
//import android.widget.TextView;
//import android.widget.Toast;
//
//import androidx.appcompat.app.AlertDialog;
//import androidx.appcompat.app.AppCompatActivity;
//import androidx.lifecycle.ViewModelProvider;
//import androidx.recyclerview.widget.LinearLayoutManager;
//import androidx.recyclerview.widget.RecyclerView;
//
//import com.example.arewethereyet.ispy.ISpyGameViewModel;
//import com.example.arewethereyet.ispy.ISpyGuessActivity;
//import com.example.arewethereyet.ispy.ISpySpyActivity;
//import com.google.firebase.auth.FirebaseAuth;
//import com.google.firebase.firestore.FirebaseFirestore;
//import com.google.firebase.firestore.ListenerRegistration;
//import com.google.firebase.firestore.DocumentSnapshot; // For checking first round
//
//import java.util.ArrayList;
//import java.util.List;
//import java.util.Random;
//
//public class TripMenuActivity extends AppCompatActivity {
//
//    private TextView tripNameTextView, tripCodeTextView, leaderTextView, driverTextView;
//    private Button changeDriverButton, endTripButton;
//    private RecyclerView membersRecyclerView;
//    private Button alphabetGameButton, licensePlateGameButton, iSpyGameButton;
//    private Button viewLeaderboardButton;
//
//    private FirebaseFirestore db;
//    private String currentUserId;
//    private String currentUsername;
//    private String tripCode;
//    private String leaderId;
//    private String driverId;
//
//    // ViewModel for managing the I-Spy game state
//    private ISpyGameViewModel gameViewModel;
//
//    private List<User> memberList;
//    private MembersAdapter membersAdapter;
//    private ListenerRegistration tripListener;
//
//    @Override
//    protected void onCreate(Bundle savedInstanceState) {
//        super.onCreate(savedInstanceState);
//        setContentView(R.layout.activity_trip_menu);
//
//        db = FirebaseFirestore.getInstance();
//        currentUserId = FirebaseAuth.getInstance().getUid();
//        tripCode = getIntent().getStringExtra("tripCode");
//        FirebaseFirestore.getInstance().collection("users").document(currentUserId)
//                .get()
//                .addOnSuccessListener(documentSnapshot -> {
//                    if (documentSnapshot.exists()) {
//                        currentUsername = documentSnapshot.getString("username");
//                    }
//                    initViews();
//                    initMembersRecycler();
//                    // This is where we get the ViewModel instance
//                    gameViewModel = new ViewModelProvider(this).get(ISpyGameViewModel.class);
//                    setupClickListeners();
//                    loadTripInfoAndListenForChanges();
//                });
//    }
//
//    private void initViews() {
//        tripNameTextView = findViewById(R.id.tripNameTextView);
//        tripCodeTextView = findViewById(R.id.tripCodeTextView);
//        leaderTextView = findViewById(R.id.leaderTextView);
//        driverTextView = findViewById(R.id.driverTextView);
//        changeDriverButton = findViewById(R.id.changeDriverButton);
//        endTripButton = findViewById(R.id.endTripButton);
//
//        membersRecyclerView = findViewById(R.id.membersRecyclerView);
//
//        alphabetGameButton = findViewById(R.id.alphabetGameButton);
//        licensePlateGameButton = findViewById(R.id.licensePlateGameButton);
//        iSpyGameButton = findViewById(R.id.iSpyGameButton);
//        viewLeaderboardButton = findViewById(R.id.viewLeaderboardButton);
//    }
//
//    private void setupClickListeners() {
//        changeDriverButton.setOnClickListener(v -> {
//            if (!currentUserId.equals(leaderId)) {
//                Toast.makeText(this, "Only the leader can change drivers", Toast.LENGTH_SHORT).show();
//                return;
//            }
//            showChangeDriverDialog();
//        });
//
//        endTripButton.setOnClickListener(v -> {
//            if (!currentUserId.equals(leaderId)) {
//                Toast.makeText(this, "Only the leader can complete the trip", Toast.LENGTH_SHORT).show();
//                return;
//            }
//
//            db.collection("trips").document(tripCode)
//                    .update("active", false)
//                    .addOnSuccessListener(aVoid -> {
//                        Toast.makeText(this, "Trip ended!", Toast.LENGTH_SHORT).show();
//                        endTripButton.setEnabled(false);
//                        endTripButton.setAlpha(0.5f);
//                        Intent result = new Intent();
//                        result.putExtra("tripCode", tripCode);
//                        result.putExtra("completed", true);
//                        setResult(RESULT_OK, result);
//                        finish();
//                    })
//                    .addOnFailureListener(e ->
//                            Toast.makeText(this, "Failed to mark trip as completed: " + e.getMessage(), Toast.LENGTH_SHORT).show()
//                    );
//        });
//
//        licensePlateGameButton.setOnClickListener(v -> {
//            Intent intent = new Intent(this, LicensePlateGame.class);
//            intent.putExtra("tripCode", tripCode);
//            startActivity(intent);
//        });
//
//        iSpyGameButton.setOnClickListener(v -> {
//            Toast.makeText(this, "Starting I Spy game...", Toast.LENGTH_SHORT).show();
//            iSpyGameButton.setEnabled(false);
//            iSpyGameButton.setAlpha(0.5f);
//
//            String gameId = generateISpyGameCode();
//            gameViewModel.init(gameId, tripCode, driverId);
//
//            gameViewModel.isInitialized().observe(this, isReady -> {
//                if (isReady) {
//                    gameViewModel.isInitialized().removeObservers(this);
//
//                    Log.d("TripMenuActivity", "Game is ready. Launching ISpyActivity...");
//                    iSpyGameButton.setEnabled(true);
//                    iSpyGameButton.setAlpha(1.0f);
//
//                    db.collection("i_spy_games").document(gameId)
//                            .get()
//                            .addOnSuccessListener(gameSnapshot -> {
//                                if (gameSnapshot.exists()) {
//                                    String firstRoundId = ((ArrayList<String>) gameSnapshot.get("roundOrder")).get(0);
//                                    db.collection("i_spy_games").document(gameId).collection("rounds").document(firstRoundId)
//                                            .get().addOnSuccessListener(roundSnapshot -> {
//                                                String spyId = roundSnapshot.getString("spy");
//                                                Intent intent;
//                                                if (currentUserId.equals(spyId)) {
//                                                    intent = new Intent(this, ISpySpyActivity.class);
//                                                } else {
//                                                    intent = new Intent(this, ISpyGuessActivity.class);
//                                                }
//                                                intent.putExtra("game_id", gameId);
//                                                intent.putExtra("trip_id", tripCode);
//                                                intent.putExtra("driver_id", driverId);
//                                                intent.putExtra("username", currentUsername);
//                                                startActivity(intent);
//                                            });
//                                }
//                            });
//                }
//            });
//        });
//
//        viewLeaderboardButton.setOnClickListener(v -> {
//            Intent intent = new Intent(this, LeaderboardActivity.class);
//            intent.putExtra("tripCode", tripCode);
//            startActivity(intent);
//        });
//    }
//
//    @Override
//    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
//        super.onActivityResult(requestCode, resultCode, data);
//        if (resultCode == RESULT_OK && data != null && data.hasExtra("pointsEarned")) {
//            int pointsEarned = data.getIntExtra("pointsEarned", 0);
//            if (pointsEarned > 0) {
//                // addPoints(tripCode, currentUserId, pointsEarned); // Assuming this method exists
//                Toast.makeText(this, "You earned " + pointsEarned + " points!", Toast.LENGTH_SHORT).show();
//            }
//        }
//    }
//
//    private String generateISpyGameCode() {
//        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
//        StringBuilder code = new StringBuilder();
//        Random random = new Random();
//        for (int i = 0; i < 10; i++) {
//            code.append(chars.charAt(random.nextInt(chars.length())));
//        }
//        return code.toString();
//    }
//
//    private void initMembersRecycler() {
//        memberList = new ArrayList<>();
//        membersAdapter = new MembersAdapter(memberList);
//        membersRecyclerView.setLayoutManager(new LinearLayoutManager(this));
//        membersRecyclerView.setAdapter(membersAdapter);
//    }
//
//    private void loadTripInfoAndListenForChanges() {
//        if (tripListener != null) {
//            tripListener.remove();
//        }
//        tripListener = db.collection("trips").document(tripCode)
//                .addSnapshotListener((snapshot, e) -> {
//                    if (e != null) {
//                        Log.w("TripMenuActivity", "Listen failed.", e);
//                        return;
//                    }
//                    if (snapshot != null && snapshot.exists()) {
//                        tripNameTextView.setText(snapshot.getString("name"));
//                        tripCodeTextView.setText("Trip Code: " + tripCode);
//                        leaderId = snapshot.getString("leaderId");
//                        driverId = snapshot.contains("driverId") ? snapshot.getString("driverId") : leaderId;
//                        leaderTextView.setText("Leader: " + snapshot.getString("leaderName"));
//                        // loadDriverName(driverId); // Assuming this method exists
//
//                        if (!currentUserId.equals(leaderId)) {
//                            changeDriverButton.setEnabled(true);
//                            changeDriverButton.setAlpha(0.5f);
//                            endTripButton.setEnabled(false);
//                            endTripButton.setAlpha(0.5f);
//                        }
//                        if (currentUserId.equals(driverId)) {
//                            disableGamesForDriver();
//                        }
//                        List<String> members = (List<String>) snapshot.get("members");
//                        if (members != null) {
//                            // loadMembers(members); // Assuming this method exists
//                        }
//                        // This logic for re-joining an active game might need adjustment
//                        // For now, it's focused on starting a new game
//                        if (snapshot.contains("active_game") && snapshot.getString("active_game") != null) {
//                            // Don't let the driver join
//                        }
//                    }
//                });
//    }
//

package com.example.arewethereyet;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.arewethereyet.ispy.ISpyGameViewModel;
import com.example.arewethereyet.ispy.ISpyGameController;
import com.example.arewethereyet.ispy.ISpyGameViewModel;
import com.example.arewethereyet.ispy.ISpyGuessActivity;
import com.example.arewethereyet.ispy.ISpySpyActivity;
import com.example.arewethereyet.User;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class TripMenuActivity extends AppCompatActivity {

    private static final String TAG = "TripMenuActivity";

    private TextView tripNameTextView, tripCodeTextView, leaderTextView, driverTextView;
    private Button changeDriverButton, endTripButton;
    private RecyclerView membersRecyclerView;
    private Button alphabetGameButton, licensePlateGameButton, iSpyGameButton;
    private Button viewLeaderboardButton;

    private FirebaseFirestore db;
    private String currentUserId;
    private String currentUsername;
    private String tripCode;
    private String leaderId;
    private String driverId;

    private ISpyGameViewModel gameViewModel;

    private List<User> memberList;
    private MembersAdapter membersAdapter;
    private ListenerRegistration tripListener;

    private boolean isGameStarting = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_trip_menu);

        db = FirebaseFirestore.getInstance();
        currentUserId = FirebaseAuth.getInstance().getUid();
        tripCode = getIntent().getStringExtra("tripCode");

        db.collection("users").document(currentUserId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        currentUsername = documentSnapshot.getString("username");
                    }
                    initViews();
                    initMembersRecycler();
                    // Get the ViewModel instance, scoped to this Activity's lifecycle
                    gameViewModel = new ViewModelProvider(this).get(ISpyGameViewModel.class);
                    setupClickListeners();
                    loadTripInfoAndListenForChanges(); // This is the most important method for multiplayer
                });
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

        licensePlateGameButton.setOnClickListener(v -> {
            Intent intent = new Intent(this, LicensePlateGame.class);
            intent.putExtra("tripCode", tripCode);
            startActivity(intent);
        });

        iSpyGameButton.setOnClickListener(v -> {
            if (isGameStarting) return; // Prevent double clicks

            Toast.makeText(this, "Starting I Spy game...", Toast.LENGTH_SHORT).show();
            iSpyGameButton.setEnabled(false);
            iSpyGameButton.setAlpha(0.5f);

            // The leader's action: Generate a new game ID and write it to the trip document.
            // The tripListener on all clients (including this one) will then pick it up.
            String newGameId = generateISpyGameCode();
            db.collection("trips").document(tripCode).update("active_game", newGameId)
                    .addOnSuccessListener(aVoid -> Log.d(TAG, "Successfully set active_game in trip document."))
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Failed to set active_game in trip document.", e);
                        Toast.makeText(this, "Error starting game. Please try again.", Toast.LENGTH_SHORT).show();
                        iSpyGameButton.setEnabled(true);
                        iSpyGameButton.setAlpha(1.0f);
                    });
        });

        viewLeaderboardButton.setOnClickListener(v -> {
            Intent intent = new Intent(this, LeaderboardActivity.class);
            intent.putExtra("tripCode", tripCode);
            startActivity(intent);
        });
    }

    /**
     * This is the master listener for the activity. It reacts to any change in the trip document,
     * including the creation of a new game by another user.
     */
    private void loadTripInfoAndListenForChanges() {
        if (tripListener != null) {
            tripListener.remove();
        }
        tripListener = db.collection("trips").document(tripCode)
                .addSnapshotListener((snapshot, e) -> {
                    if (e != null) {
                        Log.w(TAG, "Listen failed.", e);
                        return;
                    }
                    if (snapshot != null && snapshot.exists()) {
                        tripNameTextView.setText(snapshot.getString("name"));
                        tripCodeTextView.setText("Trip Code: " + tripCode);
                        leaderId = snapshot.getString("leaderId");
                        driverId = snapshot.contains("driverId") ? snapshot.getString("driverId") : leaderId;
                        leaderTextView.setText("Leader: " + snapshot.getString("leaderName"));
                        loadDriverName(driverId); // Assuming this method exists

                        if (!currentUserId.equals(leaderId)) {
                            changeDriverButton.setEnabled(true);
                            changeDriverButton.setAlpha(0.5f);
                            endTripButton.setEnabled(false);
                            endTripButton.setAlpha(0.5f);
                        }
                        if (currentUserId.equals(driverId)) {
                            disableGamesForDriver();
                        }
                        List<String> members = (List<String>) snapshot.get("members");
                        if (members != null) {
                            loadMembers(members); // Assuming this method exists
                        }

                        // ** THIS IS THE CRITICAL MULTIPLAYER LOGIC **
                        if (snapshot.contains("active_game") && snapshot.getString("active_game") != null) {
                            String gameId = snapshot.getString("active_game");
                            // If a game is active and we aren't already starting it, join it.
                            if (!isGameStarting) {
                                isGameStarting = true; // Set the flag so we only do this once
                                Log.d(TAG, "Detected active game: " + gameId + ". Joining now.");
                                joinISpyGame(gameId);
                            }
                        }

                        // ... (rest of your UI logic like disabling buttons for driver)

                    } else {
                        Log.d(TAG, "Current trip data: null. The trip may have been deleted.");
                        Toast.makeText(this, "This trip no longer exists.", Toast.LENGTH_SHORT).show();
                        finish();
                    }
                });
    }

    /**
     * Initializes the ViewModel with a specific Game ID and observes it
     * to know when the game is ready to be joined. This is called when an active_game
     * is detected in the trip document.
     * @param gameId The ID of the I-Spy game to join.
     */
    private void joinISpyGame(String gameId) {
        // Don't let the driver join
        if (currentUserId.equals(driverId)) {
            disableGamesForDriver();
            return;
        }

        // Initialize the ViewModel with the game ID from the trip document.
        // The `init` method's check prevents re-creating the controller unnecessarily.
        gameViewModel.init(gameId, tripCode, driverId);

        // Observe the LiveData from the ViewModel. This is our signal that the
        // ISpyGameController has successfully created or joined the game in Firestore.
        gameViewModel.isInitialized().observe(this, isReady -> {
            if (isReady) {
                // The controller is ready! The game document exists.
                // We must remove the observer to prevent this from re-firing on screen rotation.
                gameViewModel.isInitialized().removeObservers(this);

                Log.d(TAG, "Game Controller is ready. Determining user role (Spy or Guesser)...");

                // Now, check who the first spy is to launch the correct activity.
                // It's safe to read from the ViewModel's controller now.
                ISpyGameController controller = gameViewModel.getGameController();
                if(controller == null) return;

                // We need to get the spy for the current round. This is an async operation.
                // So, we'll get the data directly for this one-time check.
                controller.getGameRef().get().addOnSuccessListener(gameSnapshot -> {
                    if (gameSnapshot == null || !gameSnapshot.exists()) return;
                    String currentRoundId = gameSnapshot.getString("currentRoundId");
                    controller.getRoundsCollectionRef().document(currentRoundId).get().addOnSuccessListener(roundSnapshot -> {
                        String spyId = roundSnapshot.getString("spy");

                        Intent intent;
                        if (currentUserId.equals(spyId)) {
                            Log.d(TAG, "User is the Spy. Launching ISpySpyActivity.");
                            intent = new Intent(this, ISpySpyActivity.class);
                        } else {
                            Log.d(TAG, "User is a Guesser. Launching ISpyGuessActivity.");
                            intent = new Intent(this, ISpyGuessActivity.class);
                        }
                        intent.putExtra("game_id", gameId);
                        intent.putExtra("trip_id", tripCode);
                        intent.putExtra("driver_id", driverId);
                        intent.putExtra("username", currentUsername);
                        startActivity(intent);
                    });
                });
            }
        });
    }

    private String generateISpyGameCode() {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        StringBuilder code = new StringBuilder();
        Random random = new Random();
        for (int i = 0; i < 10; i++) {
            code.append(chars.charAt(random.nextInt(chars.length())));
        }
        return code.toString();
    }

    private void initMembersRecycler() {
        memberList = new ArrayList<>();
        membersAdapter = new MembersAdapter(memberList);
        membersRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        membersRecyclerView.setAdapter(membersAdapter);    }

    private void disableGamesForDriver() {
        iSpyGameButton.setEnabled(false);
        iSpyGameButton.setAlpha(0.5f);
        licensePlateGameButton.setEnabled(false);
        licensePlateGameButton.setAlpha(0.5f);
        alphabetGameButton.setEnabled(false);
        alphabetGameButton.setAlpha(0.5f);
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

    private void loadDriverName(String driverUid) {
        db.collection("users").document(driverUid)
                .get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        driverTextView.setText("Driver: " + doc.getString("username"));
                    }
                });
    }

    private void enableGamesForNonDriver() {
        alphabetGameButton.setEnabled(true);
        licensePlateGameButton.setEnabled(true);
        iSpyGameButton.setEnabled(true);

        alphabetGameButton.setBackgroundColor(getResources().getColor(android.R.color.black));
        licensePlateGameButton.setBackgroundColor(getResources().getColor(android.R.color.black));
        iSpyGameButton.setBackgroundColor(getResources().getColor(android.R.color.black));
    }

    void loadMembers(List<String> memberIds) {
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

    @Override
    protected void onResume() {
        super.onResume();
        isGameStarting = false;
        if(iSpyGameButton != null){
            iSpyGameButton.setEnabled(true);
            iSpyGameButton.setAlpha(1.0f);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (tripListener != null) {
            tripListener.remove();
        }
    }
}
