package com.example.arewethereyet;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import java.util.HashMap;
import java.util.Map;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;


public class LicensePlateGame extends AppCompatActivity {

    private int score = 0;
    protected FirebaseFirestore db;
    private String currentUserId;
    private String tripCode;

    private HashMap<String, Integer> scoreMultipliers;

    private EditText otherPlate;
    private TextView plateView;

    private final String[] statesAlphabetically = {"Alabama", "Alaska", "Arizona", "Arkansas", "California",
    "Colorado", "Connecticut", "Delaware", "Florida", "Georgia", "Hawaii", "Idaho", "Illinois", "Indiana",
            "Iowa", "Kansas", "Kentucky", "Louisiana", "Maine", "Maryland", "Massachusetts", "Michigan",
    "Minnesota", "Mississippi", "Missouri", "Montana", "Nebraska", "Nevada", "New Hampshire", "New Jersey",
    "New Mexico", "New York", "North Carolina", "North Dakota", "Ohio", "Oklahoma", "Oregon", "Pennsylvania",
    "Rhode Island", "South Carolina", "South Dakota", "Tennessee", "Texas", "Utah", "Vermont", "Virginia",
    "Washington", "West Virginia", "Wisconsin", "Wyoming"};

    private final int[] defaultMultipliers = {2, 5, 3, 2, 4,
            2, 4, 4, 4, 3, 5, 3, 1, 2,
            1, 1, 2, 2, 4, 4, 4, 2,
            1, 2, 1, 2, 1, 3, 4, 4,
            3, 4, 3, 2, 2, 2, 4, 3,
            4, 3, 1, 2, 2, 3, 4, 3,
            4, 3, 1, 2};


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.license_game);

        Intent intent = getIntent();

        if (intent.hasExtra("tripCode")) {
            tripCode = intent.getStringExtra("tripCode");
        }

        otherPlate = findViewById(R.id.enter_plate);
        plateView = findViewById(R.id.plate_view);

        db = FirebaseFirestore.getInstance();
        currentUserId = FirebaseAuth.getInstance().getUid();

        setScoreMultipliers();
        setStateVisibilities();
        loadTripScore();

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

    public void onOtherClick(View view) {
        String plate = otherPlate.getText().toString();
        String oldText = plateView.getText().toString();
        if(!oldText.contains(plate)) {
            String newText = oldText + plate + ", ";
            plateView.setText(newText);
            Timestamp timestamp = Timestamp.now();
            registerClick(plate, timestamp);
            updateScore(plate, timestamp);
        }
    }

    /**
     * Queries firebase to find entries for clicked state.
     * Based on how many entries with a lower timestamp the
     * database has for that state, it will return a score value.
     *
     * @param state     The state name that was clicked
     * @param timestamp time clicked
     */
    public void updateScore(String state, Timestamp timestamp) {
        db.collection("state_clicks")
                .whereEqualTo("tripCode", tripCode)
                .whereEqualTo("state", state)
                .whereLessThan("timestamp", timestamp)
                .get()
                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot queryDocumentSnapshots) {
                        int size = queryDocumentSnapshots.size();
                        int multiplier;
                        try {
                            multiplier = scoreMultiplier(state);
                            int incrementedScore;
                            switch(size) {
                                case 0:
                                    incrementedScore = 4 * multiplier;
                                    break;
                                case 1:
                                    incrementedScore = 3 * multiplier;
                                    break;
                                case 2:
                                    incrementedScore = 2 * multiplier;
                                    break;
                                default:
                                    incrementedScore = multiplier;
                                    break;
                            }
                            score += incrementedScore;
                            Toast.makeText(LicensePlateGame.this, "New score: " + score, Toast.LENGTH_LONG).show();
                            updateScoreInFirebase(incrementedScore);
                        } catch(NullPointerException e) {
                            multiplier = 0;
                            Log.w("Score Multiplier", "Null Pointer", e.fillInStackTrace());
                        }

                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {

                        Log.e("Score Value", "Failed to get it", e.fillInStackTrace());
                    }
                });

    }

    /**
     * Will update firebase database with an entry for the clicked state,
     * and the timestamp associated with that click
     * @param state Name of state clicked
     * @param timestamp Time clicked
     */
    public void registerClick(String state, Timestamp timestamp) {
        Map<String, Object> data = new HashMap<>();
        data.put("state", state);
        data.put("timestamp", timestamp);
        data.put("player", currentUserId);
        data.put("tripCode", tripCode);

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
        return scoreMultipliers.getOrDefault(state, 6);

    }

    /**
     * Sets the score multipliers for each state
     */
    public void setScoreMultipliers() {
        scoreMultipliers = new HashMap<String, Integer>();
        for(int i = 0; i < 50; i++) {
//            If integrating Google maps, this function will iterate through the alphabetical
//     * list of states, calculate how far they are from the current location, and set the
//     * multipliers based on that. Currently, it just sets the default score multipliers
            scoreMultipliers.put(statesAlphabetically[i], defaultMultipliers[i]);
        }
    }

    /**
     * Retrieves user's trip score from firebase
     */
    public void loadTripScore() {
        DocumentReference dr = db.collection("trips").document(tripCode);
        dr.get().addOnSuccessListener(new OnSuccessListener<DocumentSnapshot>() {
            @Override
            public void onSuccess(DocumentSnapshot documentSnapshot) {
                if (documentSnapshot.exists()) {
                    Map<String, Object> nestedMap = (Map<String, Object>) documentSnapshot.get("tripScores");
                    Long longScore = (Long) nestedMap.get(currentUserId);
                    score = longScore.intValue();
                    Toast.makeText(LicensePlateGame.this, "Starting score: " + score, Toast.LENGTH_LONG).show();

                } else {
                    Log.d("FirestoreData", "No such trip document");
                }
            }
        }).addOnFailureListener(new OnFailureListener() {
            @Override
            public void onFailure(@NonNull Exception e) {
                Log.w("FirestoreData", "Error getting trip document", e);
            }
        });

    }

    /**
     * Sends updated score to firebase
     */
    public void updateScoreInFirebase(int scoreIncrement) {
        DocumentReference docRef = db.collection("trips").document(tripCode);
        docRef.update("tripScores." + currentUserId, score);
        docRef = db.collection("users").document(currentUserId);
        docRef.update("globalScore", FieldValue.increment(scoreIncrement));
    }

    /**
     * Sets visibilities of state buttons upon game load
     */
    public void setStateVisibilities() {

        db.collection("state_clicks")
                .whereEqualTo("tripCode", tripCode)
                .whereEqualTo("player", currentUserId)
                .get()
                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot queryDocumentSnapshots) {

                        for (DocumentSnapshot document : queryDocumentSnapshots.getDocuments()) {
                            String stateName = (String) document.get("state");
                            String newstateName = stateName.toLowerCase();
                            newstateName = newstateName.replace(" ", "_");
                            int resId = getResources().getIdentifier(newstateName, "id", getPackageName());
                            if(resId != 0) {
                                Button b = findViewById(resId);
                                b.setVisibility(View.INVISIBLE);
                            } else {
                                String newText = plateView.getText().toString() + stateName + ", ";
                                plateView.setText(newText);
                            }
                        }

                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {

                        Log.e("Load States", "Firebase error", e.fillInStackTrace());
                    }
                });
    }
}
