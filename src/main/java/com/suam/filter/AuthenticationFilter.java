package com.suam.filter;

import com.suam.config.Services;
import com.suam.dao.ShellDao;
import com.suam.dto.SessionUser;
import com.suam.model.Role;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.Map;
import java.util.Set;

/**
 * Authentication + route-level authorization for every request.
 *
 * <ol>
 *   <li>Public paths (login, setup, static assets) pass through.</li>
 *   <li>Everything else needs a logged-in user whose account is still active and whose
 *       session_version still matches the database.</li>
 *   <li>Admin-only route prefixes return 403 for Staff. Services repeat role checks
 *       for each operation — hiding a menu item is never the authorization.</li>
 * </ol>
 */
@WebFilter(filterName = "authentication")
public class AuthenticationFilter extends HttpFilter {

    private static final Set<String> PUBLIC_PATHS = Set.of("/login", "/setup", "/register", "/forgot-password",
            "/reset-password", "/favicon.ico");
    private static final String PUBLIC_PREFIX = "/assets/";

    /** Route prefix → roles allowed. Paths not listed are open to any signed-in user. */
    private static final Map<String, Set<Role>> ROLE_RULES = Map.of(
            "/users", Set.of(Role.ADMIN),
            "/suppliers", Set.of(Role.ADMIN),
            "/purchase-orders", Set.of(Role.ADMIN),
            "/inventory/adjust", Set.of(Role.ADMIN),
            "/reports", Set.of(Role.ADMIN),
            "/audit", Set.of(Role.ADMIN),
            "/products/new", Set.of(Role.ADMIN)
    );

    /** What the filter needs from the rest of the app — swapped for fakes in tests. */
    interface Gate {
        boolean sessionStillValid(SessionUser user);

        void accessDenied(SessionUser user, String path, String ip);

        ShellDao.Counts shellCounts();

        String zoneId();
    }

    private static final Gate DEFAULT_GATE = new Gate() {
        @Override
        public boolean sessionStillValid(SessionUser user) {
            return Services.auth().isSessionStillValid(user);
        }

        @Override
        public void accessDenied(SessionUser user, String path, String ip) {
            Services.audit().log(user.getId(), "ACCESS_DENIED", "ROUTE", null, path, ip);
        }

        @Override
        public ShellDao.Counts shellCounts() {
            return Services.shell().counts();
        }

        @Override
        public String zoneId() {
            return com.suam.config.AppConfig.get().zone().getId();
        }
    };

    private final Gate gate;

    public AuthenticationFilter() {
        this(DEFAULT_GATE);
    }

    AuthenticationFilter(Gate gate) {
        this.gate = gate;
    }

    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        String path = req.getRequestURI().substring(req.getContextPath().length());

        if (PUBLIC_PATHS.contains(path) || path.startsWith(PUBLIC_PREFIX)) {
            chain.doFilter(req, res);
            return;
        }

        HttpSession session = req.getSession(false);
        SessionUser user = session == null ? null : (SessionUser) session.getAttribute(SessionUser.SESSION_KEY);

        if (user == null) {
            res.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        if (!gate.sessionStillValid(user)) {
            session.invalidate();
            res.sendRedirect(req.getContextPath() + "/login?expired");
            return;
        }

        if (!isAllowed(path, user.getRole())) {
            gate.accessDenied(user, path, req.getRemoteAddr());
            res.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        req.setAttribute("currentUser", user);
        // Numbers the shell shows on every page (bell + pending requests). One cheap query.
        ShellDao.Counts counts = gate.shellCounts();
        req.setAttribute("shellAttention", counts.attention());
        req.setAttribute("zoneId", gate.zoneId());
        req.setAttribute("shellPending", user.isAdmin() ? counts.pendingUsers() : 0L);
        chain.doFilter(req, res);
    }

    static boolean isAllowed(String path, Role role) {
        for (Map.Entry<String, Set<Role>> rule : ROLE_RULES.entrySet()) {
            String prefix = rule.getKey();
            if (path.equals(prefix) || path.startsWith(prefix + "/")) {
                if (!rule.getValue().contains(role)) {
                    return false;
                }
            }
        }
        return true;
    }
}
