package com.suam.config;

import com.suam.dao.AuditLogDao;
import com.suam.dao.CategoryDao;
import com.suam.dao.DashboardDao;
import com.suam.dao.InventoryDao;
import com.suam.dao.PasswordResetDao;
import com.suam.dao.ProductDao;
import com.suam.dao.SettingsDao;
import com.suam.dao.ShellDao;
import com.suam.dao.UserDao;
import com.suam.service.AccountService;
import com.suam.service.AuthService;
import com.suam.service.DashboardService;
import com.suam.service.ProductService;
import com.suam.service.SettingsService;
import com.suam.service.UserAdminService;
import com.suam.util.LoginRateLimiter;
import com.suam.util.Mailer;
import com.suam.util.PasswordHasher;

/**
 * Hand-wired singletons (no DI framework, by design). Servlets and filters get
 * their collaborators from here.
 */
public final class Services {

    private static final AppConfig CONFIG = AppConfig.get();
    private static final UserDao USER_DAO = new UserDao();
    private static final AuditLogDao AUDIT_DAO = new AuditLogDao();
    private static final ShellDao SHELL_DAO = new ShellDao();
    private static final PasswordHasher HASHER = new PasswordHasher(CONFIG.bcryptCost());
    private static final Mailer MAILER = new Mailer(CONFIG);

    private static final AuthService AUTH = new AuthService(USER_DAO, AUDIT_DAO, HASHER, LoginRateLimiter.defaults());

    private static final AccountService ACCOUNTS = new AccountService(
            USER_DAO, new PasswordResetDao(), AUDIT_DAO, HASHER, MAILER, CONFIG);

    private static final UserAdminService USER_ADMIN = new UserAdminService(
            USER_DAO, AUDIT_DAO, ACCOUNTS, HASHER, MAILER, CONFIG);

    private static final SettingsService SETTINGS = new SettingsService(new SettingsDao(), AUDIT_DAO);

    private static final DashboardService DASHBOARD =
            new DashboardService(new DashboardDao(), CONFIG.zone());

    private static final ProductService PRODUCTS = new ProductService(
            new ProductDao(), new CategoryDao(), new InventoryDao(), AUDIT_DAO, CONFIG.zone());

    private Services() {
    }

    public static AuthService auth() { return AUTH; }
    public static DashboardService dashboard() { return DASHBOARD; }
    public static ProductService products() { return PRODUCTS; }
    public static AuditLogDao audit() { return AUDIT_DAO; }
    public static AccountService accounts() { return ACCOUNTS; }
    public static UserAdminService userAdmin() { return USER_ADMIN; }
    public static SettingsService settings() { return SETTINGS; }
    public static ShellDao shell() { return SHELL_DAO; }
}
