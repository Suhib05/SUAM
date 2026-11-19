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
}
