package com.example.arewethereyet;

import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.HashMap;
import java.util.Map;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FieldValue;


public class LicensePlateGame extends AppCompatActivity {

    private int score = 0;
    protected FirebaseFirestore db;
    private FirebaseUser currentUser;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.license_game);

        db = FirebaseFirestore.getInstance();


    }

    public void onStateClick(View view) {
        Button clickedButton = (Button) view;
        String state = clickedButton.getText().toString();
        if(clickedButton.getVisibility() == View.VISIBLE) {
            clickedButton.setVisibility(View.INVISIBLE);
            registerClick(state);
            score += getScoreValue(state) * scoreMultiplier(state);
            Toast.makeText(this, "New score: " + score, Toast.LENGTH_LONG).show();
        }
    }

    /**
     * Queries firebase to find entries for clicked state.
     * Based on how many entries with a lower timestamp the
     * database has for that state, it will return a score value.
     * @param state The state name that was clicked
     * @return weighted score
     */
    public int getScoreValue(String state) {
        // TODO
        return 3;
    }

    /**
     * Will update firebase database with an entry for the clicked state,
     * and the timestamp associated with that click
     * @param state Name of state clicked
     */
    public void registerClick(String state) {
        Map<String, Object> data = new HashMap<>();
        data.put("state", state);
        data.put("timestamp", FieldValue.serverTimestamp());

        db.collection("state_clicks")
                .add(data)
                .addOnSuccessListener(documentReference -> Log.d("Firestore", "State click registered"))
                .addOnFailureListener(e -> Log.w("Firestore", "Error registering state click", e));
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
