package com.example.arewethereyet;

public class Guess {
    private String guess;
    private String playerName;

    public Guess(String guess, String playerName) {
        this.guess = guess;
        this.playerName = playerName;
    }

    public void setGuess(String guess) {
        this.guess = guess;
    }

    public void setPlayerName(String playerName) {
        this.playerName = playerName;
    }

    public String getPlayerName() {
        return playerName;
    }

    public String getGuess() {
        return guess;
    }
}
