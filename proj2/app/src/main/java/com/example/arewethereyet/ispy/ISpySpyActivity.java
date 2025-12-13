package com.example.arewethereyet.ispy;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.arewethereyet.R;
import com.example.arewethereyet.TripMenuActivity;
import com.google.firebase.auth.FirebaseAuth;

import java.util.ArrayList;

/**
 * Activity for the spy in an ISpy game.
 */
public class ISpySpyActivity extends AppCompatActivity {

    private static final String TAG = "ISpySpyActivity";
    private ISpyGameViewModel gameViewModel;

    // UI Elements
    private Spinner colorSpinner;
    private RecyclerView recyclerView;
    private GuessAdapter adapter;

    // Game State
    private String gameId;
    private String tripId;
    private String driverId;
    private String currentUserId;

    @Override
    /**
     * Called when the activity is first created.
     */
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.i_spy_spy);

        // Get data from intent
        Intent intent = getIntent();
        gameId = intent.getStringExtra("game_id");
        tripId = intent.getStringExtra("trip_id");
        driverId = intent.getStringExtra("driver_id");
        currentUserId = FirebaseAuth.getInstance().getCurrentUser().getUid();

        // Setup UI
        setupRecyclerView();
        setupColorSpinner();

        // Get the ViewModel
        gameViewModel = new ViewModelProvider(this).get(ISpyGameViewModel.class);
        gameViewModel.init(gameId, tripId, driverId, currentUserId);

        // Observe the data from the ViewModel
        observeViewModel();
    }

    /**
     * Observes the ViewModel for changes to the game state.
     */
    private void observeViewModel() {
        // Observe the list of guesses and update the adapter
        gameViewModel.getGuesses().observe(this, guesses -> {
            if (guesses != null) {
                Log.d("VIEWMODEL", "Guesses size: " + guesses.size());
                adapter.setGuesses(guesses);
            }
        });

        // Observe game over state
        gameViewModel.isRoundOver().observe(this, isOver -> {
            if (isOver != null && isOver) {
                navigateToGameOver();
            }
        });

        gameViewModel.getGameController().getCurrentRoundId().observe(this, roundId -> {
            if (roundId != null) {
                colorSpinner.setEnabled(true);
                Log.d(TAG, "Current Round ID received: " + roundId + ". Spinner enabled.");
            }
        });

        gameViewModel.getCurrentRoundSpyId().observe(this, spyId -> {
            if (spyId != null && !spyId.equals(currentUserId)) {
                // User is no longer the spy
                Intent intent_to_guess = new Intent(this, ISpyGuessActivity.class);
                intent_to_guess.putExtras(getIntent());
                startActivity(intent_to_guess);
                finish();
            }
        });
    }

    /**
     * Sets up the RecyclerView for displaying guesses.
     */
    private void setupRecyclerView() {
        recyclerView = findViewById(R.id.recycler_guesses);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new GuessAdapter(this::onGuessClick, new ArrayList<>());
        recyclerView.setAdapter(adapter);
    }

    /**
     * Sets up the color spinner for selecting a color.
     */
    private void setupColorSpinner() {
        colorSpinner = findViewById(R.id.colorSpinner);
        colorSpinner.setEnabled(false);
        ArrayAdapter<CharSequence> arrayAdapter = ArrayAdapter.createFromResource(
                this, R.array.colors, android.R.layout.simple_spinner_item
        );
        arrayAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        colorSpinner.setAdapter(arrayAdapter);

        colorSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position > 0) {
                    String selectedColor = parent.getItemAtPosition(position).toString();
                    gameViewModel.setSpyColor(selectedColor);
                    Toast.makeText(ISpySpyActivity.this, "Color set to " + selectedColor, Toast.LENGTH_SHORT).show();
                }
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    /**
     * Called when a guess is clicked.
     * @param guess The correct guess.
     */
    private void onGuessClick(Guess guess) {
        Log.d(TAG, "Correct guess clicked. Telling ViewModel.");
        ISpyGameController controller = gameViewModel.getGameController();
        controller.increasePlayerScore(guess.getPlayerID());
        controller.advanceToNextRound();
    }

    /**
     * Navigates back to the TripMenuActivity screen and clears the activity stack.
     */
    private void navigateToGameOver() {
        Intent intent_game_over = new Intent(ISpySpyActivity.this, TripMenuActivity.class);
        intent_game_over.putExtra("trip_id", tripId);
        startActivity(intent_game_over);
        finish();
    }
}
