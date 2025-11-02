package com.example.arewethereyet;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class HomeActivity extends AppCompatActivity {

    private TextView helloTextView;
    private Button joinButton, createButton, leaderboardButton;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        helloTextView = findViewById(R.id.helloTextView);
        joinButton = findViewById(R.id.joinButton);
        createButton = findViewById(R.id.createButton);
        leaderboardButton = findViewById(R.id.leaderboardButton);

        String username = getIntent().getStringExtra("username");
        helloTextView.setText("Hello, " + username + "!");

        joinButton.setOnClickListener(v -> {
            // TODO: open JoinTripActivity
        });

        createButton.setOnClickListener(v -> {
            // TODO: open CreateTripActivity
        });

        leaderboardButton.setOnClickListener(v -> {
            // TODO: open LeaderboardActivity
        });

    }


}