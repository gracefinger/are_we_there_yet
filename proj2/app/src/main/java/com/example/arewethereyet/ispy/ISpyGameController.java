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

/**
 * Controller for an ISpy game.
 */
public class ISpyGameController {
    private FirebaseFirestore FIRESTORE;
    private String gameId;
    private String tripId;
    private String driverId;
    private String currentUserId;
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
    private final MutableLiveData<Long> _currentPlayerScore = new MutableLiveData<>(0L);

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
    public LiveData<Long> getCurrentPlayerScore() { return _currentPlayerScore; }

    /**
     * Constructor for an ISpyGameController. Initializes a new game in Firebase if
     * the game does not already exist. Otherwise, joins an existing game.
     * @param game_id the ID of the game to create/join
     * @param trip_id the trip that this game belongs to
     * @param driverId the ID of the driver for this trip
     * @param currentUserId the current userID of the user who calls this method
     */
    public ISpyGameController(String game_id, String trip_id, String driverId, String currentUserId) {
        FIRESTORE = FirebaseFirestore.getInstance();
        this.gameId = game_id;
        this.tripId = trip_id;
        this.driverId = driverId;
        this.currentUserId = currentUserId;
        this.gameRef = FIRESTORE.collection("i_spy_games").document(game_id);
        this.tripRef = FIRESTORE.collection("trips").document(trip_id);
        this.roundsCollectionRef = gameRef.collection("rounds");

        // Use a transaction to atomically check for existence and create if necessary.
        FIRESTORE.runTransaction(transaction -> {
                    // Check if the game document already exists.
                    if (transaction.get(gameRef).exists()) {
                        Log.d("Firestore", "Game document " + game_id + " already exists. Joining game.");
                        return null; // Game exists, end transaction.
                    }

                    // If game does NOT exist, synchronously read the trip data.
                    DocumentSnapshot tripSnapshot = transaction.get(tripRef);

                    // Game Creation Logic (Synchronous)
                    if (!tripSnapshot.exists()) {
                        Log.e("Firestore", "Cannot create game: Trip document " + tripId + " does not exist.");
                        return null; // Abort transaction gracefully
                    }

                    List<String> playerIDs = (List<String>) tripSnapshot.get("members");
                    if (playerIDs == null || playerIDs.isEmpty()) {
                        Log.e("Firestore", "Cannot create game: No players found.");
                        return null; // Abort transaction gracefully
                    }

                    // Prepare data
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
                    _isInitialized.postValue(true);
                    attachGameListener();
                })
                .addOnFailureListener(e -> {
                    Log.e("Firestore", "Failed to check/create game via transaction. CRITICAL ERROR.", e);
                    _isInitialized.postValue(false);
                });
    }

    /**
     * Attaches a listener to the game document.
     */
    private void attachGameListener() {
        if (gameListener != null) gameListener.remove(); // Avoid duplicate listeners
        gameListener = gameRef.addSnapshotListener((gameSnapshot, e) -> {
            if (e != null || gameSnapshot == null || !gameSnapshot.exists()) {
                _isRoundOver.postValue(true);
                return;
            }

            Boolean isActive = gameSnapshot.getBoolean("isActive");
            if (isActive != null && !isActive) {
                _isRoundOver.postValue(true);
                return;
            }

            // Score listener logic
            if (currentUserId != null) {
                Long userScore = gameSnapshot.getLong("playerScores." + currentUserId);
                _currentPlayerScore.postValue(userScore != null ? userScore : 0L);
            }

            // When the round changes, switch the round listener
            String currentRoundId = gameSnapshot.getString("currentRoundId");
            if (currentRoundId != null) {
                _currentRoundId.postValue(currentRoundId);
                attachRoundListener(gameRef.collection("rounds").document(currentRoundId));
            }
        });
    }

    /**
     * Attaches a listener to the round document.
     * @param roundRef the document reference to the current round
     */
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
            _guesses.postValue(newGuesses);
        });
    }

    /**
     * Sets the color of the spy.
     * @param color the color to set
     */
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

    /**
     *  Destroys the listeners.
     */
    public void cleanupListeners() {
        if (gameListener != null) gameListener.remove();
        if (roundListener != null) roundListener.remove();
    }

    /**
     * Advances player to the next round.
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
        gameRef.update("playerScores." + userID, FieldValue.increment(1));    }

    /**
     * Parses and submits a guess to the current round in Firestore.
     * @param guess the Guess object to be submitted
     */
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

    /**
     * Getter for the game reference.
     * @return the game reference.
     */
    public DocumentReference getGameRef() {
        return gameRef;
    }

    /**
     * Getter for the rounds collection reference.
     * @return the rounds collection reference.
     */
    public CollectionReference getRoundsCollectionRef() {
        return roundsCollectionRef;
    }
}