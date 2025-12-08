package com.example.arewethereyet;

import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.HashSet;
import java.util.Random;

public class AlphabetGame extends AppCompatActivity {

    private TextView currentLetterText, currentGuessText, lengthText;
    private EditText wordInput;
    private Button submitButton;
    private ProgressBar roundProgressBar;

    private char currentLetter;
    private String longestWord = "";

    // NEW: dictionary set
    private HashSet<String> dictionary = new HashSet<>();

    // Timer setup
    private final int ROUND_INTERVAL = 15_000;
    private final int PROGRESS_UPDATE_INTERVAL = 100; // ms
    private Handler handler = new Handler();
    private Runnable progressRunnable;
    private long roundStartTime;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.alphabet_game);

        // Link UI
        currentLetterText = findViewById(R.id.currentLetterText);
        wordInput = findViewById(R.id.wordInput);
        submitButton = findViewById(R.id.submitButton);
        currentGuessText = findViewById(R.id.currentGuessText);
        lengthText = findViewById(R.id.lengthText);
        roundProgressBar = findViewById(R.id.roundProgressBar);

        // NEW: Load dictionary
        loadDictionary();

        // Initialize
        currentLetter = generateRandomLetter();
        currentLetterText.setText(String.valueOf(currentLetter));
        updateLongestWordDisplay();
        updateLengthDisplay(0);

        submitButton.setOnClickListener(this::onSubmitClick);

        startNewRoundTimer();
    }

    private void loadDictionary() {
        // Loads words.txt from res/raw/words.txt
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
            Toast.makeText(this, "ERROR: Couldn't load dictionary", Toast.LENGTH_LONG).show();
        }
    }

    private char generateRandomLetter() {
        Random random = new Random();
        return (char) ('A' + random.nextInt(26));
    }

    public void onSubmitClick(View view) {
        String enteredWord = wordInput.getText().toString().trim().toLowerCase();

        if (enteredWord.isEmpty()) {
            Toast.makeText(this, "Please enter a word.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (Character.toUpperCase(enteredWord.charAt(0)) != currentLetter) {
            Toast.makeText(this, "Word must start with " + currentLetter + "!", Toast.LENGTH_SHORT).show();
            return;
        }

        // NEW: Dictionary spell check
        if (!dictionary.contains(enteredWord)) {
            Toast.makeText(this, "Not a real word!", Toast.LENGTH_SHORT).show();
            return;
        }

        // Accept word
        if (enteredWord.length() > longestWord.length()) {
            longestWord = enteredWord;
            Toast.makeText(this, "New longest word: " + longestWord, Toast.LENGTH_SHORT).show();
            updateLongestWordDisplay();
        } else {
            Toast.makeText(this, "Word accepted!", Toast.LENGTH_SHORT).show();
        }

        updateLengthDisplay(longestWord.length());
        wordInput.setText("");
    }

    private void updateLongestWordDisplay() {
        currentGuessText.setText(longestWord.isEmpty() ? "---" : longestWord);
    }

    private void updateLengthDisplay(int length) {
        lengthText.setText(String.valueOf(length));
    }

    /** Starts the timer + progress bar animation */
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
                    newRound();
                } else {
                    handler.postDelayed(this, PROGRESS_UPDATE_INTERVAL);
                }
            }
        };
        handler.post(progressRunnable);
    }

    /** Resets round, picks new letter, and restarts timer */
    private void newRound() {
        currentLetter = generateRandomLetter();
        currentLetterText.setText(String.valueOf(currentLetter));
        longestWord = "";
        updateLongestWordDisplay();
        updateLengthDisplay(0);
        roundProgressBar.setProgress(100);
        Toast.makeText(this, "New round! Letter: " + currentLetter, Toast.LENGTH_SHORT).show();

        startNewRoundTimer();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(progressRunnable);
    }
}
