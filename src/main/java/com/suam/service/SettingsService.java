package com.suam.service;

import com.suam.dao.AuditLogDao;
import com.suam.dao.SettingsDao;
import com.suam.dto.SessionUser;
import com.suam.exception.ForbiddenException;
import com.suam.exception.ValidationException;

import java.util.LinkedHashMap;
import java.util.Map;

/** Business details (shown on receipts). Everyone can read them; only Admins can change them. */
public class SettingsService {

    /** Editable keys → (label, max length). */
    public static final Map<String, Integer> FIELDS = new LinkedHashMap<>();
    static {
        FIELDS.put("business_name", 120);
        FIELDS.put("business_address", 255);
        FIELDS.put("business_phone", 30);
        FIELDS.put("business_email", 254);
        FIELDS.put("receipt_footer", 500);
    }

    private final SettingsDao dao;
    private final AuditLogDao audit;

    public SettingsService(SettingsDao dao, AuditLogDao audit) {
        this.dao = dao;
        this.audit = audit;
    }

    public Map<String, String> business() {
        Map<String, String> all = dao.all();
        Map<String, String> out = new LinkedHashMap<>();
        for (String k : FIELDS.keySet()) {
            out.put(k, all.getOrDefault(k, ""));
        }
        return out;
    }

    public void saveBusiness(SessionUser user, Map<String, String> submitted, String ip) {
        if (user == null || !user.isAdmin()) {
            throw new ForbiddenException("Administrator role required");
        }
        Map<String, String> clean = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> f : FIELDS.entrySet()) {
            String v = submitted.getOrDefault(f.getKey(), "");
            v = v == null ? "" : v.strip();
            if (v.length() > f.getValue()) {
                throw new ValidationException("A field is longer than " + f.getValue() + " characters.");
            }
            clean.put(f.getKey(), v);
        }
        if (clean.get("business_name").isEmpty()) {
            throw new ValidationException("Business name is required.");
        }
        dao.saveAll(clean, user.getId());
        audit.log(user.getId(), "SETTINGS_UPDATED", "SETTINGS", null, "Business details", ip);
    }
}
