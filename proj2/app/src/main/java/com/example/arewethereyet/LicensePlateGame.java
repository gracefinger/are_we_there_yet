package com.example.arewethereyet;

import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class LicensePlateGame extends AppCompatActivity {

    private int score = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.license_game);

    }

    public void onStateClick(View view) {
        Button clickedButton = (Button) view;
        String state = clickedButton.getText().toString();
        if(clickedButton.getVisibility() == View.VISIBLE) {
            clickedButton.setVisibility(View.INVISIBLE);
            long currentTimeMillis = System.currentTimeMillis();
            registerClick(state, currentTimeMillis);
            score += getScoreValue(state, currentTimeMillis) * scoreMultiplier(state);
            Toast.makeText(this, "New score: " + score, Toast.LENGTH_LONG).show();
        }
    }

    /**
     * Queries firebase to find entries for clicked state.
     * Based on how many entries with a lower timestamp the
     * database has for that state, it will return a score value.
     * @param state The state name that was clicked
     * @param timestamp The timestamp that it was clicked
     * @return weighted score
     */
    public int getScoreValue(String state, long timestamp) {
        // TODO
        return 3;
    }

    /**
     * Will update firebase database with an entry for the clicked state,
     * and the timestamp associated with that click
     * @param state Name of state clicked
     * @param timestamp Timestamp that it was clicked
     */
    public void registerClick(String state, long timestamp) {
        // TODO
    }

    /**
     * Will determine how much the multiplier is worth based on
     * the state clicked
     * @param state Name of state clicked
     * @return int score multiplier
     */
    public int scoreMultiplier(String state) {
        return 1;
    }
}
