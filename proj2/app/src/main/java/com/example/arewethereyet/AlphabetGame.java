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

    private char currentLetter;
    private String longestWord = "";

    // MULTOPLE PLAYERS
    private String longestPlayer = "Player";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.alphabet_game);

        // Link UI elements
        currentLetterText = findViewById(R.id.currentLetterText);
        wordInput = findViewById(R.id.wordInput);
        submitButton = findViewById(R.id.submitButton);

        // Pick a random letter at the start
        currentLetter = generateRandomLetter();
        currentLetterText.setText(String.valueOf(currentLetter));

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

        // Check if this word is the longest
        if (enteredWord.length() > longestWord.length()) {
            longestWord = enteredWord;
            Toast.makeText(this, "New longest word: " + longestWord, Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "Word accepted!", Toast.LENGTH_SHORT).show();
        }

        // Clear input after submission
        wordInput.setText("");
    }

    /** Optional: start a new round with a new random letter */
    public void newRound(View view) {
        currentLetter = generateRandomLetter();
        currentLetterText.setText(String.valueOf(currentLetter));
        longestWord = "";
        Toast.makeText(this, "New round! Letter: " + currentLetter, Toast.LENGTH_SHORT).show();
    }
}
