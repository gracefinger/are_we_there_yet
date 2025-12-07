package com.example.arewethereyet.ispy;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.arewethereyet.MainActivity;
import com.example.arewethereyet.R;
import com.example.arewethereyet.TripMenuActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;

public class ISpySpyActivity extends AppCompatActivity {

    private static final String TAG = "ISpySpyActivity";
    private ISpyGameController game;
    private Context context;

    // UI Elements
    private Spinner colorSpinner;
    private RecyclerView recyclerView;
    private GuessAdapter adapter;
    private Button goToGuessBtn; // For debugging

    // Firestore References
    private FirebaseFirestore FIRESTORE;
    private DocumentReference gameRef;
    private DocumentReference roundRef; // Will point to the *current* round
    private CollectionReference guessesRef; // Will point to the *current* round's guesses

    // Listener Registrations to prevent memory leaks
    private ListenerRegistration gameListener;
    private ListenerRegistration guessesListener;

    // Intent data
    private String gameId;
    private String tripId;
    private String driverId;
    private String currentRoundId; // The ID of the round this activity is responsible for
    private String currentUserId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.i_spy_spy);
        context = this;

        // Initialize Firestore
        FIRESTORE = FirebaseFirestore.getInstance();

        // Get data from the Intent
        Intent intent = getIntent();
        gameId = intent.getStringExtra("game_id");
        tripId = intent.getStringExtra("trip_id");
        driverId = intent.getStringExtra("driver_id");

        // Validate Intent data
        if (gameId == null || tripId == null) {
            Log.e(TAG, "FATAL: One or more required extras (game_id, trip_id, round_id) are null. Finishing activity.");
            Toast.makeText(context, "Error starting spy round.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        // Get current user ID
        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            currentUserId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        } else {
            currentUserId = "test";
            Log.e(TAG, "FATAL: Cannot operate in Spy mode without an authenticated user. Finishing activity.");
            //finish();
            return;
        }

        // Setup Firestore references based on Intent data
        gameRef = FIRESTORE.collection("i_spy_games").document(gameId);

        // Instantiate the game controller
        game = new ISpyGameController(gameId, tripId, driverId);

        gameRef.get().addOnSuccessListener(gameSnapshot -> {
            if (gameSnapshot != null && gameSnapshot.exists()) {
                this.currentRoundId = gameSnapshot.getString("currentRoundId");
                roundRef = gameRef.collection("rounds").document(this.currentRoundId);
                guessesRef = roundRef.collection("guesses");
                initializeUI();
                attachGameListener();
                attachGuessesListener();
            }
        });
    }

    private void initializeUI() {
        goToGuessBtn = findViewById(R.id.guess_screen_button); // For debugging
        recyclerView = findViewById(R.id.recycler_guesses);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        // The adapter is initialized with an empty list. The listener will populate it.
        adapter = new GuessAdapter(this::onGuessClick, new ArrayList<>());
        recyclerView.setAdapter(adapter);

        colorSpinner = findViewById(R.id.colorSpinner);
        ArrayAdapter<CharSequence> arrayAdapter = ArrayAdapter.createFromResource(
                this, R.array.colors, android.R.layout.simple_spinner_item
        );
        arrayAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        colorSpinner.setAdapter(arrayAdapter);

        // This listener now writes the chosen color directly to Firestore
        colorSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position > 0) { // Position 0 is the hint "Choose a color..."
                    String selectedColor = parent.getItemAtPosition(position).toString();
                    Log.d(TAG, "Color selected: " + selectedColor + ". Updating Firestore.");

                    if (roundRef != null) {
                        // Update the round document in Firestore
                        roundRef.update("color", selectedColor, "spyHasChosen", true)
                                .addOnSuccessListener(aVoid -> Log.d(TAG, "Successfully updated round with color."))
                                .addOnFailureListener(e -> Log.e(TAG, "Failed to update round color.", e));
                    }
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        // Debug button to switch to guess screen
        goToGuessBtn.setOnClickListener(v -> {
            Intent guessIntent = new Intent(ISpySpyActivity.this, ISpyGuessActivity.class);
            guessIntent.putExtra("game_id", gameId);
            guessIntent.putExtra("trip_id", tripId);
            startActivity(guessIntent);
        });
    }

    /**
     * Listens to the main game document for game change events.
     */
    private void attachGameListener() {
        if (gameRef == null) return;
        gameListener = gameRef.addSnapshotListener((gameSnapshot, e) -> {
            if (e != null) {
                Log.w(TAG, "Game listen failed.", e);
                return;
            }
            if (gameSnapshot != null && gameSnapshot.exists()) {
                Boolean isActive = gameSnapshot.getBoolean("isActive");
                if (isActive != null && !isActive) {
                    navigateToGameOver();
                }
                currentRoundId = gameSnapshot.getString("currentRoundId");
                roundRef = gameRef.collection("rounds").document(currentRoundId);
                guessesRef = roundRef.collection("guesses");
            }
        });
    }

    /**
     * Listens for new guesses submitted by other players for this round
     * and updates the RecyclerView.
     */
    private void attachGuessesListener() {
        if (guessesRef == null) return;
        // Order by timestamp if you add one
        guessesListener = guessesRef.orderBy("time", Query.Direction.DESCENDING)
                .addSnapshotListener((querySnapshot, e) -> {
                    if (e != null) {
                        Log.w(TAG, "Guesses listen failed.", e);
                        return;
                    }
                    if (querySnapshot != null) {
                        ArrayList<Guess> newGuesses = new ArrayList<>();
                        for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                            if (doc.exists()) {
                                String guessString = doc.getString("guess");
                                String userID = doc.getString("user");
                                String userName = doc.getString("userName");
                                Guess guess = new Guess(guessString, userID, userName);
                                newGuesses.add(guess);
                            }
                        }
                        adapter.setGuesses(newGuesses); // Update the adapter with the new list
                    }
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
        //TODO: implement a gameOver screen, and then return to TripMenuActivity
        Intent intent_game_over = new Intent(ISpySpyActivity.this, TripMenuActivity.class);
        intent_game_over.putExtra("game_id", gameId);
        intent_game_over.putExtra("trip_id", tripId);
        intent_game_over.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent_game_over);
        finish();
    }

    @Override
    protected void onStop() {
        super.onStop();
        // Crucially, remove all listeners to prevent memory leaks and background work.
        if (gameListener != null) gameListener.remove();
        if (guessesListener != null) guessesListener.remove();
    }
}

