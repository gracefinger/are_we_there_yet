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

public class MyTripsActivity extends AppCompatActivity {

    private RecyclerView tripsRecyclerView;
    private MyTripsAdapter adapter;
    private List<Trip> tripList;

    private FirebaseFirestore db;
    private String currentUserId;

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
