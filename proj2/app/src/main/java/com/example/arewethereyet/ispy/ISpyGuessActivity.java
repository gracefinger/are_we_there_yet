package com.example.arewethereyet.ispy;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.arewethereyet.R;
import com.example.arewethereyet.User;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ISpyGuessActivity extends AppCompatActivity {

    private String playerName;

    private TextView currentColorTextView;
    private TextView currentScoreTextView;
    private EditText guessEditText;
    private Button submitGuessBtn;

    private User user;
    private ISpyGameController game;

    //private GuessAdapter adapter;

    private static FirebaseFirestore FIRESTORE;
    private DocumentReference gameRef;

    private Button goToSpyBtn;

    private Context context;

    private final String gameCollectionID = "i_spy_games";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.i_spy_guess);
        context = this;

        currentColorTextView = findViewById(R.id.current_color);
        currentScoreTextView = findViewById(R.id.current_score);
        guessEditText = findViewById(R.id.edit_guess);
        submitGuessBtn = findViewById(R.id.button_submit_guess);
        goToSpyBtn = findViewById(R.id.button_go_to_spy);

        if (FIRESTORE == null) {
            FIRESTORE = FirebaseFirestore.getInstance();
        }

        Intent intent = getIntent();
        String game_id = intent.getStringExtra("game_id");
        String user_id = intent.getStringExtra("user_id");
        String trip_id = intent.getStringExtra("trip_id");

        ISpyGameController game = new ISpyGameController(game_id, trip_id);

        if (user_id != null) {
            gameRef = FIRESTORE.collection("i_spy_games").document(user_id);
        }

        List<Guess> guesses = new ArrayList<>();
        //adapter = new GuessAdapter(this::onGuessClick, guesses);

        FIRESTORE.collection("i_spy_games").document("test").get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String color = documentSnapshot.getString("current_color");
                        if (color != null && !color.isEmpty()) {
                            currentColorTextView.setText(color);
                            int colorResId;
                            switch (color) {
                                case "red":
                                    colorResId = R.color.red;
                                    break;
                                case "orange":
                                    colorResId = R.color.orange;
                                    break;
                                case "yellow":
                                    colorResId = R.color.yellow;
                                    break;
                                case "green":
                                    colorResId = R.color.green;
                                    break;
                                case "blue":
                                    colorResId = R.color.blue;
                                    break;
                                case "purple":
                                    colorResId = R.color.purple;
                                    break;
                                case "black":
                                    colorResId = R.color.black;
                                    break;
                                case "white":
                                    colorResId = R.color.white;
                                    break;
                                case "gray":
                                    colorResId = R.color.gray;
                                    break;
                                default:
                                    colorResId = android.R.color.transparent;
                                    break;
                            }
                            currentColorTextView.setBackgroundColor(getResources().getColor(colorResId));
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    Log.w("Firestore", "Error fetching color on Guess End", e);
                });


        submitGuessBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String guessText = guessEditText.getText().toString();
                if (!guessText.isEmpty()){
                    Guess guess = new Guess(guessText, playerName);
                    Map<String, Object> dataMap = new HashMap<>();
                    dataMap.put("guess", guessText);
                    dataMap.put("playerName", playerName);
//                    DocumentReference ref = FIRESTORE.collection("guesses").document();
//                    ref.set(dataMap);
//                    ref.update("time", FieldValue.serverTimestamp());
                    FIRESTORE.collection("i_spy_games").document("test").collection("guesses").add(dataMap);
                    //FIRESTORE.collection("i_spy_games").document("test").collection("guesses").update("time", FieldValue.serverTimestamp());
                } else {
                    Toast.makeText(context, "Must type a guess in order to submit", Toast.LENGTH_SHORT).show();
                }
            }
        });

        goToSpyBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(ISpyGuessActivity.this, ISpySpyActivity.class);
                String docID = "test";
                intent.putExtra("docID", docID);
                intent.putExtra("playerName", "grac");
                startActivity(intent);
            }
        });
    }
}
