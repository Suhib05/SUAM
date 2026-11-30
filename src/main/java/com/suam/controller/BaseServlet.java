package com.suam.controller;

import com.suam.dto.SessionUser;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Small helpers shared by every controller. */
public abstract class BaseServlet extends HttpServlet {

    protected static final String VIEWS = "/WEB-INF/views/";

    protected void render(HttpServletRequest req, HttpServletResponse res, String view)
            throws ServletException, IOException {
        com.suam.util.Flash.expose(req);
        req.getRequestDispatcher(VIEWS + view + ".jsp").forward(req, res);
    }

    /** Server-side role check for a single operation (menus and buttons are never the authorization). */
    protected void requireAdmin(HttpServletRequest req) {
        SessionUser u = currentUser(req);
        if (u == null || !u.isAdmin()) {
            throw new com.suam.exception.ForbiddenException("Administrator role required");
        }
    }

    /**
     * Turns the exceptions every controller may raise into the right HTTP status,
     * always showing the generic error page (never a stack trace).
     */
    @Override
    protected void service(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        try {
            super.service(req, res);
        } catch (com.suam.exception.ForbiddenException e) {
            SessionUser u = currentUser(req);
            com.suam.config.Services.audit().log(u == null ? null : u.getId(), "ACCESS_DENIED", "ROUTE", null,
                    req.getMethod() + " " + req.getRequestURI().substring(req.getContextPath().length()),
                    req.getRemoteAddr());
            res.sendError(HttpServletResponse.SC_FORBIDDEN);
        } catch (com.suam.exception.NotFoundException e) {
            res.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    /** Parses a positive id from a path segment, or throws NotFound (never a 500 for bad input). */
    protected long parseId(String raw) {
        try {
            long id = Long.parseLong(raw);
            if (id <= 0) {
                throw new NumberFormatException();
            }
            return id;
        } catch (NumberFormatException e) {
            throw new com.suam.exception.NotFoundException("Bad id");
        }
    }

    protected void redirect(HttpServletRequest req, HttpServletResponse res, String path) throws IOException {
        res.sendRedirect(req.getContextPath() + path);
    }

    protected SessionUser currentUser(HttpServletRequest req) {
        return (SessionUser) req.getAttribute("currentUser");
    }

    /** Remote address as seen by Tomcat. Configure RemoteIpValve if deployed behind a proxy. */
    protected String clientIp(HttpServletRequest req) {
        return req.getRemoteAddr();
    }

    /** Path segments after the servlet mapping: "/12/edit" → ["12", "edit"]. */
    protected static String[] parts(HttpServletRequest req) {
        return ProductServlet.segments(req);
    }

    /** The first non-blank of several parameter names (friendly names + the pager's generic ones). */
    protected static String first(HttpServletRequest req, String... names) {
        for (String n : names) {
            String v = req.getParameter(n);
            if (v != null && !v.isBlank()) return v;
        }
        return null;
    }

    protected void page(HttpServletRequest req, String nav, String title, String subtitle) {
        req.setAttribute("activeNav", nav);
        req.setAttribute("pageTitle", title);
        req.setAttribute("pageSubtitle", subtitle);
    }

    /** Sends a CSV download (never cached). */
    protected void sendCsv(HttpServletResponse res, String filename, String body) throws IOException {
        res.setContentType("text/csv;charset=UTF-8");
        res.setHeader("Content-Disposition", "attachment; filename=\"" + filename.replaceAll("[^A-Za-z0-9._-]", "_") + "\"");
        res.setHeader("Cache-Control", "no-store");
        res.getWriter().write(body);
    }
}
