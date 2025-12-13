package com.example.arewethereyet.ispy;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.arewethereyet.R;
import com.example.arewethereyet.TripMenuActivity;
import com.google.firebase.auth.FirebaseAuth;

/**
 * Activity for submitting guesses in an ISpy game.
 */
public class ISpyGuessActivity extends AppCompatActivity {

    private static final String TAG = "ISpyGuessActivity";
    private Context context;

    // UI Elements
    private TextView currentColorTextView;
    private TextView currentScoreTextView;
    private EditText guessEditText;
    private Button submitGuessBtn;

    private ISpyGameViewModel gameViewModel;

    // Intent data
    private String gameId;
    private String tripId;
    private String currentUserId;
    private String currentUserName;

    @Override
    /**
     * Called when the activity is first created.
     */
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.i_spy_guess);
        context = this;

        // Get data from the Intent and Current User
        Intent intent = getIntent();
        gameId = intent.getStringExtra("game_id");
        tripId = intent.getStringExtra("trip_id");
        String driverId = intent.getStringExtra("driver_id");
        currentUserName = intent.getStringExtra("username");

        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            currentUserId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        }

        // Get Views
        currentColorTextView = findViewById(R.id.current_color);
        currentScoreTextView = findViewById(R.id.current_score);
        guessEditText = findViewById(R.id.edit_guess);
        submitGuessBtn = findViewById(R.id.button_submit_guess);

        // Disable button initially until ViewModel is ready
        submitGuessBtn.setEnabled(false);

        // Get the ViewModel
        gameViewModel = new ViewModelProvider(this).get(ISpyGameViewModel.class);
        // Initialize the ViewModel with game/trip data
        gameViewModel.init(gameId, tripId, driverId, currentUserId);

        // Setup Observers
        observeViewModel();
        setupClickListeners();
    }

    /**
     * Observes the ViewModel for changes to the game state.
     */
    private void observeViewModel() {
        // Observe initialization status to enable UI
        gameViewModel.isInitialized().observe(this, isReady -> {
            if (isReady) {
                Log.d(TAG, "ViewModel is initialized. Enabling submit button.");
                submitGuessBtn.setEnabled(true);
            } else {
                Log.d(TAG, "ViewModel not yet initialized. Waiting...");
                submitGuessBtn.setEnabled(false);
            }
        });

        // Observe the current spy ID. If the current user becomes the spy, switch activity.
        gameViewModel.getCurrentRoundSpyId().observe(this, spyId -> {
            if (spyId != null && spyId.equals(currentUserId)) {
                Log.d(TAG, "User is the spy for this round. Switching to Spy activity.");
                Intent intent_to_spy = new Intent(ISpyGuessActivity.this, ISpySpyActivity.class);
                intent_to_spy.putExtras(getIntent());
                startActivity(intent_to_spy);
                finish();
            }
        });

        // Observe the color chosen by the spy and update the UI
        gameViewModel.getCurrentColor().observe(this, color -> {
            if (color != null && !color.isEmpty()) {
                updateColorUI(color);
            } else {
                // Handle case where the round object is created but the spy hasn't chosen yet
                currentColorTextView.setText("Spy is choosing...");
                currentColorTextView.setBackgroundColor(getResources().getColor(android.R.color.transparent));
            }
        });

        // Observe the current user's score
        gameViewModel.getCurrentPlayerScore().observe(this, score -> {
            currentScoreTextView.setText(score != null ? String.valueOf(score) : "0");
        });

        // Observe game over state (Handles the issue you described)
        gameViewModel.isRoundOver().observe(this, isOver -> {
            if (isOver != null && isOver) {
                Log.d(TAG, "Game Over observed. Navigating to Trip Menu.");
                navigateToGameOver();
            }
        });
    }

    /**
     * Sets up click listeners for the submit guess button.
     */
    private void setupClickListeners() {
        submitGuessBtn.setOnClickListener(v -> {
            String guessText = guessEditText.getText().toString().trim();
            if (!guessText.isEmpty()){
                ISpyGameController controller = gameViewModel.getGameController();
                if (controller != null) {
                    controller.submitGuess(new Guess(guessText, currentUserId, currentUserName));
                    Toast.makeText(context, "Guess submitted: " + guessText, Toast.LENGTH_SHORT).show();
                    guessEditText.setText("");
                } else {
                    Toast.makeText(context, "Game not ready, please wait.", Toast.LENGTH_SHORT).show();
                }
            } else {
                Toast.makeText(context, "You must type a guess to submit.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    /**
     * Navigates back to the TripMenuActivity screen and clears the activity stack.
     */
    private void navigateToGameOver() {
        Intent intent_game_over = new Intent(this, TripMenuActivity.class);
        intent_game_over.putExtra("game_id", gameId);
        intent_game_over.putExtra("trip_id", tripId);
        startActivity(intent_game_over);
        finish();
    }

    /**
     * Helper method to update the color TextView and its background.
     * @param color The color string (e.g., "red", "blue").
     */
    private void updateColorUI(String color) {
        currentColorTextView.setText(color);
        int colorResId;
        switch (color.toLowerCase()) {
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
        currentColorTextView.setBackgroundColor(getResources().getColor(colorResId, getTheme()));
    }
}