package com.example.arewethereyet;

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

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ISpyGuess extends AppCompatActivity {

    private String playerName;
    private String userDocID;

    private TextView currentColor;
    private TextView currentScore;
    private EditText editGuess;
    private Button submitGuessBtn;

    private GuessAdapter adapter;

    private static FirebaseFirestore FIRESTORE;
    private DocumentReference gameRef;

    private Button goToSpyBtn;

    private Context context;

    private void onGuessClick(Guess guess){
        // increase this guess's player's score
        FIRESTORE.collection("users").document(guess.getUserDocID()).update("globalScore", FieldValue.increment(1));
        // TODO: update user's score in UI
        int currScore = Integer.parseInt(currentScore.getText().toString());
        currScore++;
        currentScore.setText(Integer.toString(currScore));
        // TODO: switch to a new user as the spy
        // TODO: make this user into a guesser
        // TODO: update game state (null color and update current spy)
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.i_spy_guess);

        context = this;

        currentColor = findViewById(R.id.current_color);
        currentScore = findViewById(R.id.current_score);
        editGuess = findViewById(R.id.edit_guess);
        submitGuessBtn = findViewById(R.id.button_submit_guess);
        goToSpyBtn = findViewById(R.id.button_go_to_spy);

        if (FIRESTORE == null) {
            FIRESTORE = FirebaseFirestore.getInstance();
        }

        Intent intent = getIntent();
        userDocID = intent.getStringExtra("docID");
        playerName = intent.getStringExtra("playerName");


        if (userDocID != null) {
            gameRef = FIRESTORE.collection("i_spy_games").document(userDocID);
        }

        List<Guess> guesses = new ArrayList<>();
        adapter = new GuessAdapter(this::onGuessClick, guesses);

        FIRESTORE.collection("i_spy_games").document("test").get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String color = documentSnapshot.getString("current_color");
                        if (color != null && !color.isEmpty()) {
                            currentColor.setText(color);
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
                            currentColor.setBackgroundColor(getResources().getColor(colorResId));
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    Log.w("Firestore", "Error fetching color on Guess End", e);
                });


        submitGuessBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String guessText = editGuess.getText().toString();
                if (!guessText.isEmpty()){
                    Guess guess = new Guess(guessText, playerName, userDocID);
                    adapter.addItem(guess);
                    Map<String, Object> dataMap = new HashMap<>();
                    dataMap.put("guess", guessText);
                    dataMap.put("playerName", playerName);
                    DocumentReference ref = FIRESTORE.collection("guesses").document();
                    ref.set(dataMap);
                    ref.update("time", FieldValue.serverTimestamp());
                    FIRESTORE.collection("i_spy_games").document("test").update("guesses", FieldValue.arrayUnion(dataMap));
                } else {
                    Toast.makeText(context, "Must type a guess in order to submit", Toast.LENGTH_SHORT).show();
                }
            }
        });

        goToSpyBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(ISpyGuess.this, ISpySpy.class);
                String docID = "test";
                intent.putExtra("docID", docID);
                intent.putExtra("playerName", "grac");
                startActivity(intent);
            }
        });
    }
}
