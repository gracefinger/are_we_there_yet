package com.example.arewethereyet.ispy;


import com.google.firebase.firestore.FirebaseFirestore;

public class Guess {
    private String userName;
    private String guess;
    private String playerID;

    public Guess() {}

    public Guess(String guess, String playerID, String userName) {
        this.guess = guess;
        this.playerID = playerID;
        this.userName = userName;
    }

    public String getPlayerID() {
        return playerID;
    }

    public String getGuess() {
        return guess;
    }

    public String getUserName(){
        return userName;
    }
}
