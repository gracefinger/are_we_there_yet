package com.example.arewethereyet;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

/**
 * AlphabetGame is a multiplayer word game where players submit words starting with a given letter.
 * The game consists of 5 rounds, each with a different letter. Players earn points for submitting
 * the longest word in each round.
 */
public class AlphabetGame extends AppCompatActivity {

    private TextView currentLetterText, currentGuessText, lengthText;
    private EditText wordInput;
    private Button submitButton;
    private ProgressBar roundProgressBar;

    private FirebaseFirestore db;
    private String currentUserId, tripCode, gameId;
    private String currentUsername;

    private char currentLetter;
    private String longestWord = "";

    private int roundNumber = 1;
    private final int TOTAL_ROUNDS = 5;

    private int score = 0;

    private HashSet<String> dictionary = new HashSet<>();

    private final int ROUND_INTERVAL = 15000;
    private final int PROGRESS_UPDATE_INTERVAL = 100;
    private Handler handler = new Handler();
    private Runnable progressRunnable;
    private long roundStartTime;

    // Track if game is finishing to prevent auto-restart
    private boolean isFinishing = false;
    private ListenerRegistration gameStateListener;

    /**
     * Called when the activity is first created.
     * Initializes the game interface, loads resources, and sets up Firebase listeners.
     *
     * @param savedInstanceState If the activity is being re-initialized after previously
     *                           being shut down then this Bundle contains the data it most
     *                           recently supplied.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.alphabet_game);

        db = FirebaseFirestore.getInstance();
        currentUserId = FirebaseAuth.getInstance().getUid();

        // Get game_id from intent (added by TripMenuActivity)
        Intent intent = getIntent();
        gameId = intent.getStringExtra("game_id");
        tripCode = intent.getStringExtra("trip_code");
        currentUsername = intent.getStringExtra("username");

        if (gameId == null || tripCode == null) {
            Toast.makeText(this, "Error: Missing game information", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        // Setup back button handler
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                // Show confirmation dialog
                new AlertDialog.Builder(AlphabetGame.this)
                        .setTitle("Leave Game")
                        .setMessage("Are you sure you want to leave the Alphabet game?")
                        .setPositiveButton("Yes", (dialog, which) -> {
                            // Clear active_game
                            db.collection("trips").document(tripCode).update("active_game", null);

                            // Go back to TripMenuActivity
                            Intent intent = new Intent(AlphabetGame.this, TripMenuActivity.class);
                            intent.putExtra("tripCode", tripCode);
                            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                            startActivity(intent);
                            finish();
                        })
                        .setNegativeButton("No", null)
                        .show();
            }
        });

        // Add this after getting intent extras:
        Log.d("AlphabetGame", "=== ALPHABET GAME STARTING ===");
        Log.d("AlphabetGame", "game_id from intent: " + gameId);
        Log.d("AlphabetGame", "trip_code from intent: " + tripCode);
        Log.d("AlphabetGame", "user_id from intent: " + currentUserId);
        Log.d("AlphabetGame", "username from intent: " + currentUsername);

// Check if we have all required data
        if (gameId == null) {
            Log.e("AlphabetGame", "✗ game_id is NULL!");
            Toast.makeText(this, "Error: Missing game ID", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        if (tripCode == null) {
            Log.e("AlphabetGame", "✗ trip_code is NULL!");
            Toast.makeText(this, "Error: Missing trip code", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        Log.d("AlphabetGame", "✓ All required data present");

        currentLetterText = findViewById(R.id.currentLetterText);
        currentGuessText = findViewById(R.id.currentGuessText);
        lengthText = findViewById(R.id.lengthText);
        wordInput = findViewById(R.id.wordInput);
        submitButton = findViewById(R.id.submitButton);
        roundProgressBar = findViewById(R.id.roundProgressBar);

        loadDictionary();
        loadTripScore();

        // Listen to the alphabet_games collection
        setupGameStateListener();

        submitButton.setOnClickListener(this::onSubmitClick);
    }

    /**
     * Loads the dictionary from the raw resource file into a HashSet for quick word validation.
     * The dictionary file should contain one word per line in lowercase.
     */
    private void loadDictionary() {
        try {
            InputStream is = getResources().openRawResource(R.raw.words);
            BufferedReader reader = new BufferedReader(new InputStreamReader(is));
            String line;
            while ((line = reader.readLine()) != null) {
                dictionary.add(line.trim().toLowerCase());
            }
            reader.close();
            is.close();
        } catch (Exception e) {
            Toast.makeText(this, "ERROR loading dictionary", Toast.LENGTH_LONG).show();
        }
    }

