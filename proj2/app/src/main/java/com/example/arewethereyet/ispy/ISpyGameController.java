package com.example.arewethereyet.ispy;

import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.google.firebase.firestore.ListenerRegistration;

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

    // LIVE DATA FOR UI
    private final MutableLiveData<Boolean> _isInitialized = new MutableLiveData<>(false);
    private final MutableLiveData<String> _currentRoundId = new MutableLiveData<>();
    private final MutableLiveData<List<Guess>> _guesses = new MutableLiveData<>();
    private final MutableLiveData<String> _currentColor = new MutableLiveData<>();
    private final MutableLiveData<Boolean> _isRoundOver = new MutableLiveData<>(false);
    private final MutableLiveData<String> _currentRoundSpyId = new MutableLiveData<>();

    // --- LISTENER REGISTRATIONS ---
    private ListenerRegistration gameListener;
    private ListenerRegistration roundListener;

    // --- PUBLIC GETTERS FOR LIVE DATA ---
    public LiveData<Boolean> isInitialized() { return _isInitialized; }
    public LiveData<String> getCurrentRoundId() { return _currentRoundId; }
    public LiveData<List<Guess>> getGuesses() { return _guesses; }
    public LiveData<String> getCurrentColor() { return _currentColor; }
    public LiveData<Boolean> isRoundOver() { return _isRoundOver; }
    public LiveData<String> getCurrentRoundSpyId() { return _currentRoundSpyId; }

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
                _isInitialized.postValue(true);
                attachGameListener();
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

            Map<String, Object> tripData = new HashMap<>();
            tripData.put("active_game", gameId);
            batch.update(tripRef, tripData);

            batch.commit()
                    .addOnSuccessListener(aVoid -> {
                        Log.d("Game", "SUCCESS: Game document and all rounds created via batch write.");
                        _isInitialized.postValue(true);
                        attachGameListener();
                    })
                    .addOnFailureListener(e -> {
                        Log.e("Firestore", "CRITICAL: Failed to commit game creation batch.", e);
                        _isInitialized.postValue(false);
                    });

        }).addOnFailureListener(e -> {
            Log.e("Firestore", "Trip fetch error during game creation", e);
            _isInitialized.postValue(false);
        });
    }

    private void attachGameListener() {
        if (gameListener != null) gameListener.remove(); // Avoid duplicate listeners
        gameListener = gameRef.addSnapshotListener((gameSnapshot, e) -> {
            if (e != null || gameSnapshot == null || !gameSnapshot.exists()) {
                // Handle error or game deletion
                _isRoundOver.postValue(true); // Signal game over
                return;
            }

            Boolean isActive = gameSnapshot.getBoolean("isActive");
            if (isActive != null && !isActive) {
                _isRoundOver.postValue(true); // Signal game over
                return;
            }

            // When the round changes, switch the round listener
            String currentRoundId = gameSnapshot.getString("currentRoundId");
            if (currentRoundId != null) {
                _currentRoundId.postValue(currentRoundId);
                attachRoundListener(gameRef.collection("rounds").document(currentRoundId));
            }
        });
    }

    private void attachRoundListener(DocumentReference roundRef) {
        if (roundListener != null) roundListener.remove(); // Avoid duplicate listeners
        roundListener = roundRef.addSnapshotListener((roundSnapshot, e) -> {
            if (e != null || roundSnapshot == null || !roundSnapshot.exists()) {
                // Handle error or round deletion
                return;
            }

            // Update LiveData with spy ID
            _currentRoundSpyId.postValue(roundSnapshot.getString("spy"));

            // Update LiveData with color
            _currentColor.postValue(roundSnapshot.getString("color"));

            // Update LiveData with the list of guesses
            ArrayList<Object> guessesArray = (ArrayList<Object>) roundSnapshot.get("guesses");
            List<Guess> newGuesses = new ArrayList<>();
            if (guessesArray != null) {
                for (Object guessData : guessesArray) {
                    if (guessData instanceof Map) {
                        Map<String, String> map = (Map<String, String>) guessData;
                        newGuesses.add(new Guess(map.get("guess"), map.get("userID"), map.get("username")));
                    }
                }
            }
            _guesses.postValue(newGuesses);
        });
    }

    public void setSpyColor(String color) {
        // Get the current round ID from the LiveData
        String roundId = _currentRoundId.getValue();

        if (color != null && roundId != null) {
            // Use the roundId obtained from the LiveData
            gameRef.collection("rounds").document(roundId).update("color", color, "spyHasChosen", true)
                    .addOnSuccessListener(aVoid -> Log.d("Controller", "Successfully set color in round: " + roundId))
                    .addOnFailureListener(e -> Log.e("Controller", "Failed to set color in round: " + roundId, e));
        } else {
            Log.e("Firestore", "Invalid color provided or round ID is not yet available (roundId: " + roundId + ").");
        }
    }

    public void cleanupListeners() {
        if (gameListener != null) gameListener.remove();
        if (roundListener != null) roundListener.remove();
    }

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

    public void submitGuess(Guess guess) {
        gameRef.get()
                .addOnSuccessListener(gameSnapshot -> {
                    if (!gameSnapshot.exists()) return;
                    String roundId = gameSnapshot.getString("currentRoundId");
                    if (roundId != null) {
                        Map<String, String> newData = new HashMap<>();
                        newData.put("guess", guess.getGuess());
                        newData.put("username", guess.getUserName());
                        newData.put("userID", guess.getPlayerID());
                        //newData.put("time", String.valueOf(System.currentTimeMillis()));
                        roundsCollectionRef.document(roundId).update("guesses", FieldValue.arrayUnion(newData));
                    }
                })
                .addOnFailureListener(e -> Log.e("Firestore", "Could not get current round.", e));
    }

    public DocumentReference getGameRef() {
        return gameRef;
    }

    public CollectionReference getRoundsCollectionRef() {
        return roundsCollectionRef;
    }
}