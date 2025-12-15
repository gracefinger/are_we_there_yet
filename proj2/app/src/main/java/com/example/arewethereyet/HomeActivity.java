package com.example.arewethereyet;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseAuth;

public class HomeActivity extends AppCompatActivity {

    private TextView helloTextView;
    private Button joinButton, createButton, leaderboardButton, myTripsButton;
    private ImageButton menuButton;
    private DrawerLayout drawerLayout;
    private NavigationView navigationView;

    /**
     * Called when the activity is created.
     * Initializes the home screen UI, sets up navigation buttons,
     * configures the navigation drawer, and handles logout behavior.
     *
     * @param savedInstanceState previously saved state, if any
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        helloTextView = findViewById(R.id.helloTextView);
        joinButton = findViewById(R.id.joinButton);
        createButton = findViewById(R.id.createButton);
        myTripsButton = findViewById(R.id.myTripsButton);
        leaderboardButton = findViewById(R.id.leaderboardButton);

        menuButton = findViewById(R.id.menuButton);
        drawerLayout = findViewById(R.id.drawer_layout);
        navigationView = findViewById(R.id.nav_view);

        String username = getIntent().getStringExtra("username");
        helloTextView.setText("Hello, " + username + "!");

        joinButton.setOnClickListener(v -> {
            Intent intent = new Intent(HomeActivity.this, JoinTripActivity.class);
            startActivity(intent);
        });

        createButton.setOnClickListener(v -> {
            Intent intent = new Intent(HomeActivity.this, CreateTripActivity.class);
            startActivity(intent);
        });

        myTripsButton.setOnClickListener(v -> {
            Intent intent = new Intent(HomeActivity.this, MyTripsActivity.class);
            startActivity(intent);
        });

        leaderboardButton.setOnClickListener(v -> {
            Intent intent = new Intent(HomeActivity.this, GlobalLeaderboardActivity.class);
            startActivity(intent);
        });

        menuButton.setOnClickListener(v -> {
            drawerLayout.openDrawer(GravityCompat.START);
        });

        navigationView.setNavigationItemSelectedListener(item -> {
            int id = item.getItemId();
//            if (id == R.id.nav_profile) {
//                Toast.makeText(this, "Profile clicked", Toast.LENGTH_SHORT).show();
//            } else
            if (id == R.id.nav_logout) {
                FirebaseAuth.getInstance().signOut();
                Toast.makeText(this, "Logged out", Toast.LENGTH_SHORT).show();
                Intent intent = new Intent(HomeActivity.this, MainActivity.class);
                startActivity(intent);
                finish();
            }
            drawerLayout.closeDrawers();
            return true;
        });
    }
}
