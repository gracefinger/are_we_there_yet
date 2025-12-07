package com.example.arewethereyet.ispy;

import android.util.Log;

import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

public class ISpyGameController {
    private FirebaseFirestore FIRESTORE;
    private String gameId;
    private String tripId;
    private String driverId;
    private DocumentReference gameRef;
    private CollectionReference roundsCollectionRef;
    private DocumentReference tripRef;

    public ISpyGameController(String game_id, String trip_id, String driverId) {
        FIRESTORE = FirebaseFirestore.getInstance();
        this.gameId = game_id;
        this.tripId = trip_id;
        this.driverId = driverId;
        this.gameRef = FIRESTORE.collection("i_spy_games").document(game_id);
        this.tripRef = FIRESTORE.collection("trips").document(trip_id);
        this.roundsCollectionRef = gameRef.collection("rounds");

        // Check if the game document exists. If not, create it.
        gameRef.get().addOnSuccessListener(documentSnapshot -> {
            if (documentSnapshot.exists()) {
                Log.d("Firestore", "Game document " + game_id + " already exists. Joining game.");
                // Game exists, do nothing. The controller is ready.
            } else {
                Log.d("Firestore", "Game document " + game_id + " does not exist. Creating new game.");
                initializeNewGame(); // Call the creator method
            }
        }).addOnFailureListener(e -> {
            Log.e("Firestore", "Failed to check for game existence. This is a critical error.", e);
        });
    }

    private void initializeNewGame() {
        tripRef.get().addOnSuccessListener(tripSnapshot -> {
            if (!tripSnapshot.exists()) {
                Log.e("Firestore", "Cannot create game: Trip document " + tripId + " does not exist.");
                return;
            }
            List<String> playerIDs = (List<String>) tripSnapshot.get("members");
            if (playerIDs == null || playerIDs.isEmpty()) {
                Log.e("Firestore", "Cannot create game: No players found in trip document.");
                return;
            }
            com.google.firebase.firestore.WriteBatch batch = FIRESTORE.batch();

            // Prepare data for the new game document
            Map<String, Object> gamePlayerScores = new HashMap<>();
            ArrayList<String> roundOrder = new ArrayList<>();

            for (String playerID : playerIDs) {
                if (playerID.equals(driverId)) continue;
                gamePlayerScores.put(playerID, 0); // Initialize game score to 0
                DocumentReference roundRef = roundsCollectionRef.document();
                roundOrder.add(roundRef.getId()); // Add the new round's ID to our order list

                // Define the data for this new round document
                Map<String, Object> roundData = new HashMap<>();
                roundData.put("spy", playerID);
                roundData.put("spyHasChosen", false);
                roundData.put("color", "");
                batch.set(roundRef, roundData);
            }
            Map<String, Object> gameData = new HashMap<>();
            gameData.put("isActive", true);
            gameData.put("players", playerIDs);
            gameData.put("playerScores", gamePlayerScores);
            gameData.put("trip_id", this.tripId);
            gameData.put("roundOrder", roundOrder); // The list of all round IDs in sequence
            gameData.put("currentRoundId", roundOrder.get(0)); // The ID of the FIRST round
            batch.set(gameRef, gameData);

            batch.commit()
                    .addOnSuccessListener(aVoid -> Log.d("Game", "SUCCESS: Game document and all rounds created via batch write."))
                    .addOnFailureListener(e -> Log.e("Firestore", "CRITICAL: Failed to commit game creation batch.", e));

        }).addOnFailureListener(e -> Log.e("Firestore", "Trip fetch error during game creation", e));
    }


