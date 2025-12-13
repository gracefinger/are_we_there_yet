package com.example.arewethereyet.ispy;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.MutableLiveData;

import java.util.List;

/**
 * ViewModel for the ISpy game.
 */
public class ISpyGameViewModel extends ViewModel {

    private ISpyGameController gameController;
    private MutableLiveData<Boolean> isInitializedLiveData;

    public ISpyGameViewModel() {}

    /**
     * Initializes the ViewModel with a specific Game ID and observes it
     * to know when the game is ready to be joined. This is called when an active_game
     * is detected in the trip document.
     * @param gameId The ID of the I-Spy game to join.
     * @param tripId The ID of the trip that the game belongs to.
     * @param driverId The ID of the driver for the trip.
     * @param currentUserId The ID of the current user.
     */
    public void init(String gameId, String tripId, String driverId, String currentUserId) {
        if (gameController != null) {
            return;
        }
        gameController = new ISpyGameController(gameId, tripId, driverId, currentUserId);
        isInitializedLiveData = (MutableLiveData<Boolean>) gameController.isInitialized();
    }

    /**
     * Getter for the isInitialized LiveData.
     * @return the isInitialized LiveData.
     */
    public LiveData<Boolean> isInitialized() {
        if (isInitializedLiveData == null) {
            return new MutableLiveData<>(false);
        }
        return isInitializedLiveData;
    }

    /**
     * Getter for the game controller.
     * @return the game controller.
     */
    public ISpyGameController getGameController() {
        return this.gameController;
    }

    /**
     * Getter for the guesses LiveData.
     * @return the guesses LiveData.
     */
    public LiveData<List<Guess>> getGuesses() {
        return gameController.getGuesses();
    }

    /**
     * Getter for the current color LiveData.
     * @return the current color LiveData.
     */
    public LiveData<String> getCurrentColor() {
        return gameController.getCurrentColor();
    }

    /**
     * Getter for the isRoundOver LiveData.
     * @return the isRoundOver LiveData.
     */
    public LiveData<Boolean> isRoundOver() {
        return gameController.isRoundOver();
    }

    /**
     * Getter for the current round spy ID LiveData.
     * @return the current round spy ID LiveData.
     */
    public LiveData<String> getCurrentRoundSpyId() {
        return gameController.getCurrentRoundSpyId();
    }

    /**
     * Getter for the current round ID LiveData.
     * @return the current round ID LiveData.
     */
    public LiveData<String> getCurrentRoundId() {
        return gameController.getCurrentRoundId();
    }

    /**
     * Getter for the current player score LiveData.
     * @return the current player score LiveData.
     */
    public LiveData<Long> getCurrentPlayerScore() {
        return gameController.getCurrentPlayerScore();
    }

    /**
     * Sets the color for the spy of the current round.
     * @param color the color the spy selected
     */
    public void setSpyColor(String color) {
        gameController.setSpyColor(color);
    }

    @Override
    /**
     * Cleans up the listeners when the ViewModel is destroyed.
     */
    protected void onCleared() {
        super.onCleared();
        if (gameController != null) {
            gameController.cleanupListeners();
        }
    }
}