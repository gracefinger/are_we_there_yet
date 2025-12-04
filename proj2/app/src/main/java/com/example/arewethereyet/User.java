package com.example.arewethereyet;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class User {
    private FirebaseFirestore FIRESTORE = FirebaseFirestore.getInstance();
    private String user_id;
    private String username;
    private int globalScore;
    private int currISpyRoundScore;
    private DocumentReference userRef;

    public User(String user_id, String username, int globalScore){
        this.user_id = user_id;
        userRef = FIRESTORE.collection("users").document(user_id);
        this.globalScore = globalScore;
        this.username = username;
        Map<String, Object> data = new HashMap<>();
        data.put("username", username);
        data.put("globalScore", globalScore);
        userRef.update(data);
    }

    public int getGlobalScore() {
        return globalScore;
    }

    public void setGlobalScore(int globalScore) {
        this.globalScore = globalScore;
        userRef.update("globalScore", globalScore);
    }

    public void incrementGlobalScore(int val){
        globalScore += val;
        userRef.update("globalScore", globalScore);
    }

    public String getUsername() {
        return username;
    }

    public String getUser_id() { return user_id; }
}
