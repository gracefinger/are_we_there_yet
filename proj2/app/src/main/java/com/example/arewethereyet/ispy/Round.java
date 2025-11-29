package com.example.arewethereyet.ispy;

import com.example.arewethereyet.User;

import java.util.ArrayList;

public class Round {
    private User spy;
    private String color;
    private ArrayList<Guess> guesses;
    private boolean isActive;

    public Round (User spy, boolean isActive) {
        this.spy = spy;
        this.isActive = isActive;
    }

    public void setIsActive(boolean isActive) {
        this.isActive = isActive;
    }
}
