package com.suam.filter;

import com.suam.config.Services;
import com.suam.dto.SessionUser;
import com.suam.util.CsrfTokens;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.Set;

/**
 * Rejects any state-changing request (anything but GET/HEAD/OPTIONS) that does not
 * carry the session's CSRF token. Also exposes the token to JSPs as ${csrfToken}.
 */
@WebFilter(filterName = "csrf")
public class CsrfFilter extends HttpFilter {

    private static final Set<String> SAFE_METHODS = Set.of("GET", "HEAD", "OPTIONS");

    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        String path = req.getRequestURI().substring(req.getContextPath().length());
        if (path.startsWith("/assets/")) {
            chain.doFilter(req, res);
            return;
        }

        if (!SAFE_METHODS.contains(req.getMethod())) {
            HttpSession session = req.getSession(false);
            String submitted = req.getParameter(CsrfTokens.PARAM);
            if (submitted == null) {
                submitted = req.getHeader("X-CSRF-Token");
            }
            if (!CsrfTokens.isValid(session, submitted)) {
                SessionUser u = session == null ? null : (SessionUser) session.getAttribute(SessionUser.SESSION_KEY);
                Services.audit().log(u == null ? null : u.getId(), "CSRF_REJECTED", "ROUTE", null,
                        req.getMethod() + " " + path, req.getRemoteAddr());
                if (path.equals("/login") || path.equals("/setup") || path.equals("/register") || path.equals("/forgot-password")) {
                    // Usually just an expired pre-login session: send them back to a fresh form.
                    res.sendRedirect(req.getContextPath() + path + "?expired");
                } else {
                    res.sendError(HttpServletResponse.SC_FORBIDDEN);
                }
                return;
            }
        }

        // Every page that renders a form needs a token, so make sure one exists.
        HttpSession session = req.getSession(true);
        req.setAttribute("csrfToken", CsrfTokens.getOrCreate(session));
        chain.doFilter(req, res);
    }
}
