package com.suam.service;

import com.suam.dao.AuditLogDao;
import com.suam.dao.CategoryDao;
import com.suam.dao.InventoryDao;
import com.suam.dao.ProductDao;
import com.suam.dto.ProductForm;
import com.suam.dto.SessionUser;
import com.suam.exception.ForbiddenException;
import com.suam.exception.ValidationException;
import com.suam.model.Category;
import com.suam.model.Product;
import com.suam.model.Role;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.ZoneId;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/** Validation and authorization rules, with the database replaced by small stubs. */
class ProductServiceTest {

    private static final class StubCategories extends CategoryDao {
        @Override public Optional<Category> findById(long id) {
            if (id != 1 && id != 2) return Optional.empty();
            Category c = new Category();
            c.setId(id);
            c.setName(id == 1 ? "Hoodies" : "Old");
            c.setActive(id == 1);
            return Optional.of(c);
        }
    }

    private static final class StubProducts extends ProductDao {
        @Override public boolean skuExists(String sku, Long excludeId) {
            return sku.equalsIgnoreCase("HOD-006") && (excludeId == null || excludeId != 7);
        }
    }

    private final ProductService service = new ProductService(
            new StubProducts(), new StubCategories(), new InventoryDao(), new AuditLogDao(), ZoneId.of("America/Toronto"));

    private static ProductForm form(String sku, String name, String cat, String price, String stock, String reorder) {
        return ProductForm.of(sku, name, "", cat, price, stock, reorder);
    }

    @Test
    void validProductIsNormalised() {
        Product p = service.validate(form(" hod-010 ", " Hoodie (Sand) ", "1", "$1,065.5", "12", "4"), true, null);
        assertEquals("HOD-010", p.getSku());
        assertEquals("Hoodie (Sand)", p.getName());
        assertEquals(new BigDecimal("1065.50"), p.getPrice());
        assertEquals(12, p.getStockQuantity());
        assertEquals(4, p.getReorderLevel());
        assertNull(p.getDescription());
    }

    @Test
    void collectsEveryFieldError() {
        ValidationException e = assertThrows(ValidationException.class,
                () -> service.validate(form("", "", "", "abc", "-1", "x"), true, null));
        assertEquals(java.util.Set.of("sku", "name", "categoryId", "price", "initialStock", "reorderLevel"),
                e.getFieldErrors().keySet());
    }

    @Test
    void rejectsDuplicateSkuButAllowsKeepingOwnSku() {
        ValidationException e = assertThrows(ValidationException.class,
                () -> service.validate(form("hod-006", "X", "1", "10", "0", "1"), true, null));
        assertTrue(e.getFieldErrors().containsKey("sku"));
        assertDoesNotThrow(() -> service.validate(form("HOD-006", "X", "1", "10", "0", "1"), false, 7L));
    }

    @Test
    void rejectsInactiveOrUnknownCategory() {
        assertTrue(assertThrows(ValidationException.class,
                () -> service.validate(form("A-1", "X", "2", "1", "0", "0"), true, null)).getFieldErrors().containsKey("categoryId"));
        assertTrue(assertThrows(ValidationException.class,
                () -> service.validate(form("A-1", "X", "99", "1", "0", "0"), true, null)).getFieldErrors().containsKey("categoryId"));
    }

    @Test
    void rejectsBadSkuShapesAndPrices() {
        for (String bad : new String[]{"A", "HOD 006", "HOD_006", "-HOD", "<script>"}) {
            assertTrue(assertThrows(ValidationException.class,
                    () -> service.validate(form(bad, "X", "1", "1", "0", "0"), true, null)).getFieldErrors().containsKey("sku"), bad);
        }
        assertNull(ProductService.parseMoney("1.999"));
        assertNull(ProductService.parseMoney("1e5"));
        assertEquals(new BigDecimal("-3.00"), ProductService.parseMoney("-3"));
        assertNull(ProductService.parseInt("1.5"));
        assertNull(ProductService.parseLong("0"));
    }

    @Test
    void staffCannotWrite() {
        SessionUser staff = new SessionUser(5, "Sam Staff", "s@x.com", Role.STAFF, 0);
        assertThrows(ForbiddenException.class,
                () -> service.create(staff, form("A-1", "X", "1", "1", "0", "0"), "127.0.0.1"));
        assertThrows(ForbiddenException.class, () -> service.setActive(staff, 1, false, "127.0.0.1"));
        assertThrows(ForbiddenException.class, () -> service.createCategory(staff, "New", null, "127.0.0.1"));
        assertThrows(ForbiddenException.class, () -> service.setCategoryActive(staff, 1, false, "127.0.0.1"));
    }
}
