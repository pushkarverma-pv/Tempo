package com.goaltracker.servlet;

import com.goaltracker.dao.UserDAO;
import com.goaltracker.exception.AppException;
import com.goaltracker.exception.ValidationException;
import com.goaltracker.model.Role;
import com.goaltracker.model.User;
import com.goaltracker.util.PasswordUtil;
import com.goaltracker.util.Validator;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Allows signed-in users and admins to update their own password. */
@WebServlet({"/user/password", "/admin/password"})
public class PasswordServlet extends HttpServlet {
    private static final Logger LOGGER = Logger.getLogger(PasswordServlet.class.getName());
    private final UserDAO users = new UserDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        setPagePaths(req);
        req.getRequestDispatcher("/WEB-INF/views/change-password.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession();
        User sessionUser = (User) session.getAttribute("user");
        try {
            User user = users.findById(sessionUser.getId());
            if (user == null) throw new ValidationException("User account not found");
            if (!PasswordUtil.verify(req.getParameter("currentPassword"), user.getPasswordHash()))
                throw new ValidationException("Current password is incorrect");
            String newPassword = Validator.requirePasswordConfirmation(
                    req.getParameter("newPassword"), req.getParameter("confirmPassword"));
            user.setPasswordHash(PasswordUtil.hash(newPassword));
            users.update(user);
            flash(session, "Password updated successfully.", "ok");
        } catch (ValidationException e) {
            flash(session, e.getMessage(), "error");
        } catch (AppException e) {
            LOGGER.log(Level.SEVERE, "Could not update password for user id=" + sessionUser.getId(), e);
            flash(session, "Something went wrong. Please try again.", "error");
        }
        resp.sendRedirect(req.getContextPath() + passwordPath(sessionUser));
    }

    private void setPagePaths(HttpServletRequest req) {
        User user = (User) req.getSession().getAttribute("user");
        String path = passwordPath(user);
        req.setAttribute("passwordPath", path);
        req.setAttribute("dashboardPath", user.getRole() == Role.ADMIN ? "/admin/dashboard" : "/user/dashboard");
    }

    private String passwordPath(User user) {
        return user.getRole() == Role.ADMIN ? "/admin/password" : "/user/password";
    }

    private void flash(HttpSession session, String message, String type) {
        session.setAttribute("flash", message);
        session.setAttribute("flashType", type);
    }
}
