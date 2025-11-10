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

import java.util.Random;

public class AlphabetGame extends AppCompatActivity {

    private TextView currentLetterText, currentGuessText, lengthText;
    private EditText wordInput;
    private Button submitButton;
    private ProgressBar roundProgressBar;

    private char currentLetter;
    private String longestWord = "";

    // Timer setup
    private final int ROUND_INTERVAL = 15_000; // 10 seconds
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

        // Initialize
        currentLetter = generateRandomLetter();
        currentLetterText.setText(String.valueOf(currentLetter));
        updateLongestWordDisplay();
        updateLengthDisplay(0);

        submitButton.setOnClickListener(this::onSubmitClick);

        startNewRoundTimer();
    }

    private char generateRandomLetter() {
        Random random = new Random();
        return (char) ('A' + random.nextInt(26));
    }

    public void onSubmitClick(View view) {
        String enteredWord = wordInput.getText().toString().trim();

        if (enteredWord.isEmpty()) {
            Toast.makeText(this, "Please enter a word.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (Character.toUpperCase(enteredWord.charAt(0)) != currentLetter) {
            Toast.makeText(this, "Word must start with " + currentLetter + "!", Toast.LENGTH_SHORT).show();
            return;
        }

        updateLengthDisplay(enteredWord.length());

        if (enteredWord.length() > longestWord.length()) {
            longestWord = enteredWord;
            Toast.makeText(this, "New longest word: " + longestWord, Toast.LENGTH_SHORT).show();
            updateLongestWordDisplay();
        } else {
            Toast.makeText(this, "Word accepted!", Toast.LENGTH_SHORT).show();
        }

        wordInput.setText("");
    }

    private void updateLongestWordDisplay() {
        currentGuessText.setText(longestWord.isEmpty() ? "(none)" : longestWord);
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

        // Restart the timer
        startNewRoundTimer();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(progressRunnable);
    }
}
