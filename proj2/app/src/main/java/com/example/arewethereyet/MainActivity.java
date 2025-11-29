package com.example.arewethereyet;

import android.content.Intent;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.arewethereyet.ispy.ISpyGameController;
import com.example.arewethereyet.ispy.ISpyGuessActivity;

import java.util.ArrayList;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        Intent intent = new Intent(MainActivity.this, ISpyGuessActivity.class);
        String game_id = "TEST_game_id2";
        intent.putExtra("game_id", game_id);
        ArrayList<User> players = new ArrayList<>();
        players.add(new User("TEST_user1", "ally", 0));
        players.add(new User("TEST_user2", "andie", 0));
        players.add(new User("TEST_user3", "gracie", 0));
        ISpyGameController game = new ISpyGameController(game_id, players);
        startActivity(intent);
    }
}