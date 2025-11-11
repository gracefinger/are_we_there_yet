package com.example.arewethereyet;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import java.util.HashMap;
import java.util.Map;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;


public class LicensePlateGame extends AppCompatActivity {

    private int score = 0;
    protected FirebaseFirestore db;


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
            Timestamp timestamp = Timestamp.now();
            registerClick(state, timestamp);
            updateScore(state, timestamp);

        }
    }

    /**
     * Queries firebase to find entries for clicked state.
     * Based on how many entries with a lower timestamp the
     * database has for that state, it will return a score value.
     * @param state The state name that was clicked
     * @param timestamp
     */
    public int updateScore(String state, Timestamp timestamp) {
        db.collection("state_clicks")
                .whereEqualTo("state", state)
                .whereLessThan("timestamp", timestamp)
                .get()
                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot queryDocumentSnapshots) {
                        int size = queryDocumentSnapshots.size();
                        switch(size) {
                            case 0:
                                score += 4 * scoreMultiplier(state);
                                break;
                            case 1:
                                score += 3 * scoreMultiplier(state);
                                break;
                            case 2:
                                score += 2 * scoreMultiplier(state);
                                break;
                            default:
                                score += scoreMultiplier(state);
                                break;
                        }
                        Toast.makeText(LicensePlateGame.this, "New score: " + score, Toast.LENGTH_LONG).show();
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {

                        Log.e("Score Value", "Failed to get it", e.fillInStackTrace());
                    }
                });

        return 3;
    }

    /**
     * Will update firebase database with an entry for the clicked state,
     * and the timestamp associated with that click
     * @param state Name of state clicked
     * @param timestamp
     */
    public void registerClick(String state, Timestamp timestamp) {
        Map<String, Object> data = new HashMap<>();
        data.put("state", state);
        data.put("timestamp", timestamp);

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
