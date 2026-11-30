package com.suam.config;

import com.suam.dao.AuditLogDao;
import com.suam.dao.CustomerDao;
import com.suam.dao.PurchaseOrderDao;
import com.suam.dao.ReportDao;
import com.suam.dao.SaleDao;
import com.suam.dao.SupplierDao;
import com.suam.dao.CategoryDao;
import com.suam.dao.DashboardDao;
import com.suam.dao.InventoryDao;
import com.suam.dao.PasswordResetDao;
import com.suam.dao.ProductDao;
import com.suam.dao.SettingsDao;
import com.suam.dao.ShellDao;
import com.suam.dao.UserDao;
import com.suam.service.AccountService;
import com.suam.service.CustomerService;
import com.suam.service.InventoryService;
import com.suam.service.PurchaseOrderService;
import com.suam.service.ReportService;
import com.suam.service.SaleService;
import com.suam.service.SearchService;
import com.suam.service.SupplierService;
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

    // Week 2–3 modules
    private static final InventoryDao INVENTORY_DAO = new InventoryDao();
    private static final ProductDao PRODUCT_DAO = new ProductDao();
    private static final CustomerDao CUSTOMER_DAO = new CustomerDao();
    private static final SaleDao SALE_DAO = new SaleDao();
    private static final SupplierDao SUPPLIER_DAO = new SupplierDao();

    private static final InventoryService INVENTORY = new InventoryService(INVENTORY_DAO, AUDIT_DAO, CONFIG.zone());
    private static final CustomerService CUSTOMERS = new CustomerService(CUSTOMER_DAO, SALE_DAO, AUDIT_DAO, CONFIG.zone());
    private static final SaleService SALES = new SaleService(SALE_DAO, CUSTOMER_DAO, INVENTORY_DAO, AUDIT_DAO,
            CONFIG.zone(), CONFIG.currency());
    private static final SupplierService SUPPLIERS = new SupplierService(SUPPLIER_DAO, AUDIT_DAO);
    private static final PurchaseOrderService PURCHASE_ORDERS = new PurchaseOrderService(new PurchaseOrderDao(),
            SUPPLIER_DAO, PRODUCT_DAO, INVENTORY_DAO, AUDIT_DAO, CONFIG.zone());
    private static final ReportService REPORTS = new ReportService(new ReportDao(), AUDIT_DAO, CONFIG.zone());
    private static final SearchService SEARCH = new SearchService(PRODUCT_DAO, CUSTOMER_DAO, SALE_DAO, SUPPLIER_DAO, CONFIG.zone());

    private static final DashboardService DASHBOARD =
            new DashboardService(new DashboardDao(), CONFIG.zone());

    private static final ProductService PRODUCTS = new ProductService(
            PRODUCT_DAO, new CategoryDao(), INVENTORY_DAO, AUDIT_DAO, CONFIG.zone());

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
    public static InventoryService inventory() { return INVENTORY; }
    public static CustomerService customers() { return CUSTOMERS; }
    public static SaleService sales() { return SALES; }
    public static SupplierService suppliers() { return SUPPLIERS; }
    public static PurchaseOrderService purchaseOrders() { return PURCHASE_ORDERS; }
    public static ReportService reports() { return REPORTS; }
    public static SearchService search() { return SEARCH; }
}
