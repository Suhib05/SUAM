package com.suam.config;

import com.suam.dao.AuditLogDao;
import com.suam.dao.DashboardDao;
import com.suam.dao.UserDao;
import com.suam.service.AuthService;
import com.suam.service.DashboardService;
import com.suam.util.LoginRateLimiter;
import com.suam.util.PasswordHasher;

/**
 * Hand-wired singletons (no DI framework, by design). Servlets and filters get
 * their collaborators from here.
 */
public final class Services {

    private static final UserDao USER_DAO = new UserDao();
    private static final AuditLogDao AUDIT_DAO = new AuditLogDao();

    private static final AuthService AUTH = new AuthService(
            USER_DAO, AUDIT_DAO,
            new PasswordHasher(AppConfig.get().bcryptCost()),
            LoginRateLimiter.defaults());

    private static final DashboardService DASHBOARD =
            new DashboardService(new DashboardDao(), AppConfig.get().zone());

    private Services() {
    }

    public static AuthService auth() { return AUTH; }
    public static DashboardService dashboard() { return DASHBOARD; }
    public static AuditLogDao audit() { return AUDIT_DAO; }
}
