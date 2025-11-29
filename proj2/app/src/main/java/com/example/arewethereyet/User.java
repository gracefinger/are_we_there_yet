package com.example.arewethereyet;

public class User {
    private String user_id;
    private String username;
    private int globalScore;
    private int currISpyRoundScore;

    public User(String username, int globalScore){
        this.globalScore = globalScore;
        this.username = username;
    }

    public int getGlobalScore() {
        return globalScore;
    }

    public void setGlobalScore(int globalScore) {
        this.globalScore = globalScore;
    }

    public void incrementGlobalScore(int val){
        globalScore += val;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getUsername() {
        return username;
    }
}
