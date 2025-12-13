package com.example.arewethereyet.ispy;

/**
 * A Guess represents a single guess made by a user in an ISpy game.
 */
public class Guess {
    private String userName;
    private String guess;
    private String playerID;

    /**
     * Default constructor required for Firestore.
     */
    public Guess() {}

    /**
     * Constructor for a Guess.
     *
     * @param guess The guesser's guess.
     * @param playerID The userID of the player that submitted the guess.
     * @param userName The username of the player that submitted the guess.
     */
    public Guess(String guess, String playerID, String userName) {
        this.guess = guess;
        this.playerID = playerID;
        this.userName = userName;
    }

    /**
     * Getter for the playerID.
     * @return The userID of the player that submitted the guess.
     */
    public String getPlayerID() {
        return playerID;
    }

    /**
     * Getter for the guess.
     * @return The guesser's guess.
     */
    public String getGuess() {
        return guess;
    }

    /**
     * Getter for the username.
     * @return The username of the player that submitted the guess.
     */
    public String getUserName(){
        return userName;
    }
}
