package com.example.arewethereyet.ispy;

import android.util.Log;

import com.example.arewethereyet.User;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

public class ISpyGameController {
    private FirebaseFirestore FIRESTORE;
    private String game_id;
    private ArrayList<Round> rounds;
    private boolean isActive;
    private ArrayList<User> players;
    private int currRoundId;
    private DocumentReference gameRef;
    private CollectionReference roundsCollectionRef;
    private String trip_id;
    private DocumentReference tripRef;

    public ISpyGameController(String game_id, String trip_id) {
        FIRESTORE = FirebaseFirestore.getInstance();
        gameRef = FIRESTORE.collection("i_spy_games").document(game_id);
        tripRef = FIRESTORE.collection("trips").document(trip_id);
        this.game_id = game_id;
        this.trip_id = trip_id;
        rounds = new ArrayList<>();
        players = new ArrayList<>();

        tripRef.get()
                .addOnSuccessListener(documentSnapshot -> {

                    List<String> playerIDs = (List<String>) documentSnapshot.get("members");
                    if (playerIDs == null || playerIDs.isEmpty()) {
                        Log.d("Firestore", "No players field found");
                        return;
                    }

                    // counter to know when all players are fetched
                    AtomicInteger remaining = new AtomicInteger(playerIDs.size());

                    for (String playerID : playerIDs) {
                        FIRESTORE.collection("users").document(playerID).get()
                                .addOnSuccessListener(userSnap -> {
                                    String username = userSnap.getString("username");
                                    int globalScore = userSnap.getDouble("globalScore").intValue();

                                    players.add(new User(playerID, username, globalScore));

                                    // When all players fetched
                                    if (remaining.decrementAndGet() == 0) {
                                        initializeGameAfterPlayersLoaded();
                                    }
                                })
                                .addOnFailureListener(e -> Log.e("Firestore", "User fetch error", e));
                    }
                })
                .addOnFailureListener(e -> Log.e("Firestore", "Trip fetch error", e));
    }

    private void initializeGameAfterPlayersLoaded() {
        // Add game document values
        Map<String, Object> dataMap = new HashMap<>();
        dataMap.put("isActive", isActive);
        dataMap.put("players", players);
        dataMap.put("currRoundId", currRoundId);

        gameRef.update(dataMap);

        roundsCollectionRef = gameRef.collection("rounds");

        // Create rounds for each player
        for (User player : players) {
            DocumentReference roundRef = roundsCollectionRef.document();

            Map<String, Object> data = new HashMap<>();
            data.put("spy", player);
            data.put("isActive", false);
            data.put("color", null);

            roundRef.update(data);

            CollectionReference guessesRef = roundRef.collection("guesses");
            rounds.add(new Round(player, guessesRef, roundRef));
        }

        isActive = true;
        currRoundId = -1;

        Log.d("Game", "Game fully initialized with " + players.size() + " players.");
    }


    public void endRound(int roundID){
        rounds.get(currRoundId).setIsActive(false);
    }

    public void startRound(int roundID) {
        currRoundId = roundID;
        rounds.get(currRoundId).setIsActive(true);
    }

    public void setCurrRoundColor(String color) {
        rounds.get(currRoundId).setColor(color);
    }

    public void endGame() {
        isActive = false;
        gameRef.update("isActive", false);
    }

    public void addGuessToRoundList(Guess guess) {
        rounds.get(currRoundId).addGuess(guess);
    }
}
