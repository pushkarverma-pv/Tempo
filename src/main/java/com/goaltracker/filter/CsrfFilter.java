package com.goaltracker.filter;

import com.goaltracker.util.CsrfUtil;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.logging.Logger;

/** Gives each browser session a CSRF token and validates every form submission. */
public class CsrfFilter implements Filter {
    public static final String TOKEN_ATTRIBUTE = "csrfToken";
    private static final Logger LOGGER = Logger.getLogger(CsrfFilter.class.getName());

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;
        HttpSession session = req.getSession(false);

        if ("POST".equalsIgnoreCase(req.getMethod())) {
            String expected = session == null ? null : (String) session.getAttribute(TOKEN_ATTRIBUTE);
            if (!CsrfUtil.isValidToken(expected, req.getParameter(TOKEN_ATTRIBUTE))) {
                LOGGER.warning("Rejected POST with a missing or invalid CSRF token");
                resp.sendError(HttpServletResponse.SC_FORBIDDEN);
                return;
            }
        } else if (session == null && isPageRequest(req)) {
            session = req.getSession(true);
        }

        if (session != null && session.getAttribute(TOKEN_ATTRIBUTE) == null) {
            session.setAttribute(TOKEN_ATTRIBUTE, CsrfUtil.generateToken());
        }
        chain.doFilter(request, response);
    }

    private boolean isPageRequest(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        return path.isEmpty() || !path.substring(path.lastIndexOf('/') + 1).contains(".");
    }
}
