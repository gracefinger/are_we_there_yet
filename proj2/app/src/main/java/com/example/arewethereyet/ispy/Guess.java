package com.example.arewethereyet.ispy;

import com.example.arewethereyet.User;

public class Guess {
    private String guess_id;
    private String guess;
    private String playerName;
    private User user;

    public Guess() {}

    public Guess(String guess, String playerName) {
        this.guess = guess;
        this.playerName = playerName;
    }

    public String getPlayerName() {
        return playerName;
    }

    public String getGuess() {
        return guess;
    }

    public String getUserID() { return user.getUser_id(); }
}
