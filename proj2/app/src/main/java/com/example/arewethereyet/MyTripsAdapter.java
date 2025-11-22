package com.example.arewethereyet;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.arewethereyet.R;

import java.util.List;

public class MyTripsAdapter extends RecyclerView.Adapter<MyTripsAdapter.TripViewHolder> {

    private Context context;
    private List<Trip> tripList;

    public MyTripsAdapter(Context context, List<Trip> tripList) {
        this.context = context;
        this.tripList = tripList;
    }

    @NonNull
    @Override
    public TripViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.trip_item, parent, false);
        return new TripViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TripViewHolder holder, int position) {
        Trip trip = tripList.get(position);
        holder.tripNameTextView.setText(trip.getName());
        holder.leaderTextView.setText("Leader: " + trip.getLeaderName());
        holder.statusTextView.setText(trip.isActive() ? "Active" : "Ended");

        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(context, TripMenuActivity.class);
            intent.putExtra("tripCode", trip.getTripCode());
            intent.putExtra("tripName", trip.getName());
            context.startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return tripList.size();
    }

    static class TripViewHolder extends RecyclerView.ViewHolder {
        TextView tripNameTextView, leaderTextView, statusTextView;

        public TripViewHolder(@NonNull View itemView) {
            super(itemView);
            tripNameTextView = itemView.findViewById(R.id.tripNameText);
            leaderTextView = itemView.findViewById(R.id.tripLeaderText);
            statusTextView = itemView.findViewById(R.id.tripStatusText);
        }
    }
}
