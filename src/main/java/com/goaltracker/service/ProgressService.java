package com.goaltracker.service;

import com.goaltracker.model.Goal;
import com.goaltracker.model.ProgressSummary;
import com.goaltracker.model.StreakSummary;
import com.goaltracker.model.TimeLog;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** Builds the progress summary shown on the user dashboard (Collections + Streams). */
public class ProgressService {

    public ProgressSummary summarize(List<Goal> goals) {
        int completed = (int) goals.stream().filter(Goal::isCompleted).count();
        int overdue = (int) goals.stream().filter(Goal::isOverdue).count();
        int average = (int) Math.round(goals.stream().mapToInt(Goal::getProgressPercent).average().orElse(0));
        double hours = goals.stream().mapToLong(Goal::getLoggedMinutes).sum() / 60.0;
        var byType = goals.stream().collect(Collectors.groupingBy(Goal::getTypeName, TreeMap::new, Collectors.counting()));
        return new ProgressSummary(goals.size(), completed, overdue, average, hours, byType);
    }

    public StreakSummary streaks(List<TimeLog> logs) {
        Set<LocalDate> activeDays = logs.stream()
                .map(TimeLog::getStart)
                .map(java.time.LocalDateTime::toLocalDate)
                .collect(Collectors.toSet());
        int current = 0;
        LocalDate anchor = LocalDate.now();
        if (!activeDays.contains(anchor)) anchor = anchor.minusDays(1);
        while (activeDays.contains(anchor.minusDays(current))) current++;

        List<LocalDate> orderedDays = activeDays.stream().sorted().toList();
        int longest = 0;
        int run = 0;
        LocalDate previous = null;
        for (LocalDate day : orderedDays) {
            run = previous != null && day.equals(previous.plusDays(1)) ? run + 1 : 1;
            longest = Math.max(longest, run);
            previous = day;
        }
        return new StreakSummary(current, longest);
    }
}
