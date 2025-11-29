package com.example.arewethereyet.ispy;

import com.example.arewethereyet.User;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class ISpyGameController {
    private FirebaseFirestore FIRESTORE;
    private String game_id;
    private ArrayList<Round> rounds;
    private boolean isActive;
    private ArrayList<User> players;
    private int currRoundId;
    private DocumentReference gameRef;
    private CollectionReference roundsCollectionRef;

    public ISpyGameController(String game_id, ArrayList<User> players){
        FIRESTORE = FirebaseFirestore.getInstance();
        gameRef = FIRESTORE.collection("i_spy_games").document(game_id);
        this.game_id = game_id;
        this.players = players;
        rounds = new ArrayList<>();

        // add data for new game to database
        Map<String, Object> dataMap = new HashMap<>();
        dataMap.put("isActive", isActive);
        dataMap.put("players", players);
        dataMap.put("currRoundId", currRoundId);
        gameRef.update(dataMap);
        roundsCollectionRef = gameRef.collection("rounds");
        for (int i = 0; i < players.size(); i++){
            // initialize each round as inactive with the specified player as the spy
            DocumentReference roundRef = roundsCollectionRef.document();
            Map<String, Object> data = new HashMap<>();
            data.put("spy", players.get(i));
            data.put("isActive", false);
            data.put("color", null);
            roundRef.update(data);
            CollectionReference guessesRef = roundRef.collection("guesses");
            Round round = new Round(players.get(i), guessesRef, roundRef);
            rounds.add(round);
        }
        isActive = true;
        currRoundId = -1;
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
