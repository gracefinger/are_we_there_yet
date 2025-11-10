package com.example.arewethereyet;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class GuessAdapter extends RecyclerView.Adapter<GuessAdapter.GuessViewHolder> {

    private final List<Guess> guesses = new ArrayList<>();
    private final OnGuessClickListener onGuessClickListener;

    public interface OnGuessClickListener {
        void onGuessClick(Guess guess);
    }

    public GuessAdapter(OnGuessClickListener listener) {
        this.onGuessClickListener = listener;
    }

    public static class GuessViewHolder extends RecyclerView.ViewHolder {
        TextView playerName;
        Button guessButton;

        public GuessViewHolder(@NonNull View itemView) {
            super(itemView);
            playerName = itemView.findViewById(R.id.tv_player_name);
            guessButton = itemView.findViewById(R.id.btn_guess);
        }
    }

    @NonNull
    @Override
    public GuessViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.i_spy_item, parent, false);
        return new GuessViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull GuessViewHolder holder, int position) {
        Guess guess = guesses.get(position);
        holder.playerName.setText(guess.getPlayerName());
        holder.guessButton.setText(guess.getGuess());

        holder.guessButton.setOnClickListener(v -> {
            if (onGuessClickListener != null) {
                onGuessClickListener.onGuessClick(guess);
            }
        });
    }

    @Override
    public int getItemCount() {
        return guesses.size();
    }

    // Add new guess dynamically
    public void addGuess(Guess guess) {
        guesses.add(guess);
        notifyItemInserted(guesses.size() - 1);
    }

    // Replace all guesses (e.g., resetting the list)
    public void setGuesses(List<Guess> newGuesses) {
        guesses.clear();
        guesses.addAll(newGuesses);
        notifyDataSetChanged();
    }

    // 🟥 Clear all guesses
    public void clearGuesses() {
        guesses.clear();
        notifyDataSetChanged();
    }
}
