package com.example.arewethereyet.ispy;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.arewethereyet.R;
import com.example.arewethereyet.TripMenuActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.lang.reflect.Array;
import java.util.ArrayList;
import java.util.Map;
import java.util.List;
import java.util.HashMap;

public class ISpySpyActivity extends AppCompatActivity {

    private static final String TAG = "ISpySpyActivity";
    private final FirebaseFirestore FIRESTORE = FirebaseFirestore.getInstance();
    private ISpyGameController game;
    private Context context;

    // UI Elements
    private Spinner colorSpinner;
    private RecyclerView recyclerView;
    private GuessAdapter adapter;

    // Game State
    private String gameId;
    private String tripId;
    private String driverId;
    private String currentRoundId;

    // Firestore References
    private DocumentReference gameRef;
    private DocumentReference roundRef;
    private String currentUserId;

    // Listener Registrations
    private ListenerRegistration gameListener;
    private ListenerRegistration guessesListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.i_spy_spy);
        context = this;

        Intent intent = getIntent();
        gameId = intent.getStringExtra("game_id");
        tripId = intent.getStringExtra("trip_id");
        driverId = intent.getStringExtra("driver_id");
        currentUserId = FirebaseAuth.getInstance().getCurrentUser().getUid();

        gameRef = FIRESTORE.collection("i_spy_games").document(gameId);
        game = new ISpyGameController(gameId, tripId, driverId);

        recyclerView = findViewById(R.id.recycler_guesses);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        adapter = new GuessAdapter(this::onGuessClick, new ArrayList<>());
        recyclerView.setAdapter(adapter);

        colorSpinner = findViewById(R.id.colorSpinner);
        ArrayAdapter<CharSequence> arrayAdapter = ArrayAdapter.createFromResource(
                this, R.array.colors, android.R.layout.simple_spinner_item
        );
        arrayAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        colorSpinner.setAdapter(arrayAdapter);

        gameRef.get().addOnSuccessListener(gameSnapshot -> {
            if (gameSnapshot != null && gameSnapshot.exists()) {
                this.currentRoundId = gameSnapshot.getString("currentRoundId");
                roundRef = gameRef.collection("rounds").document(this.currentRoundId);

                attachGameListener();
                attachRoundGuessesListener();
                setupColorSpinnerListener();
            }
        });
    }

    /**
     * Listens for the 'guesses' map field within the current round document
     * and updates the RecyclerView.
     * This uses the data model recommended in previous steps (Map<String, Object> guesses).
     */
    private void attachRoundGuessesListener() {
        if (roundRef == null) return;

        guessesListener = roundRef.addSnapshotListener((roundSnapshot, e) -> {
            if (e != null) {
                Log.w(TAG, "Round Guesses listen failed.", e);
                return;
            }
            if (roundSnapshot != null && roundSnapshot.exists()) {
                ArrayList<Object> guessesArray = (ArrayList<Object>) roundSnapshot.get("guesses");
                ArrayList<Guess> newGuesses = new ArrayList<>();

                if (guessesArray != null) {
                    for (Object guessData : guessesArray) {
                        if (guessData instanceof Map) {
                            String guessText = ((Map<String, String>) guessData).get("guess");
                            String userName = ((Map<String, String>) guessData).get("username");
                            String playerID = ((Map<String, String>) guessData).get("userID");
                            if (guessText != null && userName != null && playerID != null) {
                                newGuesses.add(new Guess(guessText, playerID, userName));
                            }
                        }
                    }
                    Log.d(TAG, "FETCHED " + newGuesses.size() + " new guesses. Updating adapter.");
                    adapter.setGuesses(newGuesses);
                    adapter.notifyDataSetChanged();
                }
            }
        });
    }

    private void attachGameListener() {
        gameListener = gameRef.addSnapshotListener((gameSnapshot, e) -> {
            if (e != null) {
                Log.w(TAG, "Game listen failed.", e);
                return;
            }
            if (gameSnapshot != null && gameSnapshot.exists()) {
                Boolean isOver = gameSnapshot.getBoolean("isOver");
                if (Boolean.TRUE.equals(isOver)) {
                    navigateToGameOver();
                }
            }
        });
    }

    private void setupColorSpinnerListener() {
        colorSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position > 0) { // Position 0 is the hint "Choose a color..."
                    String selectedColor = parent.getItemAtPosition(position).toString();
                    Log.d(TAG, "Color selected: " + selectedColor + ". Updating Firestore.");

                    if (roundRef != null) {
                        roundRef.update("color", selectedColor, "spyHasChosen", true)
                                .addOnSuccessListener(aVoid -> Log.d(TAG, "Successfully updated round with color."))
                                .addOnFailureListener(e -> Log.e(TAG, "Failed to update round color.", e));
                    }
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    /**
     * This method is called when the spy clicks on a guess in the RecyclerView.
     * It marks the guesser as the winner of the round.
     */
    private void onGuessClick(Guess guess) {
        Log.d(TAG, "Correct guess selected for player: " + guess.getPlayerID());
        game.increasePlayerScore(guess.getPlayerID());
        game.advanceToNextRound();
    }

    private void navigateToGameOver() {
        Log.d(TAG, "Game is over. Navigating to results/main screen.");
        Intent intent_game_over = new Intent(ISpySpyActivity.this, TripMenuActivity.class);
        intent_game_over.putExtra("trip_id", tripId);
        startActivity(intent_game_over);
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (gameListener != null) gameListener.remove();
        if (guessesListener != null) guessesListener.remove();
    }
}