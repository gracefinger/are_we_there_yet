package com.example.arewethereyet;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

/**
 * MembersAdapter is a RecyclerView adapter for displaying a list of trip members.
 * It binds User objects to views in the RecyclerView, showing each member's name.
 */
public class MembersAdapter extends RecyclerView.Adapter<MembersAdapter.MemberViewHolder> {

    /**
     * The list of User objects representing trip members to display.
     */
    private List<User> members;

    /**
     * Constructs a new MembersAdapter with the specified list of members.
     *
     * @param members The list of User objects to display in the RecyclerView.
     *                Cannot be null but can be empty.
     */
    public MembersAdapter(List<User> members) {
        this.members = members;
    }

    /**
     * Called when RecyclerView needs a new ViewHolder of the given type to represent an item.
     * This method inflates the item layout and creates a new MemberViewHolder instance.
     *
     * @param parent The ViewGroup into which the new View will be added after it is bound to
     *               an adapter position.
     * @param viewType The view type of the new View. Not used in this implementation as all
     *                 items have the same layout.
     * @return A new MemberViewHolder that holds a View of the given view type.
     */
    @NonNull
    @Override
    public MemberViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_member, parent, false);
        return new MemberViewHolder(view);
    }

    /**
     * Called by RecyclerView to display the data at the specified position.
     * This method updates the contents of the ViewHolder to reflect the User at the given position.
     *
     * @param holder The MemberViewHolder which should be updated to represent the contents
     *               of the item at the given position in the data set.
     * @param position The position of the item within the adapter's data set.
     */
    @Override
    public void onBindViewHolder(@NonNull MemberViewHolder holder, int position) {
        User user = members.get(position);
        holder.memberName.setText(user.name != null ? user.name : "Unknown");
    }

    /**
     * Returns the total number of items in the data set held by the adapter.
     *
     * @return The total number of trip members in this adapter.
     */
    @Override
    public int getItemCount() {
        return members.size();
    }

    /**
     * MemberViewHolder describes an item view and metadata about its place within the RecyclerView.
     * Each MemberViewHolder holds references to the views that will be populated with member data.
     */
    static class MemberViewHolder extends RecyclerView.ViewHolder {
        /**
         * TextView that displays the member's name.
         */
        TextView memberName;

        /**
         * Constructs a new MemberViewHolder for the given item view.
         * Initializes view references by finding them in the inflated layout.
         *
         * @param itemView The view of the individual item in the RecyclerView.
         */
        public MemberViewHolder(@NonNull View itemView) {
            super(itemView);
            memberName = itemView.findViewById(R.id.memberName);
        }
    }
}