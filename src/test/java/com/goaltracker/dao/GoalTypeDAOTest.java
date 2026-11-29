package com.goaltracker.dao;

import static org.junit.jupiter.api.Assertions.*;

import com.goaltracker.exception.ValidationException;
import com.goaltracker.model.GoalType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GoalTypeDAOTest extends DaoTestSupport {
    private final GoalTypeDAO types = new GoalTypeDAO();

    @BeforeEach
    void setUp() throws Exception { prepareDatabase(); }

    @AfterEach
    void tearDown() throws Exception { clearDatabase(); }

    @Test
    void createsFindsUpdatesAndDeletesGoalType() throws Exception {
        GoalType type = createType(types);
        assertEquals("Study", types.findById(type.getId()).getName());
        assertEquals(1, types.findAll().size());

        type.setName("Learning");
        type.setMetric("Focused minutes");
        type.setMaxTargetHours(200);
        assertTrue(types.update(type));
        assertEquals("Learning", types.findById(type.getId()).getName());
        assertEquals("Focused minutes", types.findById(type.getId()).getMetric());

        assertTrue(types.delete(type.getId()));
        assertNull(types.findById(type.getId()));
        assertFalse(types.delete(type.getId()));
    }

    @Test
    void duplicateTypeNameIsRejected() throws Exception {
        createType(types);
        GoalType duplicate = new GoalType();
        duplicate.setName("Study");
        duplicate.setMetric("Another metric");
        assertThrows(ValidationException.class, () -> types.create(duplicate));
    }
}
