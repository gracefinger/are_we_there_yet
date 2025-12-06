package com.example.arewethereyet;

public class Trip {
    private String name;
    private String tripCode;
    private String leaderId;
    private String leaderName;
    private boolean active;

    public Trip(String name, String tripCode, String leaderId, String leaderName, boolean active) {
        this.name = name;
        this.tripCode = tripCode;
        this.leaderId = leaderId;
        this.leaderName = leaderName;
        this.active = active;
    }

    public String getName() { return name; }
    public String getTripCode() { return tripCode; }
    public String getLeaderId() { return leaderId; }
    public String getLeaderName() { return leaderName; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) {
        this.active = active;
    }

}
