package com.example.arewethereyet.ispy;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.RecyclerView;

import com.example.arewethereyet.MainActivity;
import com.example.arewethereyet.R;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentChange;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class ISpySpyActivity extends AppCompatActivity {

    private Spinner colorSpinner;
    private RecyclerView recyclerView;
    private GuessAdapter adapter;
    private ISpyGameController game;
    private static FirebaseFirestore FIRESTORE;
    private CollectionReference guessesRef;
    private DocumentReference roundRef;
    private DocumentReference gameRef;
    private Button goToGuessBtn;
    private List<Guess> guesses;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.i_spy_spy);

        if (FIRESTORE == null) {
            FIRESTORE = FirebaseFirestore.getInstance();
        }

        Intent intent = getIntent();
        String game_id = intent.getStringExtra("game_id");
        String round_id = intent.getStringExtra("round_id");
        String trip_id = intent.getStringExtra("trip_id");

        if (game_id == null || round_id == null || trip_id == null) {
            Log.d("Intent Extra", "One or more Extras are null");
            return;
        }
        game = new ISpyGameController(game_id, trip_id);
        gameRef = FIRESTORE.collection("i_spy_games").document(game_id);
        roundRef = FIRESTORE.collection("i_spy_games").document(game_id).collection("rounds").document(round_id);
        guessesRef = FIRESTORE.collection("i_spy_games").document(game_id).collection("rounds").document(round_id).collection("guesses");
        goToGuessBtn = findViewById(R.id.guess_screen_button);
        recyclerView = findViewById(R.id.recycler_guesses);

        guesses = new ArrayList<>();
        adapter = new GuessAdapter(this::onGuessClick, guesses);

        colorSpinner=findViewById(R.id.colorSpinner);
        ArrayAdapter<CharSequence> arrayAdapter = ArrayAdapter.createFromResource(
                this,
                R.array.colors,
                android.R.layout.simple_spinner_item
        );
        arrayAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        colorSpinner.setAdapter(arrayAdapter);

        colorSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if(position != 0){
                    String selected = parent.getItemAtPosition(position).toString();
                    int colorResId;
                    switch (selected) {
                        case "red":
                            colorResId = R.color.red;
                            break;
                        case "orange":
                            colorResId = R.color.orange;
                            break;
                        case "yellow":
                            colorResId = R.color.yellow;
                            break;
                        case "green":
                            colorResId = R.color.green;
                            break;
                        case "blue":
                            colorResId = R.color.blue;
                            break;
                        case "purple":
                            colorResId = R.color.purple;
                            break;
                        case "black":
                            colorResId = R.color.black;
                            break;
                        case "white":
                            colorResId = R.color.white;
                            break;
                        case "gray":
                            colorResId = R.color.gray;
                            break;
                        default:
                            colorResId = android.R.color.transparent;
                            break;
                    }
                    colorSpinner.setBackgroundColor(getResources().getColor(colorResId));
                    game.setCurrRoundColor(selected);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        goToGuessBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(ISpySpyActivity.this, ISpyGuessActivity.class);
                String docID = "test";
                intent.putExtra("docID", docID);
                intent.putExtra("playerName", "grac");
                startActivity(intent);
            }
        });

        // Guesses Update Listener
        guessesRef.addSnapshotListener((querySnapshot, e) -> {
            if (e != null) {
                Log.w("Firestore", "Listen failed.", e);
                return;
            }
            if (querySnapshot != null) {
                for (DocumentChange dc : querySnapshot.getDocumentChanges()) {
                    switch (dc.getType()) {
                        case ADDED:
                            Log.d("Firestore", "New guess: " + dc.getDocument().getData());
                            break;
                        case MODIFIED:
                            Log.d("Firestore", "Updated guess: " + dc.getDocument().getData());
                            break;
                        case REMOVED:
                            Log.d("Firestore", "Removed guess: " + dc.getDocument().getId());
                            break;
                    }
                }
                // Update your RecyclerView or UI using querySnapshot.getDocuments()
                updateRecyclerView(querySnapshot.getDocuments());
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
                Boolean spyHasChosen = documentSnapshot.getBoolean("spyHasChosen");
                if (spyHasChosen != null && spyHasChosen) {
                    // The spy has chosen, so this screen is done. Switch to the guesser's view.
                    Intent intent_to_guess = new Intent(ISpySpyActivity.this, ISpyGuessActivity.class);
                    // Pass all necessary IDs to the next activity
                    intent_to_guess.putExtra("game_id", game_id);
                    intent_to_guess.putExtra("round_id", round_id);
                    intent_to_guess.putExtra("trip_id", trip_id);
                    // TODO: Pass the current user's actual player name/ID
                    intent_to_guess.putExtra("playerName", "temp_player_name");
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
                    Intent intent_game_over = new Intent(ISpySpyActivity.this, MainActivity.class);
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
    }

    private void updateRecyclerView(List<DocumentSnapshot> documents) {
        // A new list to hold the Guess objects
        ArrayList<Guess> newGuesses = new ArrayList<>();
        // Loop through each document returned from Firestore
        for (DocumentSnapshot doc : documents) {
            if (doc.exists()) {
                // Create a new Guess object from the document data
                // It's safer to use doc.toObject for cleaner code
                Guess guess = doc.toObject(Guess.class);
                if (guess != null) {
                    newGuesses.add(guess);
                }
            }
        }
        // Update the adapter with the new list of guesses
        adapter.setGuesses(newGuesses);
    }

    private void onGuessClick(Guess guess){
        // increase this guess's player's scores (global, trip, and game)
        game.increasePlayerScore(guess.getUserID());
        // go to next round
        game.endRound();
    }
}
