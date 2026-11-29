package com.goaltracker.dao;

import static org.junit.jupiter.api.Assertions.*;

import com.goaltracker.model.Goal;
import com.goaltracker.model.GoalType;
import com.goaltracker.model.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GoalDAOTest extends DaoTestSupport {
    private final GoalDAO goals = new GoalDAO();
    private final UserDAO users = new UserDAO();
    private final GoalTypeDAO types = new GoalTypeDAO();

    @BeforeEach
    void setUp() throws Exception { prepareDatabase(); }

    @AfterEach
    void tearDown() throws Exception { clearDatabase(); }

    @Test
    void createsFindsUpdatesAndDeletesGoal() throws Exception {
        User user = createUser(users, "goal-owner@example.test");
        GoalType type = createType(types);
        Goal goal = createGoal(goals, user, type, "Initial goal");

        assertEquals("Initial goal", goals.findById(goal.getId()).getName());
        assertEquals(1, goals.findByUser(user.getId()).size());
        goal.setName("Updated goal");
        goal.setTargetHours(2);
        assertTrue(goals.update(goal));
        assertEquals("Updated goal", goals.findById(goal.getId()).getName());
        assertEquals(2, goals.findById(goal.getId()).getTargetHours());

        assertTrue(goals.delete(goal.getId()));
        assertNull(goals.findById(goal.getId()));
        assertFalse(goals.delete(goal.getId()));
    }

    @Test
    void missingGoalReturnsNullAndUncategorisedGoalCanBeCreated() throws Exception {
        User user = createUser(users, "uncategorised@example.test");
        Goal goal = new Goal();
        goal.setUserId(user.getId());
        goal.setName("No type");
        goal.setTargetHours(1);
        goal.setDeadline(java.time.LocalDate.now().plusDays(1));
        goal.setId(goals.create(goal));

        assertNull(goals.findById(Integer.MAX_VALUE));
        assertEquals(0, goals.findById(goal.getId()).getGoalTypeId());
    }
}
