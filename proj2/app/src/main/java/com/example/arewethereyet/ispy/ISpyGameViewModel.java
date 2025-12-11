package com.example.arewethereyet.ispy;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.MutableLiveData;

import java.util.List;

public class ISpyGameViewModel extends ViewModel {

    private ISpyGameController gameController;
    private MutableLiveData<Boolean> isInitializedLiveData;

    public ISpyGameViewModel() {}

    public void init(String gameId, String tripId, String driverId, String currentUserId) {
        if (gameController != null) {
            return;
        }
        gameController = new ISpyGameController(gameId, tripId, driverId, currentUserId);
        isInitializedLiveData = (MutableLiveData<Boolean>) gameController.isInitialized();
    }

    public LiveData<Boolean> isInitialized() {
        if (isInitializedLiveData == null) {
            return new MutableLiveData<>(false);
        }
        return isInitializedLiveData;
    }

    public ISpyGameController getGameController() {
        return this.gameController;
    }

    public LiveData<List<Guess>> getGuesses() {
        return gameController.getGuesses();
    }

    public LiveData<String> getCurrentColor() {
        return gameController.getCurrentColor();
    }

    public LiveData<Boolean> isRoundOver() {
        return gameController.isRoundOver();
    }

    public LiveData<String> getCurrentRoundSpyId() {
        return gameController.getCurrentRoundSpyId();
    }

    public LiveData<String> getCurrentRoundId() {
        return gameController.getCurrentRoundId();
    }

    // NEW: Expose the current player's score from the controller
    public LiveData<Long> getCurrentPlayerScore() {
        return gameController.getCurrentPlayerScore();
    }

    public void setSpyColor(String color) {
        gameController.setSpyColor(color);
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        if (gameController != null) {
            gameController.cleanupListeners();
        }
    }
}