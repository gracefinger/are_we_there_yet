package com.example.arewethereyet;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

/**
 * MyTripsActivity displays a list of trips that the current user is a member of.
 * Users can view their active and completed trips and navigate to trip details.
 */
public class MyTripsActivity extends AppCompatActivity {

    /**
     * RecyclerView for displaying the list of trips.
     */
    private RecyclerView tripsRecyclerView;

    /**
     * Adapter for managing trip data and binding it to RecyclerView items.
     */
    private MyTripsAdapter adapter;

    /**
     * List of Trip objects representing the user's trips.
     */
    private List<Trip> tripList;

    /**
     * Firebase Firestore instance for database operations.
     */
    private FirebaseFirestore db;

    /**
     * Current user's unique identifier from Firebase Authentication.
     */
    private String currentUserId;

    /**
     * Called when the activity is first created.
     * Initializes the UI components, sets up the RecyclerView, and loads the user's trips.
     *
     * @param savedInstanceState If the activity is being re-initialized after previously
     *                           being shut down then this Bundle contains the data it most
     *                           recently supplied.
     */
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_trips);

        tripsRecyclerView = findViewById(R.id.myTripsRecyclerView);
        tripList = new ArrayList<>();
        adapter = new MyTripsAdapter(this, tripList);

        tripsRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        tripsRecyclerView.setAdapter(adapter);

        db = FirebaseFirestore.getInstance();
        currentUserId = FirebaseAuth.getInstance().getUid();

        loadUserTrips();
    }

    /**
     * Loads the current user's trips from Firebase Firestore.
     * Queries the trips collection for documents where the user's ID is in the members array.
     * Populates the tripList with Trip objects created from the query results.
     */
    private void loadUserTrips() {
        db.collection("trips")
                .whereArrayContains("members", currentUserId)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    tripList.clear();
                    for (var doc : querySnapshot.getDocuments()) {
                        String name = doc.getString("name");
                        String tripCode = doc.getString("tripCode");
                        String leaderId = doc.getString("leaderId");
                        String leaderName = doc.getString("leaderName");
                        boolean active = true;
                        if (doc.contains("active")) {
                            active = doc.getBoolean("active");
                        }

                        tripList.add(new Trip(name, tripCode, leaderId, leaderName, active));
                    }
                    adapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Failed to load trips: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                );
    }

    /**
     * Called when an activity started from this activity returns a result.
     * Handles the result from TripMenuActivity to update trip status when a trip is completed.
     *
     * @param requestCode The integer request code originally supplied to startActivityForResult(),
     *                    allowing identification of who this result came from.
     * @param resultCode The integer result code returned by the child activity through its setResult().
     * @param data An Intent, which can return result data to the caller.
     */
    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == 1001 && resultCode == RESULT_OK && data != null) {
            String tripCode = data.getStringExtra("tripCode");
            boolean completed = data.getBooleanExtra("completed", false);

            for (Trip t : tripList) {
                if (t.getTripCode().equals(tripCode)) {
                    t.setActive(!completed);
                    break;
                }
            }
            adapter.notifyDataSetChanged();
        }
    }

}