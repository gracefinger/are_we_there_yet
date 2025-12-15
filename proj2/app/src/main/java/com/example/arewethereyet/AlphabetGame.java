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
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

public class AlphabetGame extends AppCompatActivity {

    private TextView currentLetterText, currentGuessText, lengthText;
    private TextView topWordsLabel, firstPlaceText, secondPlaceText, thirdPlaceText;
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
    private final int ROUND_RESULT_DELAY = 3000; // 3 seconds to show results
    private Handler handler = new Handler();
    private Runnable progressRunnable;
    private long roundStartTime;

    // Track if game is finishing to prevent auto-restart
    private boolean isFinishing = false;
    private ListenerRegistration gameStateListener;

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

        // Debug logging
        Log.d("AlphabetGame", "=== ALPHABET GAME STARTING ===");
        Log.d("AlphabetGame", "game_id from intent: " + gameId);
        Log.d("AlphabetGame", "trip_code from intent: " + tripCode);
        Log.d("AlphabetGame", "user_id from intent: " + currentUserId);
        Log.d("AlphabetGame", "username from intent: " + currentUsername);

        // Initialize UI elements
        currentLetterText = findViewById(R.id.currentLetterText);
        currentGuessText = findViewById(R.id.currentGuessText);
        lengthText = findViewById(R.id.lengthText);
        wordInput = findViewById(R.id.wordInput);
        submitButton = findViewById(R.id.submitButton);
        roundProgressBar = findViewById(R.id.roundProgressBar);

        // Initialize top words display
        topWordsLabel = findViewById(R.id.topWordsLabel);
        firstPlaceText = findViewById(R.id.firstPlaceText);
        secondPlaceText = findViewById(R.id.secondPlaceText);
        thirdPlaceText = findViewById(R.id.thirdPlaceText);

        loadDictionary();
        loadTripScore();

        // Listen to the alphabet_games collection
        setupGameStateListener();

