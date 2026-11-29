package com.goaltracker.model;

/** Current and longest consecutive-day time-log streaks. */
public class StreakSummary {
    private final int current;
    private final int longest;

    public StreakSummary(int current, int longest) {
        this.current = current;
        this.longest = longest;
    }

    public int getCurrent() { return current; }
    public int getLongest() { return longest; }
}
