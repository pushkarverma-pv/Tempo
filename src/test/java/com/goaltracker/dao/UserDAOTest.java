package com.goaltracker.dao;

import static org.junit.jupiter.api.Assertions.*;

import com.goaltracker.exception.ValidationException;
import com.goaltracker.model.Goal;
import com.goaltracker.model.GoalType;
import com.goaltracker.model.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class UserDAOTest extends DaoTestSupport {
    private final UserDAO users = new UserDAO();

    @BeforeEach
    void setUp() throws Exception { prepareDatabase(); }

    @AfterEach
    void tearDown() throws Exception { clearDatabase(); }

    @Test
    void createsFindsUpdatesAndDeletesUser() throws Exception {
        User user = createUser(users, "user@example.test");
        assertEquals(user.getId(), users.findById(user.getId()).getId());
        assertEquals(user.getId(), users.findByEmail(user.getEmail()).getId());

        user.setName("Updated user");
        user.setEmail("updated@example.test");
        user.setPasswordHash("new-hash");
        user.setActive(false);
        assertTrue(users.update(user));
        User updated = users.findById(user.getId());
        assertEquals("Updated user", updated.getName());
        assertEquals("updated@example.test", updated.getEmail());
        assertEquals("new-hash", updated.getPasswordHash());
        assertFalse(updated.isActive());

        assertTrue(users.delete(user.getId()));
        assertNull(users.findById(user.getId()));
        assertFalse(users.delete(user.getId()));
    }

    @Test
    void duplicateEmailIsRejected() throws Exception {
        createUser(users, "duplicate@example.test");
        User duplicate = new User();
        duplicate.setName("Duplicate");
        duplicate.setEmail("duplicate@example.test");
        duplicate.setPasswordHash("hash");
        assertThrows(ValidationException.class, () -> users.create(duplicate));
    }

    @Test
    void deleteRemovesGoalsAndLogsWithinTheTransaction() throws Exception {
        User user = createUser(users, "owner@example.test");
        GoalType type = createType(new GoalTypeDAO());
        Goal goal = createGoal(new GoalDAO(), user, type, "Transactional goal");
        TimeLogDAO logs = new TimeLogDAO();
        com.goaltracker.model.TimeLog timeLog = new com.goaltracker.model.TimeLog();
        timeLog.setGoalId(goal.getId());
        timeLog.setStart(java.time.LocalDateTime.now().minusHours(2));
        timeLog.setEnd(java.time.LocalDateTime.now().minusHours(1));
        timeLog.setDurationMinutes(60);
        timeLog.setId(logs.create(timeLog));

        assertTrue(users.delete(user.getId()));
        assertNull(users.findById(user.getId()));
        assertNull(new GoalDAO().findById(goal.getId()));
        assertNull(logs.findById(timeLog.getId()));
    }
}
