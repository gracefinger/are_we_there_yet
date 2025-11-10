package com.example.arewethereyet;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import java.util.Random;

public class AlphabetGame extends AppCompatActivity {

    private TextView currentLetterText;
    private EditText wordInput;
    private Button submitButton;

    // These are already in your XML
    private TextView currentGuessText;
    private TextView lengthText;

    private char currentLetter;
    private String longestWord = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.alphabet_game); // make sure this matches your XML filename

        // Link UI elements
        currentLetterText = findViewById(R.id.currentLetterText);
        wordInput = findViewById(R.id.wordInput);
        submitButton = findViewById(R.id.submitButton);
        currentGuessText = findViewById(R.id.currentGuessText);
        lengthText = findViewById(R.id.lengthText);

        // Pick a random letter at the start
        currentLetter = generateRandomLetter();
        currentLetterText.setText(String.valueOf(currentLetter));

        // Initialize displays
        updateLongestWordDisplay();
        updateLengthDisplay(0);

        // Set up button listener
        submitButton.setOnClickListener(this::onSubmitClick);
    }

    /** Generates a random uppercase letter (A–Z) */
    private char generateRandomLetter() {
        Random random = new Random();
        return (char) ('A' + random.nextInt(26));
    }

    /** Handles the Submit button click */
    public void onSubmitClick(View view) {
        String enteredWord = wordInput.getText().toString().trim();

        if (enteredWord.isEmpty()) {
            Toast.makeText(this, "Please enter a word.", Toast.LENGTH_SHORT).show();
            return;
        }

        // Validate that word starts with the current letter
        if (Character.toUpperCase(enteredWord.charAt(0)) != currentLetter) {
            Toast.makeText(this, "Word must start with " + currentLetter + "!", Toast.LENGTH_SHORT).show();
            return;
        }

        // Update length display for this guess
        updateLengthDisplay(enteredWord.length());

        // Check if this word is the new longest
        if (enteredWord.length() > longestWord.length()) {
            longestWord = enteredWord;
            Toast.makeText(this, "New longest word: " + longestWord, Toast.LENGTH_SHORT).show();
            updateLongestWordDisplay();
        } else {
            Toast.makeText(this, "Word accepted!", Toast.LENGTH_SHORT).show();
        }

        // Clear input after submission
        wordInput.setText("");
    }

    /** Updates the "Current guess" text (used for longest word display) */
    private void updateLongestWordDisplay() {
        if (longestWord.isEmpty()) {
            currentGuessText.setText("(none)");
        } else {
            currentGuessText.setText(longestWord);
        }
    }

    /** Updates the displayed word length */
    private void updateLengthDisplay(int length) {
        lengthText.setText(String.valueOf(length));
    }

    /** Optional: start a new round with a new random letter */
    public void newRound(View view) {
        currentLetter = generateRandomLetter();
        currentLetterText.setText(String.valueOf(currentLetter));
        longestWord = "";
        updateLongestWordDisplay();
        updateLengthDisplay(0);
        Toast.makeText(this, "New round! Letter: " + currentLetter, Toast.LENGTH_SHORT).show();
    }
}
