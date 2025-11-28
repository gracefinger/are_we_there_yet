package com.example.arewethereyet;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firestore.v1.StructuredQuery;

import java.lang.reflect.Array;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import kotlin.collections.ArrayDeque;

public class ISpySpy extends AppCompatActivity {

    private Spinner colorSpinner;
    private RecyclerView recyclerView;
    private GuessAdapter adapter;

    private static FirebaseFirestore FIRESTORE;
    private DocumentReference gameRef;
    private CollectionReference guessesRef;

    private Button goToGuessBtn;
    private List<Guess> guesses;

    private void onGuessClick(Guess guess){
        // increase this guess's player's score
        FIRESTORE.collection("users").document("test").update("globalScore", FieldValue.increment(1));
        // TODO: update user's score in UI
//        int currScore = Integer.parseInt(currentScore.getText().toString());
//        currScore++;
//        currentScore.setText(Integer.toString(currScore));
        // TODO: switch to a new user as the spy
        // TODO: make this user into a guesser
        // TODO: update game state (null color and update current spy)
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.i_spy_spy);

        if (FIRESTORE == null) {
            FIRESTORE = FirebaseFirestore.getInstance();
        }

        Intent intent = getIntent();
        String docID = intent.getStringExtra("docID");

        if (docID != null) {
            gameRef = FIRESTORE.collection("i_spy_games").document(docID);
            guessesRef = gameRef.collection("guesses");
        }

        goToGuessBtn = findViewById(R.id.guess_screen_button);

        recyclerView = findViewById(R.id.recycler_guesses);

        guessesRef.addSnapshotListener((value, error) -> {
            if (error != null) return;
            ArrayList<Guess> newGuesses = new ArrayList<Guess>();
            for (DocumentSnapshot doc : value.getDocuments()) {
                Guess curr = new Guess(doc.getString("guess"), doc.getString("playerName"));
                newGuesses.add(curr);
            }
            adapter.setGuesses(newGuesses);
            adapter.notifyDataSetChanged();
        });

        guesses = new ArrayList<>();
        adapter = new GuessAdapter(this::onGuessClick, guesses);

        colorSpinner=findViewById(R.id.colorSpinner);
        ArrayAdapter<CharSequence> arrayAdapter = ArrayAdapter.createFromResource(
                this,
                R.array.colors,
                android.R.layout.simple_spinner_item
        );
        arrayAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        colorSpinner.setAdapter(arrayAdapter);

        colorSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if(position != 0){
                    String selected = parent.getItemAtPosition(position).toString();
                    int colorResId;
                    switch (selected) {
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
                    colorSpinner.setBackgroundColor(getResources().getColor(colorResId));
                    gameRef.update("current_color", selected)
                            .addOnSuccessListener(aVoid -> {
                                Log.d("Firestore", "Color updated to " + selected);
                            })
                            .addOnFailureListener(e -> {
                                Log.w("Firestore", "Error updating color", e);
                            });
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        goToGuessBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(ISpySpy.this, ISpyGuess.class);
                String docID = "test";
                intent.putExtra("docID", docID);
                intent.putExtra("playerName", "grac");
                startActivity(intent);
            }
        });

        /*
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        CollectionReference itemsRef = db.collection("items");

        // Listen for updates in ActivityA
        itemsRef.addSnapshotListener((value, error) -> {
            if (error != null) return;
            List<String> newItems = new ArrayList<>();
            for (DocumentSnapshot doc : value.getDocuments()) {
                newItems.add(doc.getString("name"));
            }
            adapter.setData(newItems);
            adapter.notifyDataSetChanged();
        });
         */
    }
}
