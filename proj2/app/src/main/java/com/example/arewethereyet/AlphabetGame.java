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

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.HashSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

public class AlphabetGame extends AppCompatActivity {

    private static final String TAG = "AlphabetGame";

    private TextView currentLetterText, currentGuessText, lengthText;
    private EditText wordInput;
    private Button submitButton;
    private ProgressBar roundProgressBar;

    private FirebaseFirestore db;
    private String currentUserId, tripCode;

    private char currentLetter;
    private String longestWord = "";

    private int roundNumber = 1;
    private final int TOTAL_ROUNDS = 2;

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
        EdgeToEdge.enable(this);
        setContentView(R.layout.alphabet_game);

        Log.d(TAG, "AlphabetGame started");

        db = FirebaseFirestore.getInstance();
        currentUserId = FirebaseAuth.getInstance().getUid();

        Intent intent = getIntent();
        tripCode = intent.getStringExtra("tripCode");

        if (tripCode == null || currentUserId == null) {
            Toast.makeText(this, "FATAL ERROR: Missing tripCode or userId", Toast.LENGTH_LONG).show();
            Log.e(TAG, "tripCode or currentUserId is null!");
            finish();
            return;
        }

        Log.d(TAG, "tripCode = " + tripCode);
        Log.d(TAG, "currentUserId = " + currentUserId);

        currentLetterText = findViewById(R.id.currentLetterText);
        currentGuessText = findViewById(R.id.currentGuessText);
        lengthText = findViewById(R.id.lengthText);
        wordInput = findViewById(R.id.wordInput);
        submitButton = findViewById(R.id.submitButton);
        roundProgressBar = findViewById(R.id.roundProgressBar);

        loadDictionary();
        loadTripScore();

        currentLetter = generateNewLetter();
        currentLetterText.setText(String.valueOf(currentLetter));

        submitButton.setOnClickListener(this::onSubmitClick);

        startNewRoundTimer();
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
            Log.d(TAG, "Dictionary loaded: " + dictionary.size() + " words");

        } catch (Exception e) {
            Log.e(TAG, "Error loading dictionary", e);
        }
    }

    private void loadTripScore() {
        db.collection("trips").document(tripCode)
                .get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        Map<String, Object> scores = (Map<String, Object>) doc.get("tripScores");
                        if (scores != null && scores.containsKey(currentUserId)) {
                            score = ((Long) scores.get(currentUserId)).intValue();
                        }
                        Toast.makeText(this, "Starting score: " + score, Toast.LENGTH_LONG).show();
                    } else {
                        Log.e(TAG, "trip document does NOT exist!");
                    }
                })
                .addOnFailureListener(e -> Log.e(TAG, "Failed to load score", e));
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
        }

        currentGuessText.setText(longestWord);
        lengthText.setText(String.valueOf(longestWord.length()));

        wordInput.setText("");
    }

    private void startNewRoundTimer() {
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

        Log.d(TAG, "Round ended. Saving guess: " + longestWord);

        saveGuess(longestWord, roundNumber);
    }

    private void saveGuess(String guess, int round) {
        HashMap<String, Object> data = new HashMap<>();
        data.put("tripCode", tripCode);
        data.put("player", currentUserId);
        data.put("guess", guess);
        data.put("round", round);
        data.put("timestamp", Timestamp.now());

        db.collection("alphabet_guess")
                .add(data)
                .addOnSuccessListener(ref -> {
                    Log.d(TAG, "Guess saved in Firebase.");
                    determineRoundWinners(round);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to save guess", e);
                    Toast.makeText(this, "ERROR: Could not save guess!", Toast.LENGTH_LONG).show();
                    determineRoundWinners(round);
                });
    }

    private void determineRoundWinners(int round) {
        Log.d(TAG, "Determining winner for round " + round);

        db.collection("alphabet_guess")
                .whereEqualTo("tripCode", tripCode)
                .whereEqualTo("round", round)
                .get()
                .addOnSuccessListener(snap -> {

                    int bestLength = 0;
                    HashMap<String, Integer> lengths = new HashMap<>();

                    for (DocumentSnapshot doc : snap) {
                        String player = doc.getString("player");
                        String guess = doc.getString("guess");

                        if (player == null || guess == null) continue;

                        int len = guess.length();
                        lengths.put(player, len);

                        if (len > bestLength) bestLength = len;
                    }

                    Log.d(TAG, "Best length = " + bestLength);

                    for (String p : lengths.keySet()) {
                        if (lengths.get(p) == bestLength) {
                            awardPoints(p, 3);
                        }
                    }

                    continueAfterRoundFinish(round);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to determine winners", e);
                    continueAfterRoundFinish(round);
                });
    }

    private void awardPoints(String playerId, int points) {
        Log.d(TAG, "Awarding " + points + " to " + playerId);

        DocumentReference docRef = db.collection("trips").document(tripCode);

        docRef.get()
                .addOnSuccessListener(doc -> {
                    if (!doc.exists()) {
                        Log.e(TAG, "trip document DOES NOT EXIST while awarding points!");
                        return;
                    }

                    Map<String, Object> scores = (Map<String, Object>) doc.get("tripScores");

                    if (scores == null) {
                        Log.e(TAG, "tripScores map missing!");
                        return;
                    }

                    long current = scores.getOrDefault(playerId, 0L) instanceof Long
                            ? (Long) scores.get(playerId)
                            : 0;

                    long updated = current + points;

                    docRef.update("tripScores." + playerId, updated)
                            .addOnSuccessListener(v -> {
                                Log.d(TAG, "Score updated for " + playerId);

                                if (playerId.equals(currentUserId)) {
                                    score += points;
                                    Toast.makeText(this, "+3 points! Score: " + score, Toast.LENGTH_SHORT).show();
                                }
                            })
                            .addOnFailureListener(e -> Log.e(TAG, "Failed to update score", e));
                })
                .addOnFailureListener(e -> Log.e(TAG, "Error loading doc for scoring", e));
    }

    private void continueAfterRoundFinish(int round) {
        if (round >= TOTAL_ROUNDS) {
            gameOver();
        } else {
            roundNumber++;
            newRound();
        }
    }

    private void newRound() {
        longestWord = "";

        currentLetter = generateNewLetter();
        currentLetterText.setText(String.valueOf(currentLetter));

        currentGuessText.setText("---");
        lengthText.setText("0");

        roundProgressBar.setProgress(100);

        startNewRoundTimer();
    }

    private void gameOver() {
        Toast.makeText(this, "Game Over! Score: " + score, Toast.LENGTH_LONG).show();
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(progressRunnable);
    }
}
