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

    public LeaderboardAdapter(List<UserScore> scores) {
        this.scores = scores;
    }

    @NonNull
    @Override
    public ScoreViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.leaderboard_item, parent, false);
        return new ScoreViewHolder(view);
    }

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

    @Override
    public int getItemCount() {
        return scores.size();
    }

    static class ScoreViewHolder extends RecyclerView.ViewHolder {
        TextView rankText, usernameText, scoreText;

        public ScoreViewHolder(@NonNull View itemView) {
            super(itemView);
            rankText = itemView.findViewById(R.id.rankText);
            usernameText = itemView.findViewById(R.id.usernameText);
            scoreText = itemView.findViewById(R.id.scoreText);
        }
    }
}
