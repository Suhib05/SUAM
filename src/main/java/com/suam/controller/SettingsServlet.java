package com.suam.controller;

import com.suam.config.AppConfig;
import com.suam.config.Services;
import com.suam.dto.SessionUser;
import com.suam.exception.NotFoundException;
import com.suam.exception.ValidationException;
import com.suam.service.SettingsService;
import com.suam.util.CsrfTokens;
import com.suam.util.Flash;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * Settings for everyone: own profile and password. Business details are visible to all
 * and editable by Admins (checked again in SettingsService).
 */
@WebServlet(urlPatterns = {"/settings", "/settings/*"})
public class SettingsServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        if (req.getPathInfo() != null && !req.getPathInfo().equals("/")) {
            throw new NotFoundException(req.getPathInfo());
        }
        show(req, res);
    }

    private void show(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        AppConfig cfg = AppConfig.get();
        req.setAttribute("me", Services.accounts().me(currentUser(req)));
        req.setAttribute("business", Services.settings().business());
        req.setAttribute("zone", cfg.zone().getId());
        req.setAttribute("mailMode", cfg.mailConfigured() ? "SMTP (" + cfg.smtpHost() + ")" : "Development (printed to console)");
        req.setAttribute("activeNav", "settings");
        req.setAttribute("pageTitle", "Settings");
        req.setAttribute("pageSubtitle", "Your profile & business details");
        render(req, res, "settings/index");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        String action = req.getPathInfo() == null ? "" : req.getPathInfo();
        SessionUser me = currentUser(req);
        String ip = clientIp(req);
        try {
            switch (action) {
                case "/profile" -> {
                    SessionUser updated = Services.accounts().updateProfile(me, req.getParameter("fullName"),
                            req.getParameter("email"), ip);
                    req.getSession().setAttribute(SessionUser.SESSION_KEY, updated);
                    Flash.set(req, "Profile saved.");
                }
                case "/password" -> {
                    SessionUser updated = Services.accounts().changePassword(me, req.getParameter("currentPassword"),
                            req.getParameter("password"), req.getParameter("confirmPassword"), ip);
                    req.changeSessionId();
                    req.getSession().setAttribute(SessionUser.SESSION_KEY, updated);
                    CsrfTokens.rotate(req.getSession());
                    Flash.set(req, "Password changed. You were signed out on every other device.");
                }
                case "/business" -> {
                    requireAdmin(req);
                    Map<String, String> values = new HashMap<>();
                    for (String key : SettingsService.FIELDS.keySet()) {
                        values.put(key, req.getParameter(key));
                    }
                    Services.settings().saveBusiness(me, values, ip);
                    Flash.set(req, "Business details saved.");
                }
                default -> throw new NotFoundException(action);
            }
            redirect(req, res, "/settings" + ("/business".equals(action) ? "#business" : "/password".equals(action) ? "#security" : ""));
        } catch (ValidationException e) {
            res.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            req.setAttribute("error", e.getMessage());
            req.setAttribute("errorSection", action.substring(1));
            show(req, res);
        }
    }
}
