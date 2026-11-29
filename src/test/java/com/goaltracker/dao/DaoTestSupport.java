package com.goaltracker.dao;

import com.goaltracker.exception.AppException;
import com.goaltracker.model.Goal;
import com.goaltracker.model.GoalType;
import com.goaltracker.model.Role;
import com.goaltracker.model.User;
import com.goaltracker.util.SchemaInit;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;

abstract class DaoTestSupport {
    static {
        System.setProperty("tempo.db.url", "jdbc:h2:mem:tempo-test;MODE=MySQL;DB_CLOSE_DELAY=-1");
        System.setProperty("tempo.db.user", "sa");
        System.setProperty("tempo.db.password", "");
    }

    protected void prepareDatabase() throws SQLException, java.io.IOException {
        SchemaInit.run();
        clearDatabase();
    }

    protected void clearDatabase() throws SQLException {
        try (Connection connection = com.goaltracker.util.DBUtil.getConnection();
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("DELETE FROM time_logs");
            statement.executeUpdate("DELETE FROM goals");
            statement.executeUpdate("DELETE FROM goal_types");
            statement.executeUpdate("DELETE FROM users");
        }
    }

    protected User createUser(UserDAO dao, String email) throws AppException {
        User user = new User();
        user.setName("Test user");
        user.setEmail(email);
        user.setPasswordHash("test-hash");
        user.setRole(Role.USER);
        user.setId(dao.create(user));
        return user;
    }

    protected GoalType createType(GoalTypeDAO dao) throws AppException {
        GoalType type = new GoalType();
        type.setName("Study");
        type.setMetric("Hours");
        type.setMaxTargetHours(100);
        type.setId(dao.create(type));
        return type;
    }

    protected Goal createGoal(GoalDAO dao, User user, GoalType type, String name) throws AppException {
        Goal goal = new Goal();
        goal.setUserId(user.getId());
        goal.setGoalTypeId(type.getId());
        goal.setName(name);
        goal.setTargetHours(1);
        goal.setDeadline(LocalDate.now().plusDays(2));
        goal.setId(dao.create(goal));
        return goal;
    }
}
