package com.goaltracker.listener;

import com.goaltracker.dao.GoalDAO;
import com.goaltracker.dao.GoalTypeDAO;
import com.goaltracker.dao.UserDAO;
import com.goaltracker.exception.AppException;
import com.goaltracker.model.Goal;
import com.goaltracker.model.GoalType;
import com.goaltracker.model.Role;
import com.goaltracker.model.User;
import com.goaltracker.util.DBUtil;
import com.goaltracker.util.PasswordUtil;
import com.goaltracker.util.SchemaInit;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import java.io.IOException;
import java.sql.SQLException;
import java.util.*;
import java.util.concurrent.*;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Runs at application startup: creates the default admin and starts a background thread that
 * refreshes deadline reminders every 30 minutes (Multithreading + concurrent collections).
 */
@WebListener
public class AppInitListener implements ServletContextListener {
    public static final String REMINDERS = "reminders";
    private static final Logger LOGGER = Logger.getLogger(AppInitListener.class.getName());
    private ScheduledExecutorService scheduler;

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        ServletContext ctx = sce.getServletContext();
        LOGGER.info("Tempo application starting");
        try {
            SchemaInit.run();
            seedGoalTypes();
            LOGGER.info("Database ready");
        } catch (IOException | SQLException | AppException e) {
            LOGGER.log(Level.SEVERE, "Tempo database setup failed", e);
            throw new IllegalStateException("Tempo database setup failed", e);
        }
        try {
            createDefaultAdmin();
        } catch (AppException e) {
            LOGGER.log(Level.SEVERE, "Could not create default admin account", e);
            throw new IllegalStateException("Could not create default admin account", e);
        }

        Map<Integer, List<String>> reminders = new ConcurrentHashMap<>();
        ctx.setAttribute(REMINDERS, reminders);

        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "deadline-reminder");
            t.setDaemon(true);
            return t;
        });
        scheduler.scheduleAtFixedRate(() -> refresh(reminders), 0, 30, TimeUnit.MINUTES);
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        LOGGER.info("Tempo application stopping");
        if (scheduler != null) {
            scheduler.shutdown();
            try {
                if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                    LOGGER.warning("Reminder scheduler did not stop in time; forcing shutdown");
                    scheduler.shutdownNow();
                    if (!scheduler.awaitTermination(5, TimeUnit.SECONDS))
                        LOGGER.warning("Reminder scheduler did not terminate after forced shutdown");
                }
            } catch (InterruptedException e) {
                scheduler.shutdownNow();
                Thread.currentThread().interrupt();
                LOGGER.log(Level.WARNING, "Interrupted while stopping reminder scheduler", e);
            }
        }
        try {
            DBUtil.shutdown();
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Could not shut down database", e);
        }
        LOGGER.info("Tempo application stopped");
    }

    /** Inserts the starter goal types the first time the app runs against an empty database. */
    private void seedGoalTypes() throws AppException {
        GoalTypeDAO dao = new GoalTypeDAO();
        if (!dao.findAll().isEmpty()) return;
        String[][] seeds = {
            {"Study", "Hours of focused study", "300"},
            {"Fitness", "Hours of training", "200"},
            {"Career", "Hours of skill building", "400"},
            {"Personal", "Hours spent on the goal", "150"}
        };
        for (String[] seed : seeds) {
            GoalType t = new GoalType();
            t.setName(seed[0]);
            t.setMetric(seed[1]);
            t.setMaxTargetHours(Integer.parseInt(seed[2]));
            dao.create(t);
        }
    }

    private void createDefaultAdmin() throws AppException {
        UserDAO dao = new UserDAO();
        if (!dao.adminExists()) {
            User admin = new User();
            admin.setName("Administrator");
            admin.setEmail("admin@tempo.app");
            String envPassword = System.getenv("ADMIN_PASSWORD");
            boolean custom = envPassword != null && envPassword.length() >= 6;
            admin.setPasswordHash(PasswordUtil.hash(custom ? envPassword : "Admin@123"));
            admin.setRole(Role.ADMIN);
            dao.create(admin);
            LOGGER.info("Default admin created: admin@tempo.app");
        }
    }

    private void refresh(Map<Integer, List<String>> reminders) {
        LOGGER.info("Refreshing deadline reminders");
        try {
            Map<Integer, List<String>> fresh = new HashMap<>();
            for (Goal g : new GoalDAO().findDueSoon(3)) {
                String when = g.getDaysLeft() == 0 ? "today" : "in " + g.getDaysLeft() + " day(s)";
                fresh.computeIfAbsent(g.getUserId(), k -> new ArrayList<>())
                     .add("\"" + g.getName() + "\" is due " + when + " (" + g.getProgressPercent() + "% done)");
            }
            reminders.keySet().retainAll(fresh.keySet());
            fresh.forEach((userId, list) -> reminders.put(userId, List.copyOf(list)));
            LOGGER.info("Deadline reminder refresh completed");
        } catch (AppException e) {
            LOGGER.log(Level.SEVERE, "Deadline reminder refresh failed", e);
        }
    }
}
