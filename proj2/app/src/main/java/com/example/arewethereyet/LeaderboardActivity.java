package com.example.arewethereyet;

import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class LeaderboardActivity extends AppCompatActivity {

    private RecyclerView leaderboardRecycler;
    private LeaderboardAdapter adapter;
    private List<UserScore> leaderboardList;

    private FirebaseFirestore db;
    private String tripCode;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_leaderboard);

        leaderboardRecycler = findViewById(R.id.leaderboardRecycler);
        leaderboardList = new ArrayList<>();
        adapter = new LeaderboardAdapter(leaderboardList);

        leaderboardRecycler.setLayoutManager(new LinearLayoutManager(this));
        leaderboardRecycler.setAdapter(adapter);

        db = FirebaseFirestore.getInstance();
        tripCode = getIntent().getStringExtra("tripCode");

        loadLeaderboard();
    }

    private void loadLeaderboard() {
        db.collection("trips").document(tripCode)
                .get()
                .addOnSuccessListener(doc -> {
                    if (!doc.exists()) return;

                    Map<String, Long> tripScores = (Map<String, Long>) doc.get("tripScores");
                    if (tripScores == null) return;

                    leaderboardList.clear();

                    for (String uid : tripScores.keySet()) {
                        int score = tripScores.get(uid).intValue();

                        db.collection("users").document(uid)
                                .get()
                                .addOnSuccessListener(userDoc -> {
                                    String username = userDoc.getString("username");
                                    if (username == null) username = uid;

                                    leaderboardList.add(new UserScore(username, score));

                                    leaderboardList.sort((a, b) -> b.score - a.score);

                                    adapter.notifyDataSetChanged();
                                })
                                .addOnFailureListener(e ->
                                        Log.e("Leaderboard", "Failed to fetch user " + uid + ": " + e.getMessage())
                                );
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Failed to load leaderboard: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                );
    }
}
