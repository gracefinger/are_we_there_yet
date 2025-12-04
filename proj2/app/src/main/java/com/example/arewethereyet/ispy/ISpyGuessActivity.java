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

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.arewethereyet.MainActivity;
import com.example.arewethereyet.R;
import com.example.arewethereyet.User;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

public class ISpyGuessActivity extends AppCompatActivity {

    private static FirebaseFirestore FIRESTORE;
    private String playerName;
    private TextView currentColorTextView;
    private TextView currentScoreTextView;
    private EditText guessEditText;
    private Button submitGuessBtn;
    private User user;
    private DocumentReference roundRef;
    private DocumentReference gameRef;
    private ISpyGameController game;
    private Button goToSpyBtn;
    private Context context;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.i_spy_guess);
        context = this;

        if (FIRESTORE == null) {
            FIRESTORE = FirebaseFirestore.getInstance();
        }

        currentColorTextView = findViewById(R.id.current_color);
        currentScoreTextView = findViewById(R.id.current_score);
        guessEditText = findViewById(R.id.edit_guess);
        submitGuessBtn = findViewById(R.id.button_submit_guess);
        goToSpyBtn = findViewById(R.id.button_go_to_spy);

        Intent intent = getIntent();
        String game_id = intent.getStringExtra("game_id");
        String round_id = intent.getStringExtra("round_id");
        String trip_id = intent.getStringExtra("trip_id");

        gameRef = FIRESTORE.collection("i_spy_games").document(game_id);
        roundRef = FIRESTORE.collection("i_spy_games").document(game_id).collection("rounds").document(round_id);

        game = new ISpyGameController(game_id, trip_id);

        // Game User Score Update Listener
        String currentUserId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        gameRef.addSnapshotListener((documentSnapshot, e) -> {
            if (e != null) {
                Log.w("Firestore", "Score listen failed.", e);
                return;
            }
            if (documentSnapshot != null && documentSnapshot.exists()) {
                Long userScore = documentSnapshot.getLong("playerScores." + currentUserId);
                if (userScore != null) {
                    currentScoreTextView.setText(String.valueOf(userScore));
                } else {
                    currentScoreTextView.setText("0");
                }
            }
        });

        // Round Color Update Listener
        roundRef.addSnapshotListener((documentSnapshot, e) -> {
            if (e != null) {
                Log.w("Firestore", "Round color listen failed.", e);
                return;
            }
            if (documentSnapshot != null && documentSnapshot.exists()) {
                // Retrieve the color from the round document
                String color = documentSnapshot.getString("color");
                // Check if the color is valid (not null or empty)
                if (color != null && !color.isEmpty()) {
                    currentColorTextView.setText(color);
                    // Use the same logic as before to set the background color
                    int colorResId;
                    switch (color) {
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
                    currentColorTextView.setBackgroundColor(getResources().getColor(colorResId));
                }
            }
        });

        // Round Active Update Listener
        roundRef.addSnapshotListener((documentSnapshot, e) -> {
            if (e != null) {
                Log.w("Firestore", "Round listen failed.", e);
                return;
            }
            if (documentSnapshot != null && documentSnapshot.exists()) {
                Log.d("Firestore", "Current round data: " + documentSnapshot.getData());
                // Check if the 'spyHasChosen' field (or similar) is true
                // This indicates the spy has picked a color and the round has started for guessers
                Boolean isActive = documentSnapshot.getBoolean("isActive");
                if (isActive != null && !isActive) {
                    // The spy has chosen, so this screen is done. Switch to the guesser's view.
                    Intent intent_to_guess = new Intent(ISpyGuessActivity.this, ISpySpyActivity.class);
                    // Pass all necessary IDs to the next activity
                    intent_to_guess.putExtra("game_id", game_id);
                    intent_to_guess.putExtra("round_id", round_id);
                    intent_to_guess.putExtra("trip_id", trip_id);
                    startActivity(intent_to_guess);
                    finish(); // Close the Spy activity
                }
            }
        });

        // Game Active Update Listener
        gameRef.addSnapshotListener((documentSnapshot, e) -> {
            if (e != null) {
                Log.w("Firestore", "Game listen failed.", e);
                return;
            }
            if (documentSnapshot != null && documentSnapshot.exists()) {
                Log.d("Firestore", "Current game data: " + documentSnapshot.getData());
                // Check if the 'isActive' field exists and is false
                Boolean isActive = documentSnapshot.getBoolean("isActive");
                if (isActive != null && !isActive) {
                    // The game is over, navigate to the scoreboard or results activity
                    // Make sure you have an ISpyGameOverActivity or similar
                    Intent intent_game_over = new Intent(ISpyGuessActivity.this, MainActivity.class);
                    // Pass necessary data to the next activity, like game ID or trip ID
                    intent_game_over.putExtra("game_id", game_id);
                    intent_game_over.putExtra("trip_id", trip_id);
                    // Add flags to clear the back stack so the user can't navigate back to the finished game
                    intent_game_over.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent_game_over);
                    finish(); // End the current activity
                }
            } else {
                Log.d("Firestore", "Current data: null");
            }
        });

        submitGuessBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String guessText = guessEditText.getText().toString();
                if (!guessText.isEmpty()){
                    Guess guess = new Guess(guessText, playerName);
                    game.addGuessToRoundList(guess);
                } else {
                    Toast.makeText(context, "Must type a guess in order to submit", Toast.LENGTH_SHORT).show();
                }
            }
        });

        goToSpyBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(ISpyGuessActivity.this, ISpySpyActivity.class);
                String docID = "test";
                intent.putExtra("docID", docID);
                intent.putExtra("playerName", "grac");
                startActivity(intent);
            }
        });
    }
}