    /**
     * Loads the player's current score from the trip document in Firestore.
     * Displays the starting score to the player.
     */
    private void loadTripScore() {
        DocumentReference dr = db.collection("trips").document(tripCode);
        dr.get().addOnSuccessListener(documentSnapshot -> {
            if (documentSnapshot.exists()) {
                Map<String, Object> nestedMap = (Map<String, Object>) documentSnapshot.get("tripScores");
                if (nestedMap != null && nestedMap.containsKey(currentUserId)) {
                    Long longScore = (Long) nestedMap.get(currentUserId);
                    score = longScore.intValue();
                }
                Toast.makeText(AlphabetGame.this, "Starting score: " + score, Toast.LENGTH_LONG).show();
            }
        }).addOnFailureListener(e -> Log.w("FirestoreData", "Error getting trip document", e));
    }

    /**
     * Sets up a Firestore snapshot listener to monitor changes to the game state.
     * This listener updates the UI when the current letter or round changes,
     * and handles game termination when the game is marked as inactive.
     */
    private void setupGameStateListener() {
        DocumentReference gameRef = db.collection("alphabet_games").document(gameId);

        gameStateListener = gameRef.addSnapshotListener((snapshot, error) -> {
            if (error != null) {
                Toast.makeText(this, "Error listening to game: " + error.getMessage(), Toast.LENGTH_LONG).show();
                return;
            }

            if (snapshot != null && snapshot.exists()) {
                String letter = snapshot.getString("currentLetter");
                Long currentRound = snapshot.getLong("currentRound");
                Long totalRounds = snapshot.getLong("totalRounds");
                Boolean isActive = snapshot.getBoolean("isActive");

                if (letter != null && currentRound != null) {
                    char newLetter = letter.charAt(0);
                    int newRound = currentRound.intValue();

                    // Check if round or letter changed
                    if (newLetter != currentLetter || newRound != roundNumber) {
                        currentLetter = newLetter;
                        roundNumber = newRound;

                        // Reset for new round
                        longestWord = "";
                        updateLongestWordDisplay();
                        updateLengthDisplay(0);
                        wordInput.setText("");

                        // Update UI
                        currentLetterText.setText(String.valueOf(currentLetter));

                        // Check if game is over
                        if (!isActive || roundNumber > totalRounds) {
                            gameOver();
                            return;
                        }

                        // Start timer for new round
                        if (roundStartTime == 0) {
                            startRound();
                        } else {
                            // Restart timer for existing round
                            roundStartTime = System.currentTimeMillis();
                        }
                    }
                }
            } else {
                // Game document doesn't exist - might have been deleted
                Toast.makeText(this, "Game no longer exists", Toast.LENGTH_LONG).show();
                finish();
            }
        });
    }

    /**
     * Starts a new round by updating the UI and starting the round timer.
     */
    private void startRound() {
        currentLetterText.setText(String.valueOf(currentLetter));
        roundProgressBar.setProgress(100);
        startNewRoundTimer();
    }

