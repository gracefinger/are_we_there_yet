//package com.example.arewethereyet.ispy;
//
//import android.content.Context;
//import android.content.Intent;
//import android.os.Bundle;
//import android.util.Log;
//import android.view.View;
//import android.widget.Button;
//import android.widget.EditText;
//import android.widget.TextView;
//import android.widget.Toast;
//
//import androidx.appcompat.app.AppCompatActivity;
//import androidx.lifecycle.ViewModelProvider;
//
//import com.example.arewethereyet.LoginActivity;
//import com.example.arewethereyet.MainActivity;
//import com.example.arewethereyet.R;
//import com.google.firebase.auth.FirebaseAuth;
//import com.google.firebase.firestore.CollectionReference;
//import com.google.firebase.firestore.DocumentReference;
//import com.google.firebase.firestore.FirebaseFirestore;
//import com.google.firebase.firestore.ListenerRegistration;
//
//public class ISpyGuessActivity extends AppCompatActivity {
//
//    private static final String TAG = "ISpyGuessActivity";
//    private FirebaseFirestore FIRESTORE;
//    //private ISpyGameController game;
//    private Context context;
//
//    // UI Elements
//    private TextView currentColorTextView;
//    private TextView currentScoreTextView;
//    private EditText guessEditText;
//    private Button submitGuessBtn;
//
//    private ISpyGameViewModel gameViewModel;
//
//    // Firestore References
//    private DocumentReference gameRef;
//    private CollectionReference roundsCollectionRef;
//
//    // Listener Registrations to prevent memory leaks
//    private ListenerRegistration gameListener;
//    private ListenerRegistration roundListener;
//    private ListenerRegistration scoreListener;
//
//    // Intent data
//    private String gameId;
//    private String tripId;
//    private String driverId;
//    private String currentUserId;
//    private String currentUserName;
//
//    @Override
//    protected void onCreate(Bundle savedInstanceState) {
//        super.onCreate(savedInstanceState);
//        setContentView(R.layout.i_spy_guess);
//        context = this;
//
//        gameViewModel = new ViewModelProvider(this).get(ISpyGameViewModel.class);
//
//        // Initialize Firestore
//        FIRESTORE = FirebaseFirestore.getInstance();
//
//        // Get Views
//        currentColorTextView = findViewById(R.id.current_color);
//        currentScoreTextView = findViewById(R.id.current_score);
//        guessEditText = findViewById(R.id.edit_guess);
//        submitGuessBtn = findViewById(R.id.button_submit_guess);
//
//        // Get data from the Intent
//        Intent intent = getIntent();
//        gameId = intent.getStringExtra("game_id");
//        tripId = intent.getStringExtra("trip_id");
//        driverId = intent.getStringExtra("driver_id");
//        currentUserName = intent.getStringExtra("username");
//
//        // Use the real user ID from FirebaseAuth
//        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
//            currentUserId = FirebaseAuth.getInstance().getCurrentUser().getUid();
//        }
//
//        // Setup Firestore references
//        gameRef = FIRESTORE.collection("i_spy_games").document(gameId);
//        roundsCollectionRef = gameRef.collection("rounds");
//
//        //game = new ISpyGameController(gameId, tripId, driverId);
//        gameViewModel.init(gameId, tripId, driverId);
//
//        // Attach listeners to the)
//        attachGameListener();
//        attachScoreListener();
//        setupClickListeners();
//    }
//
//    /**
//     * The primary listener for this activity. It listens to the main game document
//     * to detect game-over states and changes to the current round.
//     */
//    private void attachGameListener() {
//        if (gameRef == null) return;
//
//        gameListener = gameRef.addSnapshotListener((gameSnapshot, e) -> {
//            if (e != null) {
//                Log.w(TAG, "Game listen failed.", e);
//                return;
//            }
//
//            if (gameSnapshot == null || !gameSnapshot.exists()) {
//                Log.w(TAG, "Game document does not exist.");
//                // Optionally handle this case, maybe by finishing the activity
//                return;
//            }
//
//            Boolean isActive = gameSnapshot.getBoolean("isActive");
//            if (isActive != null && !isActive) {
//                Log.d(TAG, "Game is no longer active. Navigating to game over screen.");
//                navigateToGameOver();
//                return;
//            }
//
//            String currentRoundId = gameSnapshot.getString("currentRoundId");
//            if (currentRoundId != null) {
//                attachRoundListener(currentRoundId);
//            }
//        });
//    }
//
//    /**
//     * Attaches a listener to the specific round document identified by the main game listener.
//     * This updates the UI with the round's color and checks if the current user is the spy.
//     * @param roundId The ID of the round document to listen to.
//     */
//    private void attachRoundListener(String roundId) {
//        // Detach any previous round listener to avoid listening to old rounds
//        if (roundListener != null) {
//            roundListener.remove();
//        }
//
//        DocumentReference roundRef = roundsCollectionRef.document(roundId);
//        roundListener = roundRef.addSnapshotListener((roundSnapshot, e) -> {
//            if (e != null) {
//                Log.w(TAG, "Round listen failed for " + roundId, e);
//                return;
//            }
//            if (roundSnapshot == null || !roundSnapshot.exists()) {
//                Log.w(TAG, "Round document " + roundId + " does not exist.");
//                return;
//            }
//
//            String spyId = roundSnapshot.getString("spy");
//            if (spyId != null && spyId.equals(currentUserId)) {
//                Log.d(TAG, "User is the spy for this round. Switching to Spy activity.");
//                // The current user is the spy, so switch to the ISpySpyActivity
//                Intent intent_to_spy = new Intent(ISpyGuessActivity.this, ISpySpyActivity.class);
//                intent_to_spy.putExtra("game_id", gameId);
//                intent_to_spy.putExtra("trip_id", tripId);
//                intent_to_spy.putExtra("round_id", roundId);
//                startActivity(intent_to_spy);
//                finish();
//                return;
//            }
//
//            String color = roundSnapshot.getString("color");
//            if (color != null && !color.isEmpty()) {
//                updateColorUI(color);
//            } else {
//                // Handle the case where the spy hasn't chosen a color yet
//                currentColorTextView.setText("Spy is choosing...");
//                currentColorTextView.setBackgroundColor(getResources().getColor(android.R.color.transparent));
//            }
//        });
//    }
//
//    /**
//     * Attaches a listener specifically for the user's score to update the score TextView.
//     */
//    private void attachScoreListener() {
//        if (gameRef == null) return;
//        scoreListener = gameRef.addSnapshotListener((documentSnapshot, e) -> {
//            if (e != null) {
//                Log.w(TAG, "Score listen failed.", e);
//                return;
//            }
//            if (documentSnapshot != null && documentSnapshot.exists()) {
//                // Use dot notation to access the nested field in the playerScores map
//                Long userScore = documentSnapshot.getLong("playerScores." + currentUserId);
//                if (userScore != null) {
//                    currentScoreTextView.setText(String.valueOf(userScore));
//                } else {
//                    currentScoreTextView.setText("0"); // User might not be in the map yet
//                }
//            }
//        });
//    }
//
//    private void setupClickListeners() {
//        submitGuessBtn.setOnClickListener(v -> {
//            String guessText = guessEditText.getText().toString();
//            if (!guessText.isEmpty()){
//                game.submitGuess(new Guess(guessText, currentUserId, currentUserName));
//                game.submitGuess(new Guess(guessText, currentUserId, currentUserName));
//                Toast.makeText(context, "Guess submitted: " + guessText, Toast.LENGTH_SHORT).show();
//                guessEditText.setText("");
//            } else {
//                Toast.makeText(context, "You must type a guess to submit.", Toast.LENGTH_SHORT).show();
//            }
//        });
//    }
//
//    /**
//     * Navigates to the game over screen and clears the activity stack.
//     */
//    private void navigateToGameOver() {
//        Intent intent_game_over = new Intent(ISpyGuessActivity.this, MainActivity.class);
//        intent_game_over.putExtra("game_id", gameId);
//        intent_game_over.putExtra("trip_id", tripId);
//        intent_game_over.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
//        startActivity(intent_game_over);
//        finish();
//    }
//
//    /**
//     * Helper method to update the color TextView and its background.
//     * @param color The color string (e.g., "red", "blue").
//     */
//    private void updateColorUI(String color) {
//        currentColorTextView.setText(color);
//        int colorResId;
//        switch (color.toLowerCase()) {
//            case "red": colorResId = R.color.red; break;
//            case "orange": colorResId = R.color.orange; break;
//            case "yellow": colorResId = R.color.yellow; break;
//            case "green": colorResId = R.color.green; break;
//            case "blue": colorResId = R.color.blue; break;
//            case "purple": colorResId = R.color.purple; break;
//            case "black": colorResId = R.color.black; break;
//            case "white": colorResId = R.color.white; break;
//            case "gray": colorResId = R.color.gray; break;
//            default: colorResId = android.R.color.transparent; break;
//        }
//        currentColorTextView.setBackgroundColor(getResources().getColor(colorResId, getTheme()));
//    }
//
//    @Override
//    protected void onStop() {
//        super.onStop();
//        // It's crucial to remove listeners when the activity is not visible
//        // to prevent memory leaks and unnecessary background processing.
//        if (gameListener != null) {
//            gameListener.remove();
//        }
//        if (roundListener != null) {
//            roundListener.remove();
//        }
//        if (scoreListener != null) {
//            scoreListener.remove();
//        }
//    }
//}

