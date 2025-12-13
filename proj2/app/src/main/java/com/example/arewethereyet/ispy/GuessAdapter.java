package com.example.arewethereyet.ispy;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.arewethereyet.R;

import java.util.List;

/**
 * Adapter for the guesses RecyclerView.
 */
public class GuessAdapter extends RecyclerView.Adapter<GuessAdapter.ViewHolder> {

    private final OnGuessClickListener onGuessClickListener;
    private List<Guess> guesses;

    /**
     * Interface for handling clicks on guesses.
     */
    public interface OnGuessClickListener {
        void onGuessClick(Guess guess);
    }

    /**
     * Provides a reference to the views for each data item.
     * Each data item is just a string in this case.
     */
    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView playerName;
        Button guessButton;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            playerName = itemView.findViewById(R.id.tv_player_name);
            guessButton = itemView.findViewById(R.id.btn_guess);
        }

        public TextView getPlayerName(){
            return playerName;
        }

        public Button getGuessButton(){
            return guessButton;
        }
    }

    /**
     * Initialize the dataset of the Adapter.
     * @param onGuessClickListener the onClickListener that will be called when a guess is clicked.
     * @param guesses the list of guesses that should display in the RecyclerView.
     */
    public GuessAdapter(OnGuessClickListener onGuessClickListener, List<Guess> guesses) {
        this.onGuessClickListener = onGuessClickListener;
        this.guesses = guesses;
    }

    @NonNull
    @Override
    /**
     * Create new views (invoked by the layout manager).
     * @param viewGroup the ViewGroup into which the new View will be added after it is bound to an adapter position.
     * @param viewType the view type of the new View.
     * @return a new ViewHolder that holds a View of the given view type
     */
    public ViewHolder onCreateViewHolder(ViewGroup viewGroup, int viewType) {
        View view = LayoutInflater.from(viewGroup.getContext())
                .inflate(R.layout.i_spy_item, viewGroup, false);
        return new ViewHolder(view);
    }

    @Override
    /**
     * Replace the contents of a view (invoked by the layout manager).
     * @param viewHolder the ViewHolder which should be updated to represent the contents of the item at the given position.
     * @param position the position of the item within the adapter's data set.
     */
    public void onBindViewHolder(ViewHolder viewHolder, final int position) {
        viewHolder.getPlayerName().setText(guesses.get(position).getUserName());
        viewHolder.getGuessButton().setText(guesses.get(position).getGuess());
        viewHolder.getGuessButton().setOnClickListener(v -> {
            if (onGuessClickListener != null) {
                onGuessClickListener.onGuessClick(guesses.get(position));
            }
        });
    }

    @Override
    /**
     * Return the size of your dataset (invoked by the layout manager).
     * @return the size of the guesses list.
     */
    public int getItemCount() {
        return guesses.size();
    }

    /**
     * Updates the list of guesses displayed in the RecyclerView.
     * @param newList the new list of guesses to display.
     */
    public void setGuesses(List<Guess> newList) {
        this.guesses.clear();
        this.guesses.addAll(newList);
        notifyDataSetChanged();
    }
}