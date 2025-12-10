package com.example.arewethereyet;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.HashSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

import javax.annotation.Nullable;

public class AlphabetGame extends AppCompatActivity {

    private TextView currentLetterText, currentGuessText, lengthText, roundText;
    private EditText wordInput;
    private Button submitButton;
    private ProgressBar roundProgressBar;

    private FirebaseFirestore db;
    private String currentUserId, tripCode;

    private char currentLetter;
    private String longestWord = "";
    private int roundNumber = 1;
    private final int TOTAL_ROUNDS = 5;
    private final int ROUND_INTERVAL = 15000; // 15 seconds
    private final int PROGRESS_UPDATE_INTERVAL = 100;
    private Handler handler = new Handler();
    private Runnable progressRunnable;
    private long roundStartTime;

    private HashSet<String> dictionary = new HashSet<>();
    private HashSet<Character> usedLetters = new HashSet<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.alphabet_game);

        db = FirebaseFirestore.getInstance();
        currentUserId = FirebaseAuth.getInstance().getUid();

        Intent intent = getIntent();
        tripCode = intent.getStringExtra("tripCode");

        currentLetterText = findViewById(R.id.currentLetterText);
        currentGuessText = findViewById(R.id.currentGuessText);
        lengthText = findViewById(R.id.lengthText);
        roundText = findViewById(R.id.roundText);
        wordInput = findViewById(R.id.wordInput);
        submitButton = findViewById(R.id.submitButton);
        roundProgressBar = findViewById(R.id.roundProgressBar);

        loadDictionary();

        submitButton.setOnClickListener(v -> submitWord());

        listenToGameState();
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

    private void listenToGameState() {
        DocumentReference gameStateRef = db.collection("trips").document(tripCode)
                .collection("alphabetGame").document("state");

        gameStateRef.addSnapshotListener(new EventListener<DocumentSnapshot>() {
            @Override
            public void onEvent(@Nullable DocumentSnapshot snapshot, @Nullable FirebaseFirestoreException error) {
                if (error != null) {
                    Log.w("AlphabetGame", "Listen failed.", error);
                    return;
                }
                if (snapshot != null && snapshot.exists()) {
                    Long round = snapshot.getLong("round");
                    String letter = snapshot.getString("letter");
                    if (letter != null && round != null) {
                        currentLetter = letter.charAt(0);
                        roundNumber = round.intValue();
                        currentLetterText.setText(String.valueOf(currentLetter));
                        roundText.setText("Round " + roundNumber + "/" + TOTAL_ROUNDS);

                        longestWord = "";
                        updateLongestWordDisplay();
                        updateLengthDisplay(0);

                        startNewRoundTimer();
                    }
                } else {
                    // First player initializes game
                    startRound(1);
                }
            }
        });
    }

    private void startRound(int round) {
        currentLetter = generateNewLetter();
        roundNumber = round;
        usedLetters.add(currentLetter);

        DocumentReference gameStateRef = db.collection("trips").document(tripCode)
                .collection("alphabetGame").document("state");

        Map<String, Object> state = new HashMap<>();
        state.put("letter", String.valueOf(currentLetter));
        state.put("round", roundNumber);
        gameStateRef.set(state)
                .addOnSuccessListener(aVoid -> Log.d("AlphabetGame", "Game state initialized"))
                .addOnFailureListener(e -> Log.e("AlphabetGame", "Failed to initialize game state", e));

        currentLetterText.setText(String.valueOf(currentLetter));
        roundText.setText("Round " + roundNumber + "/" + TOTAL_ROUNDS);

        longestWord = "";
        updateLongestWordDisplay();
        updateLengthDisplay(0);

        startNewRoundTimer();
    }

    private char generateNewLetter() {
        Random random = new Random();
        char letter;
        do {
            letter = (char) ('A' + random.nextInt(26));
        } while (usedLetters.contains(letter));
        return letter;
    }

    private void submitWord() {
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

        saveGuess(word);
        if (word.length() > longestWord.length()) {
            longestWord = word;
            Toast.makeText(this, "New longest word!", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "Word accepted!", Toast.LENGTH_SHORT).show();
        }
        updateLongestWordDisplay();
        updateLengthDisplay(longestWord.length());
        wordInput.setText("");
    }

    private void saveGuess(String word) {
        Map<String, Object> data = new HashMap<>();
        data.put("player", currentUserId);
        data.put("guess", word);
        data.put("tripCode", tripCode);
        data.put("timestamp", Timestamp.now());

        db.collection("alphabet_guess")
                .add(data)
                .addOnSuccessListener(docRef -> Log.d("AlphabetGame", "Guess saved"))
                .addOnFailureListener(e -> {
                    Log.e("AlphabetGame", "Could not save guess", e);
                    Toast.makeText(this, "ERROR: could not save guess", Toast.LENGTH_LONG).show();
                });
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
        determineRoundWinners();
    }

    private void determineRoundWinners() {
        db.collection("alphabet_guess")
                .whereEqualTo("tripCode", tripCode)
                .get()
                .addOnSuccessListener(snap -> {
                    int bestLength = -1;
                    HashSet<String> winners = new HashSet<>();
                    String bestWord = "";

                    for (DocumentSnapshot doc : snap) {
                        String guess = doc.getString("guess");
                        if (guess == null) continue;
                        int len = guess.length();
                        if (len > bestLength) {
                            bestLength = len;
                            winners.clear();
                            winners.add(doc.getString("player"));
                            bestWord = guess;
                        } else if (len == bestLength) {
                            winners.add(doc.getString("player"));
                        }
                    }

                    // Award points to winners
                    for (String winnerId : winners) {
                        TripMenuActivity.addPoints(tripCode, winnerId, 3);
                    }

                    Toast.makeText(this, "Round over! Winning word: " + bestWord, Toast.LENGTH_LONG).show();

                    // Next round
                    if (roundNumber >= TOTAL_ROUNDS) {
                        Toast.makeText(this, "Game over!", Toast.LENGTH_LONG).show();
                        finish();
                    } else {
                        startRound(roundNumber + 1);
                    }

                })
                .addOnFailureListener(e -> Log.e("AlphabetGame", "Failed to get guesses", e));
    }

    private void updateLongestWordDisplay() {
        currentGuessText.setText(longestWord.isEmpty() ? "---" : longestWord);
    }

    private void updateLengthDisplay(int length) {
        lengthText.setText(String.valueOf(length));
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(progressRunnable);
    }
}
