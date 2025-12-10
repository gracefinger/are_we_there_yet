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

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Random;

public class AlphabetGame extends AppCompatActivity {

    private TextView currentLetterText, currentGuessText, lengthText;
    private EditText wordInput;
    private Button submitButton;
    private ProgressBar roundProgressBar;

    private FirebaseFirestore db;
    private String currentUserId, tripCode;

    private char currentLetter;
    private String longestWord = "";

    private int roundNumber = 1;
    private final int TOTAL_ROUNDS = 5;

    private int score = 0;

    private HashSet<String> dictionary = new HashSet<>();
    private HashSet<Character> usedLetters = new HashSet<>();

    private final int ROUND_INTERVAL = 15000;
    private final int PROGRESS_UPDATE_INTERVAL = 100;
    private Handler handler = new Handler();
    private Runnable progressRunnable;
    private long roundStartTime;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.alphabet_game);

        db = FirebaseFirestore.getInstance();
        currentUserId = FirebaseAuth.getInstance().getUid();

        tripCode = getIntent().getStringExtra("tripCode");

        currentLetterText = findViewById(R.id.currentLetterText);
        currentGuessText = findViewById(R.id.currentGuessText);
        lengthText = findViewById(R.id.lengthText);
        wordInput = findViewById(R.id.wordInput);
        submitButton = findViewById(R.id.submitButton);
        roundProgressBar = findViewById(R.id.roundProgressBar);

        loadDictionary();
        loadTripScore();

        fetchOrInitGameState();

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

    private void fetchOrInitGameState() {
        DocumentReference gameStateRef = db.collection("trips")
                .document(tripCode)
                .collection("alphabetGame")
                .document("state");

        gameStateRef.get().addOnSuccessListener(snapshot -> {
            if (!snapshot.exists()) {
                // First player: initialize game
                currentLetter = generateNewLetter();
                Map<String, Object> state = new HashMap<>();
                state.put("letter", String.valueOf(currentLetter));
                state.put("round", roundNumber);
                gameStateRef.set(state)
                        .addOnSuccessListener(aVoid -> startRound())
                        .addOnFailureListener(e -> Toast.makeText(this, "Failed to init game state", Toast.LENGTH_LONG).show());
//            } else {
//                // Already exists: read current letter and round
//                currentLetter = snapshot.getString("letter").charAt(0);
//                roundNumber = snapshot.getLong("round").intValue();
//                startRound();
//            }

            } else {
                // Already exists: read current letter and round
                String letterStr = snapshot.getString("letter");

                if (letterStr == null || letterStr.isEmpty()) {
                    // Fix corrupted or empty state
                    letterStr = String.valueOf(generateNewLetter());

                    Map<String, Object> fix = new HashMap<>();
                    fix.put("letter", letterStr);
                    gameStateRef.update(fix);
                }

                currentLetter = letterStr.charAt(0);

                Long roundLong = snapshot.getLong("round");
                roundNumber = (roundLong != null ? roundLong.intValue() : 1);

                startRound();
            }

        }).addOnFailureListener(e -> Toast.makeText(this, "Failed to load alphabet game: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    private void startRound() {
        currentLetterText.setText(String.valueOf(currentLetter));
        longestWord = "";
        updateLongestWordDisplay();
        updateLengthDisplay(0);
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
        handler.removeCallbacks(progressRunnable);

        DocumentReference gameStateRef = db.collection("trips")
                .document(tripCode)
                .collection("alphabetGame")
                .document("state");

        // Save round result
        saveRoundResult(longestWord, roundNumber, () -> {
            // Determine winner
            determineRoundWinner(roundNumber, winnerWords -> {
                String winningWord = winnerWords.isEmpty() ? "None" : winnerWords.iterator().next();
                Toast.makeText(AlphabetGame.this, "Round over! Winning word: " + winningWord, Toast.LENGTH_LONG).show();

                if (roundNumber >= TOTAL_ROUNDS) {
                    gameOver();
                } else {
                    roundNumber++;
                    currentLetter = generateNewLetter();
                    Map<String, Object> state = new HashMap<>();
                    state.put("letter", String.valueOf(currentLetter));
                    state.put("round", roundNumber);
                    gameStateRef.set(state);
                    startRound();
                }
            });
        });
    }

    private void saveGuess(String word) {
        Map<String, Object> data = new HashMap<>();
        data.put("player", currentUserId);
        data.put("guess", word);
        data.put("timestamp", Timestamp.now());
        data.put("tripCode", tripCode);

        db.collection("trips")
                .document(tripCode)
                .collection("alphabet_guess")
                .add(data)
                .addOnSuccessListener(documentReference -> Log.d("AlphabetGame", "Guess saved"))
                .addOnFailureListener(e -> Toast.makeText(this, "ERROR: could not save guess", Toast.LENGTH_LONG).show());
    }

    private void saveRoundResult(String longestWord, int round, Runnable onComplete) {
        Map<String, Object> data = new HashMap<>();
        data.put("player", currentUserId);
        data.put("guess", longestWord);
        data.put("timestamp", Timestamp.now());
        data.put("tripCode", tripCode);
        data.put("round", round);

        db.collection("trips")
                .document(tripCode)
                .collection("alphabet_guess")
                .add(data)
                .addOnSuccessListener(aVoid -> onComplete.run())
                .addOnFailureListener(e -> Toast.makeText(this, "ERROR: could not save round result", Toast.LENGTH_LONG).show());
    }

    private void determineRoundWinner(int round, OnWinnerDeterminedListener listener) {
        db.collection("trips")
                .document(tripCode)
                .collection("alphabet_guess")
                .whereEqualTo("tripCode", tripCode)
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

    private void gameOver() {
        handler.removeCallbacks(progressRunnable);
        Toast.makeText(this, "Game Over! Final Score: " + score, Toast.LENGTH_LONG).show();
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(progressRunnable);
    }

    private char generateNewLetter() {
        Random random = new Random();
        char letter;
        do {
            letter = (char) ('A' + random.nextInt(26));
        } while (usedLetters.contains(letter));
        usedLetters.add(letter);
        return letter;
    }

    public static void addPointsToTrip(String tripCode, String userId, int points) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        db.collection("trips").document(tripCode)
                .update("tripScores." + userId, com.google.firebase.firestore.FieldValue.increment(points))
                .addOnSuccessListener(aVoid -> Log.d("AlphabetGame", "Score updated for " + userId))
                .addOnFailureListener(e -> Log.e("AlphabetGame", "Failed to update score: " + e.getMessage()));

        db.collection("users").document(userId)
                .update("globalScore", com.google.firebase.firestore.FieldValue.increment(points))
                .addOnSuccessListener(aVoid -> Log.d("AlphabetGame", "Global score updated for " + userId))
                .addOnFailureListener(e -> Log.e("AlphabetGame", "Failed to update global score: " + e.getMessage()));
    }

    interface OnWinnerDeterminedListener {
        void onWinnerDetermined(HashSet<String> winnerWords);
    }
}
