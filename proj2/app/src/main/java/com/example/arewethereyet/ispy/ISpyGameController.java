package com.example.arewethereyet.ispy;

import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.firebase.firestore.DocumentSnapshot;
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

//    public ISpyGameController(String game_id, String trip_id, String driverId) {
//        FIRESTORE = FirebaseFirestore.getInstance();
//        this.gameId = game_id;
//        this.tripId = trip_id;
//        this.driverId = driverId;
//        this.gameRef = FIRESTORE.collection("i_spy_games").document(game_id);
//        this.tripRef = FIRESTORE.collection("trips").document(trip_id);
//        this.roundsCollectionRef = gameRef.collection("rounds");
//
//        // Use a transaction to atomically check for existence and create if necessary.
//        FIRESTORE.runTransaction(transaction -> {
//            // 1. Check if the game document exists.
//            if (transaction.get(gameRef).exists()) {
//                Log.d("Firestore", "Game document " + game_id + " already exists. Joining game.");
//                return null; // Game exists, do nothing within the transaction
//            } else {
//                // 2. If it does not exist, initialize and set the game data using the transaction.
//                Log.d("Firestore", "Game document " + game_id + " does not exist. Creating new game.");
//                createGameTransaction(transaction); // Delegate to the logic above
//                return null;
//            }
//        }).addOnSuccessListener(aVoid -> {
//            // Success listener fires after the transaction is complete (or if the transaction did nothing).
//            _isInitialized.postValue(true);
//            attachGameListener();
//        }).addOnFailureListener(e -> {
//            Log.e("Firestore", "Failed to check/create game via transaction. CRITICAL ERROR.", e);
//            _isInitialized.postValue(false);
//        });
//    }

    // ISpyGameController.java (Constructor)

    public ISpyGameController(String game_id, String trip_id, String driverId) {
        FIRESTORE = FirebaseFirestore.getInstance();
        this.gameId = game_id;
        this.tripId = trip_id;
        this.driverId = driverId;
        this.gameRef = FIRESTORE.collection("i_spy_games").document(game_id);
        this.tripRef = FIRESTORE.collection("trips").document(trip_id);
        this.roundsCollectionRef = gameRef.collection("rounds");

        // Use a transaction to atomically check for existence and create if necessary.
        FIRESTORE.runTransaction(transaction -> {
                    // --- 1. SYNCHRONOUS READS ---
                    // READ A: Check if the game document already exists.
                    if (transaction.get(gameRef).exists()) {
                        Log.d("Firestore", "Game document " + game_id + " already exists. Joining game.");
                        return null; // Game exists, end transaction.
                    }

                    // READ B: If game does NOT exist, synchronously read the trip data.
                    DocumentSnapshot tripSnapshot = transaction.get(tripRef);

                    // --- 2. GAME CREATION LOGIC (SYNCHRONOUS) ---
                    if (!tripSnapshot.exists()) {
                        // Handle error without throwing an exception or starting async work
                        Log.e("Firestore", "Cannot create game: Trip document " + tripId + " does not exist.");
                        return null; // Abort transaction gracefully
                    }

                    List<String> playerIDs = (List<String>) tripSnapshot.get("members");
                    if (playerIDs == null || playerIDs.isEmpty()) {
                        Log.e("Firestore", "Cannot create game: No players found.");
                        return null; // Abort transaction gracefully
                    }

                    // Prepare data (same logic as initializeNewGame)
                    Map<String, Object> gamePlayerScores = new HashMap<>();
                    ArrayList<String> roundOrder = new ArrayList<>();
                    Map<DocumentReference, Map<String, Object>> roundsToCreate = new HashMap<>();

                    for (String playerID : playerIDs) {
                        if (playerID.equals(driverId)) continue;
                        gamePlayerScores.put(playerID, 0);
                        DocumentReference roundRef = roundsCollectionRef.document(); // Get a new ID
                        roundOrder.add(roundRef.getId());

                        Map<String, Object> roundData = new HashMap<>();
                        roundData.put("spy", playerID);
                        roundData.put("spyHasChosen", false);
                        roundData.put("color", "");
                        roundsToCreate.put(roundRef, roundData);
                    }

                    Map<String, Object> gameData = new HashMap<>();
                    gameData.put("isActive", true);
                    gameData.put("players", playerIDs);
                    gameData.put("playerScores", gamePlayerScores);
                    gameData.put("trip_id", this.tripId);
                    gameData.put("roundOrder", roundOrder);
                    gameData.put("currentRoundId", roundOrder.get(0));

                    // --- 3. SYNCHRONOUS WRITES ---
                    transaction.set(gameRef, gameData); // Set the new game document

                    for (Map.Entry<DocumentReference, Map<String, Object>> entry : roundsToCreate.entrySet()) {
                        transaction.set(entry.getKey(), entry.getValue()); // Set the round documents
                    }

                    Map<String, Object> tripData = new HashMap<>();
                    tripData.put("active_game", gameId);
                    transaction.update(tripRef, tripData); // Update the trip document

                    Log.d("Game", "SUCCESS: Transaction prepared new game creation.");
                    return null; // Transaction callback must return immediately after setting up writes
                })
                .addOnSuccessListener(aVoid -> {
                    // This runs only AFTER the transaction has successfully committed
                    _isInitialized.postValue(true);
                    attachGameListener();
                })
                .addOnFailureListener(e -> {
                    Log.e("Firestore", "Failed to check/create game via transaction. CRITICAL ERROR.", e);
                    _isInitialized.postValue(false);
                });
    }

    private void createGameTransaction(com.google.firebase.firestore.Transaction transaction) {
        // 1. Fetch Trip Document using the Transaction
        DocumentReference tripRef = FIRESTORE.collection("trips").document(tripId);
        tripRef.get().addOnSuccessListener(tripSnapshot -> {
            if (!tripSnapshot.exists()) {
                Log.e("Firestore", "Cannot create game: Trip document " + tripId + " does not exist.");
                _isInitialized.postValue(false); // Signal failure to the UI
                return; // Exit if trip doesn't exist
            }

            List<String> playerIDs = (List<String>) tripSnapshot.get("members");
            if (playerIDs == null || playerIDs.isEmpty()) {
                Log.e("Firestore", "Cannot create game: No players found in trip document.");
                _isInitialized.postValue(false); // Signal failure
                return; // Exit if no players
            }

            Map<String, Object> gamePlayerScores = new HashMap<>();
            ArrayList<String> roundOrder = new ArrayList<>();
            Map<DocumentReference, Map<String, Object>> roundsToCreate = new HashMap<>();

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
                roundsToCreate.put(roundRef, roundData); // Store round data to be written in the transaction
            }

            // Prepare data for the new game document
            Map<String, Object> gameData = new HashMap<>();
            gameData.put("isActive", true);
            gameData.put("players", playerIDs);
            gameData.put("playerScores", gamePlayerScores);
            gameData.put("trip_id", this.tripId);
            gameData.put("roundOrder", roundOrder); // The list of all round IDs in sequence
            gameData.put("currentRoundId", roundOrder.get(0)); // The ID of the FIRST round

            // 2. Perform Writes within the Transaction
            // 2a. Set the new game document
            transaction.set(gameRef, gameData);

            // 2b. Set all the new round documents
            for (Map.Entry<DocumentReference, Map<String, Object>> entry : roundsToCreate.entrySet()) {
                transaction.set(entry.getKey(), entry.getValue());
            }

            // 2c. Update the trip document to point to the new game (critical update)
            Map<String, Object> tripData = new HashMap<>();
            tripData.put("active_game", gameId);
            transaction.update(tripRef, tripData);

        }).addOnFailureListener(e -> {
            // This is necessary to handle the case where the trip fetch fails
            Log.e("Firestore", "Trip fetch error during game creation inside transaction", e);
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

//            // Update LiveData with the list of guesses
//            ArrayList<Object> guessesArray = (ArrayList<Object>) roundSnapshot.get("guesses");
//            List<Guess> newGuesses = new ArrayList<>();
//            if (guessesArray != null) {
//                for (Object guessData : guessesArray) {
//                    if (guessData instanceof Map) {
//                        Map<String, String> map = (Map<String, String>) guessData;
//                        newGuesses.add(new Guess(map.get("guess"), map.get("userID"), map.get("username")));
//                    }
//                }
//            }
//            _guesses.postValue(newGuesses);

            ArrayList<Object> guessesArray = (ArrayList<Object>) roundSnapshot.get("guesses");
            List<Guess> newGuesses = new ArrayList<>();
            if (guessesArray != null) {
                for (Object guessData : guessesArray) {
                    if (guessData instanceof Map) {
                        Map<String, Object> map = (Map<String, Object>) guessData;

                        String guessText = (String) map.get("guess");
                        String userID = (String) map.get("userID");
                        String username = (String) map.get("username");

                        if (guessText != null && userID != null && username != null) {
                            newGuesses.add(new Guess(guessText, userID, username));
                        }
                    }
                }
            }
            //Log.d("Guesses Received", "guesses: " + newGuesses.get(0).toString());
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