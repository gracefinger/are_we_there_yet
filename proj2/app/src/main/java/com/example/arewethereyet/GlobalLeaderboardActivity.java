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

public class GlobalLeaderboardActivity extends AppCompatActivity {

    private RecyclerView leaderboardRecycler;
    private LeaderboardAdapter adapter;
    private List<UserScore> leaderboardList;

    private FirebaseFirestore db;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_global_leaderboard);

        leaderboardRecycler = findViewById(R.id.globalLeaderboardRecycler);

        leaderboardList = new ArrayList<>();
        adapter = new LeaderboardAdapter(leaderboardList);

        leaderboardRecycler.setLayoutManager(new LinearLayoutManager(this));
        leaderboardRecycler.setAdapter(adapter);

        db = FirebaseFirestore.getInstance();

        loadGlobalLeaderboard();
    }

    private void loadGlobalLeaderboard() {
        db.collection("users")
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    leaderboardList.clear();

                    for (var doc : querySnapshot.getDocuments()) {
                        String username = doc.getString("username");
                        Long scoreLong = doc.getLong("globalScore");
                        int score = scoreLong != null ? scoreLong.intValue() : 0;

                        if (username == null) username = doc.getId();

                        leaderboardList.add(new UserScore(username, score));
                    }

                    leaderboardList.sort((a, b) -> b.score - a.score);

                    adapter.notifyDataSetChanged();

                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Failed to load global leaderboard: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    Log.e("GlobalLeaderboard", "Error loading users", e);
                });
    }
}
