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
    private ISpyGameController game;
    private Context context;

    // UI Elements
    private TextView currentColorTextView;
    private TextView currentScoreTextView;
    private EditText guessEditText;
    private Button submitGuessBtn;
    private Button goToSpyBtn;

    // Firestore References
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

        // Initialize Firestore
        FIRESTORE = FirebaseFirestore.getInstance();

        // Get Views
        currentColorTextView = findViewById(R.id.current_color);
        currentScoreTextView = findViewById(R.id.current_score);
        guessEditText = findViewById(R.id.edit_guess);
        submitGuessBtn = findViewById(R.id.button_submit_guess);
        goToSpyBtn = findViewById(R.id.button_go_to_spy); // This button might be for debugging

        // Get data from the Intent
        Intent intent = getIntent();
        gameId = intent.getStringExtra("game_id");
        tripId = intent.getStringExtra("trip_id");
        driverId = intent.getStringExtra("driver_id");

        // Use the real user ID from FirebaseAuth
        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            currentUserId = FirebaseAuth.getInstance().getCurrentUser().getUid();
            currentUserName = FirebaseAuth.getInstance().getCurrentUser().getDisplayName();
        } else {
            // This is a fallback for testing. In a real app, you might want to
            // redirect to the login screen if the user is not authenticated.
            currentUserId = "test";
            currentUserName = "Test User";
            Log.w(TAG, "FirebaseAuth user is null. Using fallback ID 'test'.");
        }


        // Setup Firestore references
        gameRef = FIRESTORE.collection("i_spy_games").document(gameId);
        roundsCollectionRef = gameRef.collection("rounds");

        // Instantiate the game controller. It handles its own initialization logic.
        game = new ISpyGameController(gameId, tripId, driverId);

        // This is now the main listener that drives the activity's UI
        attachGameListener();
        attachScoreListener();

        // Setup button click listeners
        setupClickListeners();
    }

    /**
     * The primary listener for this activity. It listens to the main game document
     * to detect game-over states and changes to the current round.
     */
    private void attachGameListener() {
        if (gameRef == null) return;

        gameListener = gameRef.addSnapshotListener((gameSnapshot, e) -> {
            if (e != null) {
                Log.w(TAG, "Game listen failed.", e);
                return;
            }

            if (gameSnapshot == null || !gameSnapshot.exists()) {
                Log.w(TAG, "Game document does not exist.");
                // Optionally handle this case, maybe by finishing the activity
                return;
            }

            // 1. Check if the game is over
            Boolean isActive = gameSnapshot.getBoolean("isActive");
            if (isActive != null && !isActive) {
                Log.d(TAG, "Game is no longer active. Navigating to game over screen.");
                navigateToGameOver();
                return; // Stop processing if the game is over
            }

            // 2. Get the current round ID and listen to it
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
        // Detach any previous round listener to avoid listening to old rounds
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

            // A. Check if the current user is the spy for this round
            String spyId = roundSnapshot.getString("spy");
            if (spyId != null && spyId.equals(currentUserId)) {
                Log.d(TAG, "User is the spy for this round. Switching to Spy activity.");
                // The current user is the spy, so switch to the ISpySpyActivity
                Intent intent_to_spy = new Intent(ISpyGuessActivity.this, ISpySpyActivity.class);
                intent_to_spy.putExtra("game_id", gameId);
                intent_to_spy.putExtra("trip_id", tripId);
                intent_to_spy.putExtra("round_id", roundId); // Pass the current round ID
                startActivity(intent_to_spy);
                finish(); // Close this guess activity
                return;
            }

            // B. Update the color on the screen
            String color = roundSnapshot.getString("color");
            if (color != null && !color.isEmpty()) {
                updateColorUI(color);
            } else {
                // Handle the case where the spy hasn't chosen a color yet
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
        scoreListener = gameRef.addSnapshotListener((documentSnapshot, e) -> {
            if (e != null) {
                Log.w(TAG, "Score listen failed.", e);
                return;
            }
            if (documentSnapshot != null && documentSnapshot.exists()) {
                // Use dot notation to access the nested field in the playerScores map
                Long userScore = documentSnapshot.getLong("playerScores." + currentUserId);
                if (userScore != null) {
                    currentScoreTextView.setText(String.valueOf(userScore));
                } else {
                    currentScoreTextView.setText("0"); // User might not be in the map yet
                }
            }
        });
    }

    private void setupClickListeners() {
        submitGuessBtn.setOnClickListener(v -> {
            String guessText = guessEditText.getText().toString();
            if (!guessText.isEmpty()){
                game.submitGuess(new Guess(guessText, currentUserId, currentUserName));
                Toast.makeText(context, "Guess submitted: " + guessText, Toast.LENGTH_SHORT).show();
                guessEditText.setText("");
            } else {
                Toast.makeText(context, "You must type a guess to submit.", Toast.LENGTH_SHORT).show();
            }
        });

        // This button seems to be for debugging, leaving its original functionality
        goToSpyBtn.setOnClickListener(view -> {
            Intent intent = new Intent(ISpyGuessActivity.this, ISpySpyActivity.class);
            intent.putExtra("game_id", gameId);
            intent.putExtra("trip_id", tripId);
            startActivity(intent);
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
        // It's crucial to remove listeners when the activity is not visible
        // to prevent memory leaks and unnecessary background processing.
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