package com.example.arewethereyet.ispy;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

// You no longer need direct Firestore imports here, the ViewModel handles it.
import com.example.arewethereyet.MainActivity;
import com.example.arewethereyet.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;


public class ISpyGuessActivity extends AppCompatActivity {

    private static final String TAG = "ISpyGuessActivity";
    private FirebaseFirestore FIRESTORE;
    private Context context;

    // UI Elements
    private TextView currentColorTextView;
    private TextView currentScoreTextView;
    private EditText guessEditText;
    private Button submitGuessBtn;

    // --- NEW: Renamed for clarity ---
    private ISpyGameViewModel gameViewModel;

    // Firestore References (Still needed for real-time UI listeners)
    private DocumentReference gameRef;
    private CollectionReference roundsCollectionRef;

    // Listener Registrations to prevent memory leaks
    private ListenerRegistration gameListener;
    private ListenerRegistration roundListener;
    private ListenerRegistration scoreListener;

    // Intent data
    private String gameId;
    private String tripId;
    private String driverId;
    private String currentUserId;
    private String currentUserName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.i_spy_guess);
        context = this;

        // --- NEW: Use your GameViewModel ---
        gameViewModel = new ViewModelProvider(this).get(ISpyGameViewModel.class);

        // Initialize Firestore (still needed for listeners)
        FIRESTORE = FirebaseFirestore.getInstance();

        // Get Views
        currentColorTextView = findViewById(R.id.current_color);
        currentScoreTextView = findViewById(R.id.current_score);
        guessEditText = findViewById(R.id.edit_guess);
        submitGuessBtn = findViewById(R.id.button_submit_guess);

        // Get data from the Intent
        Intent intent = getIntent();
        gameId = intent.getStringExtra("game_id");
        tripId = intent.getStringExtra("trip_id");
        driverId = intent.getStringExtra("driver_id");
        currentUserName = intent.getStringExtra("username");

        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            currentUserId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        }

        // Setup Firestore references for listeners
        gameRef = FIRESTORE.collection("i_spy_games").document(gameId);
        roundsCollectionRef = gameRef.collection("rounds");

        // --- NEW: Initialize the ViewModel and observe its state ---
        // This ensures the game controller exists before we try to use it.
        gameViewModel.init(gameId, tripId, driverId);
        gameViewModel.isInitialized().observe(this, isReady -> {
            if (isReady) {
                // It's ready! Now we can safely attach listeners and enable UI.
                Log.d(TAG, "ViewModel is initialized. Attaching listeners.");
                attachGameListener();
                attachScoreListener();
                setupClickListeners();
                submitGuessBtn.setEnabled(true); // Enable button now that it's safe to use
            } else {
                // ViewModel is not ready yet (or failed). Keep UI disabled.
                Log.d(TAG, "ViewModel not yet initialized. Waiting...");
                submitGuessBtn.setEnabled(false); // Disable button to prevent crashes
            }
        });
    }

    /**
     * The primary listener for this activity. It listens to the main game document
     * to detect game-over states and changes to the current round.
     */
    private void attachGameListener() {
        if (gameRef == null) return;
        // Avoid re-attaching if already attached
        if (gameListener != null) gameListener.remove();

        gameListener = gameRef.addSnapshotListener((gameSnapshot, e) -> {
            if (e != null) {
                Log.w(TAG, "Game listen failed.", e);
                return;
            }

            if (gameSnapshot == null || !gameSnapshot.exists()) {
                Log.w(TAG, "Game document does not exist.");
                // The game might have been deleted, navigate away.
                navigateToGameOver();
                return;
            }

            Boolean isActive = gameSnapshot.getBoolean("isActive");
            if (isActive != null && !isActive) {
                Log.d(TAG, "Game is no longer active. Navigating to game over screen.");
                navigateToGameOver();
                return;
            }

            String currentRoundId = gameSnapshot.getString("currentRoundId");
            if (currentRoundId != null) {
                attachRoundListener(currentRoundId);
            }
        });
    }

    /**
     * Attaches a listener to the specific round document identified by the main game listener.
     * This updates the UI with the round's color and checks if the current user is the spy.
     * @param roundId The ID of the round document to listen to.
     */
    private void attachRoundListener(String roundId) {
        if (roundListener != null) {
            roundListener.remove();
        }

        DocumentReference roundRef = roundsCollectionRef.document(roundId);
        roundListener = roundRef.addSnapshotListener((roundSnapshot, e) -> {
            if (e != null) {
                Log.w(TAG, "Round listen failed for " + roundId, e);
                return;
            }
            if (roundSnapshot == null || !roundSnapshot.exists()) {
                Log.w(TAG, "Round document " + roundId + " does not exist.");
                return;
            }

            String spyId = roundSnapshot.getString("spy");
            if (spyId != null && spyId.equals(currentUserId)) {
                Log.d(TAG, "User is the spy for this round. Switching to Spy activity.");
                Intent intent_to_spy = new Intent(ISpyGuessActivity.this, ISpySpyActivity.class);
                intent_to_spy.putExtra("game_id", gameId);
                intent_to_spy.putExtra("trip_id", tripId);
                // Pass all necessary extras
                intent_to_spy.putExtra("driver_id", driverId);
                intent_to_spy.putExtra("username", currentUserName);
                startActivity(intent_to_spy);
                finish(); // Finish this activity as we're switching roles
                return;
            }

            String color = roundSnapshot.getString("color");
            Boolean spyHasChosen = roundSnapshot.getBoolean("spyHasChosen");
            if (spyHasChosen != null && spyHasChosen && color != null && !color.isEmpty()) {
                updateColorUI(color);
            } else {
                currentColorTextView.setText("Spy is choosing...");
                currentColorTextView.setBackgroundColor(getResources().getColor(android.R.color.transparent));
            }
        });
    }

    /**
     * Attaches a listener specifically for the user's score to update the score TextView.
     */
    private void attachScoreListener() {
        if (gameRef == null) return;
        if (scoreListener != null) scoreListener.remove();

        scoreListener = gameRef.addSnapshotListener((documentSnapshot, e) -> {
            if (e != null) {
                Log.w(TAG, "Score listen failed.", e);
                return;
            }
            if (documentSnapshot != null && documentSnapshot.exists()) {
                Long userScore = documentSnapshot.getLong("playerScores." + currentUserId);
                currentScoreTextView.setText(userScore != null ? String.valueOf(userScore) : "0");
            }
        });
    }

    private void setupClickListeners() {
        submitGuessBtn.setOnClickListener(v -> {
            String guessText = guessEditText.getText().toString().trim();
            if (!guessText.isEmpty()){
                // --- NEW: Get controller from ViewModel and call submitGuess ---
                ISpyGameController controller = gameViewModel.getGameController();
                if (controller != null) {
                    controller.submitGuess(new Guess(guessText, currentUserId, currentUserName));
                    Toast.makeText(context, "Guess submitted: " + guessText, Toast.LENGTH_SHORT).show();
                    guessEditText.setText("");
                } else {
                    // This can happen if the button is clicked before the ViewModel is ready
                    Toast.makeText(context, "Game not ready, please wait.", Toast.LENGTH_SHORT).show();
                }
            } else {
                Toast.makeText(context, "You must type a guess to submit.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    /**
     * Navigates to the game over screen and clears the activity stack.
     */
    private void navigateToGameOver() {
        Intent intent_game_over = new Intent(ISpyGuessActivity.this, MainActivity.class);
        intent_game_over.putExtra("game_id", gameId);
        intent_game_over.putExtra("trip_id", tripId);
        intent_game_over.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent_game_over);
        finish();
    }

    /**
     * Helper method to update the color TextView and its background.
     * @param color The color string (e.g., "red", "blue").
     */
    private void updateColorUI(String color) {
        currentColorTextView.setText(color);
        int colorResId;
        switch (color.toLowerCase()) {
            case "red": colorResId = R.color.red; break;
            case "orange": colorResId = R.color.orange; break;
            case "yellow": colorResId = R.color.yellow; break;
            case "green": colorResId = R.color.green; break;
            case "blue": colorResId = R.color.blue; break;
            case "purple": colorResId = R.color.purple; break;
            case "black": colorResId = R.color.black; break;
            case "white": colorResId = R.color.white; break;
            case "gray": colorResId = R.color.gray; break;
            default: colorResId = android.R.color.transparent; break;
        }
        currentColorTextView.setBackgroundColor(getResources().getColor(colorResId, getTheme()));
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (gameListener != null) {
            gameListener.remove();
        }
        if (roundListener != null) {
            roundListener.remove();
        }
        if (scoreListener != null) {
            scoreListener.remove();
        }
    }
}
