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

public class GuessAdapter extends RecyclerView.Adapter<GuessAdapter.ViewHolder> {

    private final OnGuessClickListener onGuessClickListener;
    private List<Guess> guesses;

    public interface OnGuessClickListener {
        void onGuessClick(Guess guess);
    }

    /**
     * Provide a reference to the type of views that you are using
     * (custom ViewHolder)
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
     * Initialize the dataset of the Adapter
     */
    public GuessAdapter(OnGuessClickListener onGuessClickListener, List<Guess> guesses) {
        this.onGuessClickListener = onGuessClickListener;
        this.guesses = guesses;
    }

    // Create new views (invoked by the layout manager)
    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(ViewGroup viewGroup, int viewType) {
        // Create a new view, which defines the UI of the list item
        View view = LayoutInflater.from(viewGroup.getContext())
                .inflate(R.layout.i_spy_item, viewGroup, false);

        return new ViewHolder(view);
    }

    // Replace the contents of a view (invoked by the layout manager)
    @Override
    public void onBindViewHolder(ViewHolder viewHolder, final int position) {
        // Get element from your dataset at this position and replace the
        // contents of the view with that element
        viewHolder.getPlayerName().setText(guesses.get(position).getUserName());
        viewHolder.getGuessButton().setText(guesses.get(position).getGuess());
        viewHolder.getGuessButton().setOnClickListener(v -> {
            if (onGuessClickListener != null) {
                onGuessClickListener.onGuessClick(guesses.get(position));
            }
        });
    }

    // Return the size of your dataset (invoked by the layout manager)
    @Override
    public int getItemCount() {
        return guesses.size();
    }

    public void setGuesses(List<Guess> newList) {
        this.guesses.clear();           // <-- Clear the EXISTING list
        this.guesses.addAll(newList);   // <-- Add all items from the new list into it
        notifyDataSetChanged();
    }

    public void addItem(Guess guess) {
        guesses.add(guess);
        notifyItemInserted(guesses.size() - 1);
    }

    public void removeItem(int position) {
        guesses.remove(position);
        notifyItemRemoved(position);
    }
}