package com.example.arewethereyet;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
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
import androidx.core.app.ActivityCompat;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.maps.model.LatLng;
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

    private FusedLocationProviderClient fusedLocationClient;

    LatLng ulocation;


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

        getLocation();
        setStateVisibilities();
        loadTripScore();

    }

    /**
     * Onclick for state buttons
     * @param view state button
     */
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
     * On click for entering other plate
     * @param view button
     */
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
    public void setScoreMultipliers(boolean locationOn) {
        scoreMultipliers = new HashMap<>();

        if (locationOn) {
            SharedPreferences prefs = LicensePlateGame.this.getSharedPreferences("Multipliers", Context.MODE_PRIVATE);

            //use last multipliers in sharedpreferences while waiting for geocoder
            for (String s : statesAlphabetically) {
                int mult = prefs.getInt(s, 1);
                scoreMultipliers.put(s, mult);
            }

            SharedPreferences.Editor editor = prefs.edit();
            ExecutorService executor = Executors.newSingleThreadExecutor();
            executor.execute(() -> {
                Geocoder geocoder = new Geocoder(LicensePlateGame.this);

                List<Address> addresses = null;
                try {
                    addresses = geocoder.getFromLocation(ulocation.latitude, ulocation.longitude, 1);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
                String yourState = "";
                if (addresses != null && !addresses.isEmpty()) {
                    yourState = addresses.get(0).getAdminArea();
                    Log.d("State", "You're in: " + yourState);
                }

                for (int i = 0; i < 50; i++) {
                    if(!statesAlphabetically[i].equals(yourState)) {
                        try {
                            List<Address> addressList =
                                    geocoder.getFromLocationName(statesAlphabetically[i] + " USA", 1);

                            if (addressList != null && !addressList.isEmpty()) {
                                Address add = addressList.get(0);
                                float[] results = new float[1];
                                Location.distanceBetween(
                                        ulocation.latitude,
                                        ulocation.longitude,
                                        add.getLatitude(),
                                        add.getLongitude(),
                                        results
                                );
                                float distKm = results[0] / 1000f;
                                int mult;
                                if(distKm < 500) {
                                    mult = 1;
                                } else if(distKm < 1000) {
                                    mult = 2;
                                } else if(distKm < 1500) {
                                    mult = 3;
                                } else if(distKm < 2000) {
                                    mult = 4;
                                } else {
                                    mult = 5;
                                }
                                scoreMultipliers.put(statesAlphabetically[i], mult);
                                editor.putInt(statesAlphabetically[i], mult);
                                Log.i("LOCATION", "Distance to " + statesAlphabetically[i] + ": " + distKm);
                            }
                        } catch (IOException e) {
                            Log.e("Geocoder", "Error", e);
                        }
                    } else {
                        scoreMultipliers.put(statesAlphabetically[i], 1);
                    }


                }

                editor.apply();
                // Update UI on main thread
//                runOnUiThread(() -> {
//                    Toast.makeText(LicensePlateGame.this, "Your multipliers are updated", Toast.LENGTH_LONG).show();
//                });
            });
        } else {
            for (int i = 0; i < 50; i++) {
                scoreMultipliers.put(statesAlphabetically[i], defaultMultipliers[i]);
            }
            Toast.makeText(this,
                    "Warning: Not allowing location permissions will get you less points",
                    Toast.LENGTH_LONG).show();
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

    /**
     * Get the user's location
     */
    private void getLocation() {
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        if (ActivityCompat.checkSelfPermission(LicensePlateGame.this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            Log.w("LOCATION", "No permissions");
            ActivityCompat.requestPermissions(
                    this,
                    new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                    },
                    1001 // your request code
            );

            setScoreMultipliers(false);

            return;

        }
        fusedLocationClient.getLastLocation()
                .addOnSuccessListener(LicensePlateGame.this, new OnSuccessListener<Location>() {
                    @Override
                    public void onSuccess(Location location) {
                        // Got last known location. In some rare situations this can be null.
                        if (location != null) {
                            ulocation = new LatLng(location.getLatitude(), location.getLongitude());
                            Log.v("LOCATION", String.valueOf(ulocation));
                            setScoreMultipliers(true);
                        }
                        else {
                            Log.i("LOCATION", "location null");
                            setScoreMultipliers(false);
                        }
                    }
                }
                ).addOnFailureListener(LicensePlateGame.this, new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        Log.w("LOCATION", "Failure");
                        setScoreMultipliers(false);
                    }
                });
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == 1001) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                getLocation(); // retry now that permission is granted
            } else {
                Log.w("LOCATION", "User denied location permission");
            }
        }
    }

}
