package com.example.arewethereyet;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class LeaderboardAdapter extends RecyclerView.Adapter<LeaderboardAdapter.ScoreViewHolder> {

    private List<UserScore> scores;

    /**
     * Constructs a LeaderboardAdapter with the provided list of user scores.
     *
     * @param scores list of UserScore objects to display
     */
    public LeaderboardAdapter(List<UserScore> scores) {
        this.scores = scores;
    }

    /**
     * Creates a new ViewHolder for leaderboard items.
     *
     * @param parent the parent ViewGroup
     * @param viewType view type identifier
     * @return a new ScoreViewHolder instance
     */
    @NonNull
    @Override
    public ScoreViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.leaderboard_item, parent, false);
        return new ScoreViewHolder(view);
    }

    /**
     * Binds leaderboard data to the ViewHolder at the given position.
     * Displays the user's rank, username, and score, and applies
     * special background colors for the top three ranks.
     *
     * @param holder the ViewHolder to bind data to
     * @param position position in the list
     */
    @Override
    public void onBindViewHolder(@NonNull ScoreViewHolder holder, int position) {
        UserScore userScore = scores.get(position);
        holder.rankText.setText(String.valueOf(position + 1));
        holder.usernameText.setText(userScore.username);
        holder.scoreText.setText(String.valueOf(userScore.score));

        switch (position) {
            case 0:
                holder.itemView.setBackgroundColor(0xFFFFD700); // Gold
                break;
            case 1:
                holder.itemView.setBackgroundColor(0xFFC0C0C0); // Silver
                break;
            case 2:
                holder.itemView.setBackgroundColor(0xFFCD7F32); // Bronze
                break;
            default:
                holder.itemView.setBackgroundColor(0xFFFFFFFF); // Default
        }
    }

    /**
     * Returns the total number of leaderboard items.
     *
     * @return number of items in the leaderboard
     */
    @Override
    public int getItemCount() {
        return scores.size();
    }

    static class ScoreViewHolder extends RecyclerView.ViewHolder {
        TextView rankText, usernameText, scoreText;

        /**
         * ViewHolder that holds references to leaderboard item views.
         *
         * @param itemView the item view
         */
        public ScoreViewHolder(@NonNull View itemView) {
            super(itemView);
            rankText = itemView.findViewById(R.id.rankText);
            usernameText = itemView.findViewById(R.id.usernameText);
            scoreText = itemView.findViewById(R.id.scoreText);
        }
    }
}
