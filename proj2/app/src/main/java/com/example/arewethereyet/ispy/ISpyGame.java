package com.example.arewethereyet.ispy;

import com.example.arewethereyet.User;

import java.util.ArrayList;

public class ISpyGame {
    private String game_id;
    private ArrayList<Round> rounds;
    private boolean isActive;
    private ArrayList<User> players;
    private int currRoundId;

    public ISpyGame(String game_id, ArrayList<User> players){
        this.game_id = game_id;
        this.players = players;
        for (int i = 0; i < players.size(); i++){
            // initialize each round as inactive with the specified player as the spy
            Round round = new Round(players.get(i), false);
            rounds.add(round);
        }
        isActive = true;
    }

    public void startRound(int roundID) {
        currRoundId = roundID;
        rounds.get(currRoundId).setIsActive(true);
        // TODO: change current spy and guess
    }
}
