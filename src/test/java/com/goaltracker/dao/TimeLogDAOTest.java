package com.goaltracker.dao;

import static org.junit.jupiter.api.Assertions.*;

import com.goaltracker.model.Goal;
import com.goaltracker.model.GoalType;
import com.goaltracker.model.TimeLog;
import com.goaltracker.model.User;
import java.time.LocalDateTime;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TimeLogDAOTest extends DaoTestSupport {
    private final TimeLogDAO logs = new TimeLogDAO();
    private final GoalDAO goals = new GoalDAO();

    @BeforeEach
    void setUp() throws Exception { prepareDatabase(); }

    @AfterEach
    void tearDown() throws Exception { clearDatabase(); }

    @Test
    void createUpdateAndDeleteMaintainGoalCompletionTransactionally() throws Exception {
        User user = createUser(new UserDAO(), "log-owner@example.test");
        GoalType type = createType(new GoalTypeDAO());
        Goal goal = createGoal(goals, user, type, "Timed goal");
        TimeLog timeLog = new TimeLog();
        timeLog.setGoalId(goal.getId());
        timeLog.setStart(LocalDateTime.now().minusHours(2));
        timeLog.setEnd(LocalDateTime.now().minusHours(1));
        timeLog.setDurationMinutes(60);
        timeLog.setId(logs.create(timeLog));
        assertTrue(goals.findById(goal.getId()).isCompleted());
        assertEquals(1, logs.findByUser(user.getId()).size());

        timeLog.setDurationMinutes(30);
        timeLog.setStart(timeLog.getStart().plusMinutes(30));
        assertTrue(logs.update(timeLog));
        assertFalse(goals.findById(goal.getId()).isCompleted());
        assertEquals(30, logs.findById(timeLog.getId()).getDurationMinutes());

        timeLog.setDurationMinutes(60);
        assertTrue(logs.update(timeLog));
        assertTrue(goals.findById(goal.getId()).isCompleted());
        assertTrue(logs.delete(timeLog.getId()));
        assertFalse(goals.findById(goal.getId()).isCompleted());
    }

    @Test
    void missingTimeLogCanBeFoundAndDeletedWithoutSideEffects() throws Exception {
        assertNull(logs.findById(Integer.MAX_VALUE));
        assertFalse(logs.delete(Integer.MAX_VALUE));
        TimeLog timeLog = new TimeLog();
        timeLog.setId(Integer.MAX_VALUE);
        assertFalse(logs.update(timeLog));
    }
}
