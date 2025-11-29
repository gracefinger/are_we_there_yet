package com.example.arewethereyet.ispy;

import com.example.arewethereyet.User;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class ISpyGame {
    private FirebaseFirestore FIRESTORE;
    private String game_id;
    private ArrayList<Round> rounds;
    private boolean isActive;
    private ArrayList<User> players;
    private int currRoundId;
    private DocumentReference gameRef;

    public ISpyGame(String game_id, ArrayList<User> players){
        FIRESTORE = FirebaseFirestore.getInstance();
        gameRef = FIRESTORE.collection("i_spy_games").document(game_id);
        this.game_id = game_id;
        this.players = players;
        rounds = new ArrayList<>();
        for (int i = 0; i < players.size(); i++){
            // initialize each round as inactive with the specified player as the spy
            Round round = new Round(players.get(i), false);
            rounds.add(round);
        }
        isActive = true;
        currRoundId = -1;
        Map<String, Object> dataMap = new HashMap<>();
        dataMap.put("isActive", isActive);
        dataMap.put("players", players);
        dataMap.put("currRoundId", currRoundId);
        gameRef.update(dataMap);
    }

    public void startRound(int roundID) {
        currRoundId = roundID;
        rounds.get(currRoundId).setIsActive(true);
        // TODO: change current spy and guess
    }
}