        submitButton.setOnClickListener(this::onSubmitClick);
    }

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
                        hideTopWords(); // Hide top words at start of new round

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

    private void startRound() {
        currentLetterText.setText(String.valueOf(currentLetter));
        roundProgressBar.setProgress(100);
        startNewRoundTimer();
    }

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

    private void updateLongestWordDisplay() {
        currentGuessText.setText(longestWord.isEmpty() ? "---" : longestWord);
    }

    private void updateLengthDisplay(int length) {
        lengthText.setText(String.valueOf(length));
    }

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

    private void endRound() {
        if (isFinishing) return;

        handler.removeCallbacks(progressRunnable);

        DocumentReference gameRef = db.collection("alphabet_games").document(gameId);

        // Save round result first
        saveRoundResult(longestWord, roundNumber, () -> {
            // Get and show top words
            getTopWordsForRound(roundNumber, topWords -> {
                runOnUiThread(() -> {
                    // Display top words
                    showTopWords(topWords);

                    String winningWord = longestWord.isEmpty() ? "None" : longestWord;
                    Toast.makeText(AlphabetGame.this, "Round " + roundNumber + " over!", Toast.LENGTH_LONG).show();

                    // Disable input during results display
                    submitButton.setEnabled(false);
                    wordInput.setEnabled(false);

                    // Wait 3 seconds before proceeding
                    handler.postDelayed(() -> {
                        if (roundNumber >= TOTAL_ROUNDS) {
                            // Final round
                            isFinishing = true;
                            gameRef.update("isActive", false)
                                    .addOnSuccessListener(aVoid -> {
                                        db.collection("trips").document(tripCode).update("active_game", null)
                                                .addOnSuccessListener(aVoid2 -> gameOver())
                                                .addOnFailureListener(e -> gameOver());
                                    })
                                    .addOnFailureListener(e -> gameOver());
                        } else {
                            // Update game state for next round
                            updateGameStateForNextRound(gameRef);
                        }
                    }, ROUND_RESULT_DELAY);
                });
            });
        });
    }

    private void updateGameStateForNextRound(DocumentReference gameRef) {
        gameRef.get().addOnSuccessListener(snapshot -> {
            if (snapshot.exists()) {
                String lettersUsed = snapshot.getString("lettersUsed");
                if (lettersUsed == null) lettersUsed = "";

                // Get next letter
                List<Character> allLetters = new ArrayList<>(Arrays.asList(
                        'A','B','C','D','E','F','G','H','I','J','K','L','M',
                        'N','O','P','Q','R','S','T','U','V','W','X','Y','Z'
                ));

                for (char used : lettersUsed.toCharArray()) {
                    allLetters.remove(Character.valueOf(used));
                }

                if (!allLetters.isEmpty()) {
                    Collections.shuffle(allLetters);
                    char nextLetter = allLetters.get(0);
                    int nextRound = roundNumber + 1;

                    // Update Firestore
                    Map<String, Object> updates = new HashMap<>();
                    updates.put("currentLetter", String.valueOf(nextLetter));
                    updates.put("currentRound", nextRound);
                    updates.put("lettersUsed", lettersUsed + nextLetter);
                    updates.put("lastUpdated", FieldValue.serverTimestamp());

                    gameRef.update(updates).addOnSuccessListener(aVoid -> {
                        Log.d("AlphabetGame", "Game state updated for round " + nextRound);
                        // The listener will handle the rest
                    }).addOnFailureListener(e -> {
                        Log.e("AlphabetGame", "Failed to update: " + e.getMessage());
                        // Still re-enable input
                        runOnUiThread(() -> {
                            submitButton.setEnabled(true);
                            wordInput.setEnabled(true);
                        });
                    });
                } else {
                    gameOver();
                }
            }
        });
    }

    private void prepareNextRound(DocumentReference gameRef) {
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
                        Log.d("AlphabetGame", "Round " + roundNumber + " ended, moving to round " + nextRound);

                        // Re-enable input for next round
                        runOnUiThread(() -> {
                            submitButton.setEnabled(true);
                            wordInput.setEnabled(true);
                            wordInput.requestFocus();
                        });
                    }).addOnFailureListener(e -> {
                        Toast.makeText(this, "Failed to update game state", Toast.LENGTH_LONG).show();
                        // Still re-enable input
                        runOnUiThread(() -> {
                            submitButton.setEnabled(true);
                            wordInput.setEnabled(true);
                        });
                    });
                } else {
                    Toast.makeText(this, "No more letters available!", Toast.LENGTH_LONG).show();
                    gameOver();
                }
            }
        });
    }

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

    private void getTopWordsForRound(int round, OnTopWordsListener listener) {
        db.collection("alphabet_guesses")
                .whereEqualTo("gameId", gameId)
                .whereEqualTo("round", round)
                .get()
                .addOnSuccessListener(snapshot -> {
                    List<WordScore> wordScores = new ArrayList<>();

                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        String word = doc.getString("guess");
                        String playerName = doc.getString("playerName");

                        if (word != null && playerName != null) {
                            wordScores.add(new WordScore(word, playerName, word.length()));
                        }
                    }

                    // Sort by word length (descending)
                    Collections.sort(wordScores, new Comparator<WordScore>() {
                        @Override
                        public int compare(WordScore ws1, WordScore ws2) {
                            return Integer.compare(ws2.length, ws1.length);
                        }
                    });

                    // Take top 3 (or fewer if less than 3)
                    List<WordScore> topWords = new ArrayList<>();
                    int count = Math.min(3, wordScores.size());
                    for (int i = 0; i < count; i++) {
                        topWords.add(wordScores.get(i));
                    }

                    listener.onTopWordsReady(topWords);
                })
                .addOnFailureListener(e -> {
                    Log.e("AlphabetGame", "Error getting top words: " + e.getMessage());
                    listener.onTopWordsReady(new ArrayList<>());
                });
    }

    private void showTopWords(List<WordScore> topWords) {
        runOnUiThread(() -> {
            // Reset all text views
            topWordsLabel.setVisibility(View.VISIBLE);
            firstPlaceText.setVisibility(View.VISIBLE);
            secondPlaceText.setVisibility(View.VISIBLE);
            thirdPlaceText.setVisibility(View.VISIBLE);

            // Set default text
            firstPlaceText.setText("1. ---");
            secondPlaceText.setText("2. ---");
            thirdPlaceText.setText("3. ---");

            // Fill with actual data
            if (topWords.size() > 0) {
                firstPlaceText.setText("1. " + topWords.get(0).word + " - " + topWords.get(0).player);
            }
            if (topWords.size() > 1) {
                secondPlaceText.setText("2. " + topWords.get(1).word + " - " + topWords.get(1).player);
            }
            if (topWords.size() > 2) {
                thirdPlaceText.setText("3. " + topWords.get(2).word + " - " + topWords.get(2).player);
            }

            // Hide empty places
            if (topWords.size() < 3) {
                thirdPlaceText.setVisibility(View.GONE);
            }
            if (topWords.size() < 2) {
                secondPlaceText.setVisibility(View.GONE);
            }
            if (topWords.size() < 1) {
                topWordsLabel.setVisibility(View.GONE);
                firstPlaceText.setVisibility(View.GONE);
            }
        });
    }

    private void hideTopWords() {
        runOnUiThread(() -> {
            topWordsLabel.setVisibility(View.GONE);
            firstPlaceText.setVisibility(View.GONE);
            secondPlaceText.setVisibility(View.GONE);
            thirdPlaceText.setVisibility(View.GONE);
        });
    }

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

        // Wait 3 seconds to show final results, then return to menu
        handler.postDelayed(() -> {
            // Go back to TripMenuActivity
            Intent intent = new Intent(AlphabetGame.this, TripMenuActivity.class);
            intent.putExtra("tripCode", tripCode);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish(); // Close current activity
        }, ROUND_RESULT_DELAY);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(progressRunnable);
        if (gameStateListener != null) {
            gameStateListener.remove();
        }
    }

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

    interface OnWinnerDeterminedListener {
        void onWinnerDetermined(HashSet<String> winnerWords);
    }

    interface OnTopWordsListener {
        void onTopWordsReady(List<WordScore> topWords);
    }

    // Helper class
    class WordScore {
        String word;
        String player;
        int length;

        WordScore(String word, String player, int length) {
            this.word = word;
            this.player = player;
            this.length = length;
        }
    }
}