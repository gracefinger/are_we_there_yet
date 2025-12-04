package com.example.arewethereyet.ispy;

import com.example.arewethereyet.User;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class Round {
    private User spy;
    private String color;
    private ArrayList<Guess> guesses;
    private boolean isActive;
    private CollectionReference guessesRef;
    private DocumentReference roundRef;

    public Round (User spy, CollectionReference guessesRef, DocumentReference roundRef) {
        this.spy = spy;
        this.guessesRef = guessesRef;
        this.roundRef = roundRef;
        isActive = false;
        guesses = new ArrayList<>();
    }

    public void setIsActive(boolean isActive) {
        this.isActive = isActive;
        roundRef.update("isActive", isActive);
    }

    public void setColor(String color) {
        this.color = color;
        roundRef.update("color", color);
    }

    public String getColor() {
        return color;
    }

    public void addGuess(Guess guess) {
        guesses.add(guess);
        Map<String, Object> data = new HashMap<>();
        data.put("guess", guess.getGuess());
        data.put("playerName", guess.getPlayerName());
        DocumentReference guessRef = guessesRef.document();
        guessRef.update(data);
        guessRef.update("time", FieldValue.serverTimestamp());
    }
}
