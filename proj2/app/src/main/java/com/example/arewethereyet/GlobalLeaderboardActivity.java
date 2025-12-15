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

/**
 * Activity that displays the global leaderboard.
 *
 * This leaderboard shows all users ranked by their global score,
 * retrieved from Firebase Firestore. The data is displayed using
 * a RecyclerView and sorted in descending order by score.
 */
public class GlobalLeaderboardActivity extends AppCompatActivity {

    private RecyclerView leaderboardRecycler;
    private LeaderboardAdapter adapter;
    private List<UserScore> leaderboardList;

    private FirebaseFirestore db;

    /**
     * Called when the activity is first created.
     * Initializes the RecyclerView, adapter, and database,
     * then loads the global leaderboard data.
     *
     * @param savedInstanceState previously saved state, if any
     */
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

    /**
     * Loads all users from Firestore and builds the global leaderboard.
     * User scores are retrieved, converted to integers, sorted in
     * descending order, and displayed in the RecyclerView.
     */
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