    /*private void initializeNewGame() {
        tripRef.get().addOnSuccessListener(tripSnapshot -> {
            List<String> playerIDs = (List<String>) tripSnapshot.get("members");
            if (playerIDs == null || playerIDs.isEmpty()) {
                Log.e("Firestore", "Cannot create game: No players found in trip document.");
                return;
            }

            // Prepare data for the new game document
            Map<String, Object> gamePlayerScores = new HashMap<>();
            ArrayList<String> roundOrder = new ArrayList<>();

            for (String playerID : playerIDs) {
                gamePlayerScores.put(playerID, 0); // Initialize game score to 0
                // For each player, create a round document where they are the spy
                DocumentReference roundRef = roundsCollectionRef.document();
                roundOrder.add(roundRef.getId()); // Add the new round's ID to our order list

                Map<String, Object> roundData = new HashMap<>();
                roundData.put("spy", playerID);
                roundData.put("spyHasChosen", false);
                roundData.put("color", "");
                roundRef.set(roundData); // Create the round document
            }

            // Now, create the main game document
            Map<String, Object> gameData = new HashMap<>();
            gameData.put("isActive", true);
            gameData.put("players", playerIDs);
            gameData.put("playerScores", gamePlayerScores);
            gameData.put("trip_id", this.tripId);
            gameData.put("roundOrder", roundOrder); // The list of all round IDs in sequence
            gameData.put("currentRoundId", roundOrder.get(0)); // The ID of the FIRST round

            gameRef.set(gameData)
                    .addOnSuccessListener(aVoid -> Log.d("Game", "Game document and all rounds created successfully."))
                    .addOnFailureListener(e -> Log.e("Firestore", "CRITICAL: Failed to create game document", e));

        }).addOnFailureListener(e -> Log.e("Firestore", "Trip fetch error during game creation", e));
    }

    /**
     * This method advances the game to the next round. It should be called when a guess is correct.
     * It reads the current state from Firestore and updates it.
     */
    public void advanceToNextRound() {
        gameRef.get().addOnSuccessListener(gameSnapshot -> {
            if (!gameSnapshot.exists()) return;

            String currentRoundId = gameSnapshot.getString("currentRoundId");
            List<String> roundOrder = (List<String>) gameSnapshot.get("roundOrder");

            if (currentRoundId == null || roundOrder == null) return;

            int currentIndex = roundOrder.indexOf(currentRoundId);
            if (currentIndex != -1 && currentIndex + 1 < roundOrder.size()) {
                // There is a next round
                String nextRoundId = roundOrder.get(currentIndex + 1);
                gameRef.update("currentRoundId", nextRoundId); // Atomically update the current round
            } else {
                // This was the last round
                endGame();
            }
        }).addOnFailureListener(e -> Log.e("Firestore", "Could not advance round.", e));
    }

    /**
     * Ends the game by setting its isActive flag to false.
     */
    private void endGame() {
        gameRef.update("isActive", false);
        tripRef.update("active_game", null)
                .addOnSuccessListener(aVoid -> Log.d("TripMenuActivity", "Cleared active_game from trip."))
                .addOnFailureListener(e -> Log.e("TripMenuActivity", "Failed to clear active_game.", e));
    }

    /**
     * Updates the score for a given player across game, trip, and global stats.
     * @param userID The ID of the player whose score to increase.
     */
    public void increasePlayerScore(String userID) {
        // Update user global score
        FIRESTORE.collection("users").document(userID).update("globalScore", FieldValue.increment(1));
        // Update user trip score
        tripRef.update("tripScores." + userID, FieldValue.increment(1));
        // Update user game score
        gameRef.update("playerScores." + userID, FieldValue.increment(1));
    }

    public String getCurrentRound() {
        AtomicReference<String> result = new AtomicReference<>();
        gameRef.get()
                .addOnSuccessListener(gameSnapshot -> {
                    if (!gameSnapshot.exists()) return;
                    result.set(gameSnapshot.getString("currentRoundId"));
                })
                .addOnFailureListener(e -> Log.e("Firestore", "Could not get current round.", e));
        return result.get();
    }

    public void submitGuess(Guess guess) {
        gameRef.get()
                .addOnSuccessListener(gameSnapshot -> {
                    if (!gameSnapshot.exists()) return;
                    String roundId = gameSnapshot.getString("currentRoundId");
                    DocumentReference guessRef = roundsCollectionRef.document(roundId).collection("guesses").document();
                    Map<String, Object> guessData = new HashMap<>();
                    guessData.put("user", guess.getPlayerID());
                    guessData.put("guess", guess.getGuess());
                    guessData.put("userName", guess.getUserName());
                    guessRef.set(guessData);
                    guessRef.update("time", FieldValue.serverTimestamp());
                })
                .addOnFailureListener(e -> Log.e("Firestore", "Could not get current round.", e));
    }

}