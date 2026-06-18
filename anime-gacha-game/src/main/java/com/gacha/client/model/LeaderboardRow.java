package com.gacha.client.model;

/**
 * Model class representing a row inside Global Leaderboard.
 */
public class LeaderboardRow {
    private final int rank;
    private final String username;
    private final int level;
    private final int totalPower;

    public LeaderboardRow(int rank, String username, int level, int totalPower) {
        this.rank = rank;
        this.username = username;
        this.level = level;
        this.totalPower = totalPower;
    }

    public int getRank() {
        return rank;
    }

    public String getUsername() {
        return username;
    }

    public int getLevel() {
        return level;
    }

    public int getTotalPower() {
        return totalPower;
    }
}
