package com.example.arewethereyet;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.arewethereyet.R;

import java.util.List;

/**
 * MyTripsAdapter is a RecyclerView adapter for displaying a list of trips in MyTripsActivity.
 * It handles binding Trip objects to views and provides click listeners for trip selection.
 */
public class MyTripsAdapter extends RecyclerView.Adapter<MyTripsAdapter.TripViewHolder> {

    /**
     * The context in which the adapter is operating, used for inflating views and starting activities.
     */
    private Context context;

    /**
     * The list of Trip objects to display in the RecyclerView.
     */
    private List<Trip> tripList;

    /**
     * Constructs a new MyTripsAdapter with the specified context and trip list.
     *
     * @param context The context in which the adapter will operate.
     * @param tripList The list of Trip objects to display.
     */
    public MyTripsAdapter(Context context, List<Trip> tripList) {
        this.context = context;
        this.tripList = tripList;
    }

    /**
     * Called when RecyclerView needs a new ViewHolder of the given type to represent an item.
     * This method inflates the trip_item layout and creates a new TripViewHolder.
     *
     * @param parent The ViewGroup into which the new View will be added after it is bound to
     *               an adapter position.
     * @param viewType The view type of the new View. Not used in this implementation.
     * @return A new TripViewHolder that holds a View of the trip_item layout.
     */
    @NonNull
    @Override
    public TripViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.trip_item, parent, false);
        return new TripViewHolder(view);
    }

    /**
     * Called by RecyclerView to display the data at the specified position.
     * Binds trip data to the ViewHolder and sets up click listeners for trip selection.
     *
     * @param holder The TripViewHolder which should be updated to represent the contents
     *               of the item at the given position in the data set.
     * @param position The position of the item within the adapter's data set.
     */
    @Override
    public void onBindViewHolder(@NonNull TripViewHolder holder, int position) {
        Trip trip = tripList.get(position);
        holder.tripNameTextView.setText(trip.getName());
        holder.leaderTextView.setText("Leader: " + trip.getLeaderName());

        if (trip.isActive()) {
            holder.statusTextView.setText("Active");
            holder.statusTextView.setTextColor(Color.BLACK);
            holder.itemView.setAlpha(1f);
        } else {
            holder.statusTextView.setText("Ended");
            holder.statusTextView.setTextColor(Color.GRAY);
            holder.tripNameTextView.setTextColor(Color.GRAY);
            holder.leaderTextView.setTextColor(Color.GRAY);
            holder.itemView.setAlpha(0.6f);
        }

        holder.itemView.setOnClickListener(v -> {
            if (trip.isActive()) {
                Intent intent = new Intent(context, TripMenuActivity.class);
                intent.putExtra("tripCode", trip.getTripCode());

                if (context instanceof MyTripsActivity) {
                    ((MyTripsActivity) context).startActivityForResult(intent, 1001);
                }
            } else {
                Toast.makeText(context, "This trip has ended", Toast.LENGTH_SHORT).show();
            }
        });

    }

    /**
     * Returns the total number of items in the data set held by the adapter.
     *
     * @return The total number of trips in this adapter.
     */
    @Override
    public int getItemCount() {
        return tripList.size();
    }

    /**
     * TripViewHolder describes an item view and metadata about its place within the RecyclerView.
     * Each TripViewHolder holds references to the views that display trip information.
     */
    static class TripViewHolder extends RecyclerView.ViewHolder {
        /**
         * TextView that displays the trip name.
         */
        TextView tripNameTextView;

        /**
         * TextView that displays the trip leader's name.
         */
        TextView leaderTextView;

        /**
         * TextView that displays the trip status (Active/Ended).
         */
        TextView statusTextView;

        /**
         * Constructs a new TripViewHolder for the given item view.
         * Initializes view references by finding them in the inflated layout.
         *
         * @param itemView The view of the individual trip item in the RecyclerView.
         */
        public TripViewHolder(@NonNull View itemView) {
            super(itemView);
            tripNameTextView = itemView.findViewById(R.id.tripNameText);
            leaderTextView = itemView.findViewById(R.id.tripLeaderText);
            statusTextView = itemView.findViewById(R.id.tripStatusText);
        }
    }
}