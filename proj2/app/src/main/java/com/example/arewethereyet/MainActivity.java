package com.example.arewethereyet;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.arewethereyet.ispy.ISpyGameController;
import com.example.arewethereyet.ispy.ISpyGuessActivity;
import com.example.arewethereyet.ispy.ISpySpyActivity;
import com.google.firebase.firestore.FirebaseFirestore;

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

//        Intent intent = new Intent(MainActivity.this, ISpyGuessActivity.class);
//        intent.putExtra("game_id", "testOneBillion");
//        intent.putExtra("trip_id", "AEMZK8");
//        startActivity(intent);

        String gameId = "TEST200";
        String tripId = "AEMZK8";

        // 1. Instantiate the controller. This will trigger its internal
        //    check-or-create logic asynchronously.
        //    (You don't need to hold a reference to it here).
        new ISpyGameController(gameId, tripId);

        // 2. Attach a ONE-TIME listener to the game document. This listener will
        //    wait for the document to actually exist before starting the next activity.
        FirebaseFirestore.getInstance()
                .collection("i_spy_games")
                .document(gameId)
                .addSnapshotListener((snapshot, e) -> {
                    if (e != null) {
                        Log.e("MainActivity", "Listen failed.", e);
                        return;
                    }

                    // 3. Check if the snapshot is valid and the document now exists.
                    // The `roundOrder` field is a good indicator that initialization is complete.
                    if (snapshot != null && snapshot.exists() && snapshot.contains("roundOrder")) {
                        Log.d("MainActivity", "Game document is ready. Starting ISpyGuessActivity.");

                        // 4. NOW it's safe to start the activity.
                        Intent intent = new Intent(MainActivity.this, ISpySpyActivity.class);
                        intent.putExtra("game_id", gameId);
                        intent.putExtra("trip_id", tripId);

                        // Use a flag to prevent launching multiple times if the listener fires again
                        // before the activity is destroyed.
                        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);

                        startActivity(intent);

                        // Since we're done, finish MainActivity so you can't go back to it.
                        //finish();
                    }
                });
    }
}