    /**
     * Handles the submit button click event.
     * Validates the submitted word and saves it if valid.
     *
     * @param v The view that was clicked (the submit button)
     */
    public void onSubmitClick(View v) {
        String word = wordInput.getText().toString().trim().toLowerCase();

        if (word.isEmpty()) {
            Toast.makeText(this, "Enter a word.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (Character.toUpperCase(word.charAt(0)) != currentLetter) {
            Toast.makeText(this, "Word must start with " + currentLetter, Toast.LENGTH_SHORT).show();
            return;
        }

        if (!dictionary.contains(word)) {
            Toast.makeText(this, "Not a real word.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (word.length() > longestWord.length()) {
            longestWord = word;
            Toast.makeText(this, "New longest word!", Toast.LENGTH_SHORT).show();
            updateLongestWordDisplay();
        } else {
            Toast.makeText(this, "Word accepted!", Toast.LENGTH_SHORT).show();
        }

        updateLengthDisplay(longestWord.length());
        wordInput.setText("");

        saveGuess(word);
    }

    /**
     * Updates the display showing the player's current longest word for this round.
     */
    private void updateLongestWordDisplay() {
        currentGuessText.setText(longestWord.isEmpty() ? "---" : longestWord);
    }

    /**
     * Updates the display showing the length of the player's current longest word.
     *
     * @param length The length of the current longest word
     */
    private void updateLengthDisplay(int length) {
        lengthText.setText(String.valueOf(length));
    }

    /**
     * Starts a new round timer that counts down from ROUND_INTERVAL (15 seconds).
     * Updates the progress bar in real-time and triggers endRound() when time expires.
     */
    private void startNewRoundTimer() {
        handler.removeCallbacks(progressRunnable);

        roundStartTime = System.currentTimeMillis();

        progressRunnable = new Runnable() {
            @Override
            public void run() {
                long elapsed = System.currentTimeMillis() - roundStartTime;
                int progress = 100 - (int) ((elapsed * 100) / ROUND_INTERVAL);
                if (progress < 0) progress = 0;
                roundProgressBar.setProgress(progress);

                if (elapsed >= ROUND_INTERVAL) {
                    endRound();
                } else {
                    handler.postDelayed(this, PROGRESS_UPDATE_INTERVAL);
                }
            }
        };

        handler.post(progressRunnable);
    }

    /**
     * Ends the current round when the timer expires.
     * Saves the round result, determines winners, and either starts the next round
     * or ends the game if this was the final round.
     */
    private void endRound() {
        if (isFinishing) return;

        handler.removeCallbacks(progressRunnable);

        DocumentReference gameRef = db.collection("alphabet_games").document(gameId);

        // Save round result
        saveRoundResult(longestWord, roundNumber, () -> {
            determineRoundWinner(roundNumber, winnerWords -> {
                String winningWord = longestWord.isEmpty() ? "None" : longestWord;
                Toast.makeText(AlphabetGame.this, "Round " + roundNumber + " over! Longest word: " + winningWord, Toast.LENGTH_LONG).show();

                if (roundNumber >= TOTAL_ROUNDS) {
                    isFinishing = true;
                    // Mark game as inactive
                    gameRef.update("isActive", false)
                            .addOnSuccessListener(aVoid -> {
                                // Clear active_game from trip document
                                db.collection("trips").document(tripCode).update("active_game", null)
                                        .addOnSuccessListener(aVoid2 -> gameOver())
                                        .addOnFailureListener(e -> gameOver());
                            })
                            .addOnFailureListener(e -> gameOver());
                } else {
                    // Get next letter
                    gameRef.get().addOnSuccessListener(snapshot -> {
                        if (snapshot.exists()) {
                            String lettersUsed = snapshot.getString("lettersUsed");
                            if (lettersUsed == null) lettersUsed = "";

                            // Create list of all letters and remove used ones
                            List<Character> allLetters = new ArrayList<>(Arrays.asList(
                                    'A','B','C','D','E','F','G','H','I','J','K','L','M',
                                    'N','O','P','Q','R','S','T','U','V','W','X','Y','Z'
                            ));

                            // Remove used letters
                            for (char used : lettersUsed.toCharArray()) {
                                allLetters.remove(Character.valueOf(used));
                            }

                            if (!allLetters.isEmpty()) {
                                Collections.shuffle(allLetters);
                                char nextLetter = allLetters.get(0);

                                int nextRound = roundNumber + 1;
                                String updatedLettersUsed = lettersUsed + nextLetter;

                                // Update game state in Firestore
                                Map<String, Object> updates = new HashMap<>();
                                updates.put("currentLetter", String.valueOf(nextLetter));
                                updates.put("currentRound", nextRound);
                                updates.put("lettersUsed", updatedLettersUsed);
                                updates.put("lastUpdated", FieldValue.serverTimestamp());

                                gameRef.update(updates).addOnSuccessListener(aVoid -> {
                                    // Round will restart via the snapshot listener
                                    Log.d("AlphabetGame", "Round " + roundNumber + " ended, moving to round " + nextRound);
                                }).addOnFailureListener(e -> {
                                    Toast.makeText(this, "Failed to update game state", Toast.LENGTH_LONG).show();
                                });
                            } else {
                                Toast.makeText(this, "No more letters available!", Toast.LENGTH_LONG).show();
                                gameOver();
                            }
                        }
                    });
                }
            });
        });
    }

    /**
     * Saves a player's word guess to Firestore.
     *
     * @param word The word to save
     */
    private void saveGuess(String word) {
        Map<String, Object> data = new HashMap<>();
        data.put("player", currentUserId);
        data.put("playerName", currentUsername);
        data.put("guess", word);
        data.put("timestamp", Timestamp.now());
        data.put("tripCode", tripCode);
        data.put("gameId", gameId);
        data.put("round", roundNumber);

        db.collection("alphabet_guesses")
                .add(data)
                .addOnSuccessListener(documentReference -> Log.d("AlphabetGame", "Guess saved"))
                .addOnFailureListener(e -> Toast.makeText(this, "ERROR: could not save guess", Toast.LENGTH_LONG).show());
    }

    /**
     * Saves the player's final word for the round to Firestore.
     * This is called at the end of each round to record the player's longest word.
     *
     * @param longestWord The player's longest word for this round
     * @param round The round number
     * @param onComplete Callback to execute after the save operation completes
     */
    private void saveRoundResult(String longestWord, int round, Runnable onComplete) {
        Map<String, Object> data = new HashMap<>();
        data.put("player", currentUserId);
        data.put("playerName", currentUsername);
        data.put("guess", longestWord);
        data.put("timestamp", Timestamp.now());
        data.put("tripCode", tripCode);
        data.put("gameId", gameId);
        data.put("round", round);

        db.collection("alphabet_guesses")
                .add(data)
                .addOnSuccessListener(aVoid -> onComplete.run())
                .addOnFailureListener(e -> Toast.makeText(this, "ERROR: could not save round result", Toast.LENGTH_LONG).show());
    }

    /**
     * Determines the winner(s) of a round by finding the player(s) with the longest word.
     * Awards 3 points to each winner.
     *
     * @param round The round number to determine winners for
     * @param listener Callback to receive the set of winning player IDs
     */
    private void determineRoundWinner(int round, OnWinnerDeterminedListener listener) {
        db.collection("alphabet_guesses")
                .whereEqualTo("gameId", gameId)
                .whereEqualTo("round", round)
                .get()
                .addOnSuccessListener(snapshot -> {
                    int bestLength = -1;
                    Timestamp bestTime = null;
                    HashSet<String> winners = new HashSet<>();

                    for (DocumentSnapshot doc : snapshot) {
                        String word = doc.getString("guess");
                        if (word == null) continue;
                        int len = word.length();
                        Timestamp t = doc.getTimestamp("timestamp");
                        if (t == null) t = Timestamp.now();

                        if (len > bestLength) {
                            bestLength = len;
                            bestTime = t;
                            winners.clear();
                            winners.add(doc.getString("player"));
                        } else if (len == bestLength) {
                            winners.add(doc.getString("player"));
                        }
                    }

                    // Update scores
                    for (String uid : winners) {
                        AlphabetGame.addPointsToTrip(tripCode, uid, 3);
                        if (uid.equals(currentUserId)) score += 3;
                    }

                    listener.onWinnerDetermined(snapshot.isEmpty() ? new HashSet<>() : winners);
                })
                .addOnFailureListener(e -> listener.onWinnerDetermined(new HashSet<>()));
    }

    /**
     * Ends the game and returns to the TripMenuActivity.
     * Clears the active_game field from the trip document and displays the final score.
     */
    private void gameOver() {
        handler.removeCallbacks(progressRunnable);
        Toast.makeText(this, "Game Over! Final Score: " + score, Toast.LENGTH_LONG).show();

        // Clear any auto-restart flags
        isFinishing = true;

        // Clear the active_game from trip document
        db.collection("trips").document(tripCode).update("active_game", null)
                .addOnSuccessListener(aVoid -> {
                    Log.d("AlphabetGame", "✓ Cleared active_game from trip");
                })
                .addOnFailureListener(e -> {
                    Log.e("AlphabetGame", "✗ Failed to clear active_game", e);
                });

        // Add delay before returning to trip menu
        new Handler().postDelayed(() -> {
            // Go back to TripMenuActivity
            Intent intent = new Intent(AlphabetGame.this, TripMenuActivity.class);
            intent.putExtra("tripCode", tripCode);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish(); // Close current activity
        }, 2000);
    }

    /**
     * Cleans up resources when the activity is destroyed.
     * Removes the timer handler callbacks and the Firestore listener.
     */
    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(progressRunnable);
        if (gameStateListener != null) {
            gameStateListener.remove();
        }
    }

    /**
     * Adds points to a player's score in both the trip scores and global user scores.
     * This is a static method that can be called from anywhere in the app.
     *
     * @param tripCode The trip code identifier
     * @param userId The user ID to award points to
     * @param points The number of points to add
     */
    public static void addPointsToTrip(String tripCode, String userId, int points) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        db.collection("trips").document(tripCode)
                .update("tripScores." + userId, FieldValue.increment(points))
                .addOnSuccessListener(aVoid -> Log.d("AlphabetGame", "Score updated for " + userId))
                .addOnFailureListener(e -> Log.e("AlphabetGame", "Failed to update score: " + e.getMessage()));

        db.collection("users").document(userId)
                .update("globalScore", FieldValue.increment(points))
                .addOnSuccessListener(aVoid -> Log.d("AlphabetGame", "Global score updated for " + userId))
                .addOnFailureListener(e -> Log.e("AlphabetGame", "Failed to update global score: " + e.getMessage()));
    }

    /**
     * Listener interface for receiving round winner determination results.
     */
    interface OnWinnerDeterminedListener {
        /**
         * Called when round winners have been determined.
         *
         * @param winnerWords A set of player IDs who won the round (submitted the longest word)
         */
        void onWinnerDetermined(HashSet<String> winnerWords);
    }


}