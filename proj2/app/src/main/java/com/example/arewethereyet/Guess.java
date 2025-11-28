package com.example.arewethereyet;

public class Guess {
    private String guess;
    private String playerName;
    private String userDocID;

    public Guess(String guess, String playerName, String userDocID) {
        this.guess = guess;
        this.playerName = playerName;
        this.userDocID = userDocID;
    }

    public String getPlayerName() {
        return playerName;
    }

    public String getGuess() {
        return guess;
    }

    public String getUserDocID() { return userDocID; }
}
