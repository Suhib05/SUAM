package com.suam.controller;

import com.suam.config.Services;
import com.suam.dto.SessionUser;
import com.suam.exception.NotFoundException;
import com.suam.exception.ValidationException;
import com.suam.model.User;
import com.suam.service.UserAdminService;
import com.suam.util.Flash;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * User Management (Admin only — enforced by the route filter AND by UserAdminService).
 *
 * <pre>
 *   GET  /users?status=pending|active|inactive&q=     list with tabs
 *   GET  /users/new            POST                    invite a user (gets a set-password email)
 *   GET  /users/{id}           POST /users/{id}        view / edit
 *   POST /users/{id}/approve|reject|activate|deactivate|reset
 * </pre>
 */
@WebServlet(urlPatterns = {"/users", "/users/*"})
public class UserServlet extends BaseServlet {

    private UserAdminService service() {
        return Services.userAdmin();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        requireAdmin(req);
        String[] parts = ProductServlet.segments(req);
        req.setAttribute("activeNav", "users");
        SessionUser me = currentUser(req);
        if (parts.length == 0) {
            String status = req.getParameter("status");
            req.setAttribute("status", status == null ? "active" : status);
            req.setAttribute("q", req.getParameter("q"));
            req.setAttribute("users", service().list(me, status, req.getParameter("q")));
            req.setAttribute("counts", service().counts(me));
            req.setAttribute("pageTitle", "User Management");
            req.setAttribute("pageSubtitle", "Accounts, roles & access requests");
            render(req, res, "users/list");
        } else if (parts.length == 1 && parts[0].equals("new")) {
            req.setAttribute("pageTitle", "Invite User");
            req.setAttribute("pageSubtitle", "They’ll get an email to set their password");
            render(req, res, "users/new");
        } else if (parts.length == 1) {
            showUser(req, res, service().get(me, parseId(parts[0])));
        } else {
            throw new NotFoundException(req.getPathInfo());
        }
    }

    private void showUser(HttpServletRequest req, HttpServletResponse res, User u) throws ServletException, IOException {
        req.setAttribute("user", u);
        req.setAttribute("activity", service().activity(currentUser(req), u.getId()));
        req.setAttribute("isSelf", u.getId() == currentUser(req).getId());
        req.setAttribute("pageTitle", u.getFullName());
        req.setAttribute("pageSubtitle", "User details");
        render(req, res, "users/detail");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        requireAdmin(req);
        String[] parts = ProductServlet.segments(req);
        req.setAttribute("activeNav", "users");
        SessionUser me = currentUser(req);
        String ip = clientIp(req);

        if (parts.length == 1 && parts[0].equals("new")) {
            try {
                long id = service().create(me, req.getParameter("fullName"), req.getParameter("email"),
                        req.getParameter("role"), ip);
                Flash.set(req, "Invitation sent. They’ll set their own password from the email.");
                redirect(req, res, "/users/" + id);
            } catch (ValidationException e) {
                res.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                req.setAttribute("error", e.getMessage());
                req.setAttribute("fullName", req.getParameter("fullName"));
                req.setAttribute("email", req.getParameter("email"));
                req.setAttribute("role", req.getParameter("role"));
                req.setAttribute("pageTitle", "Invite User");
                req.setAttribute("pageSubtitle", "They’ll get an email to set their password");
                render(req, res, "users/new");
            }
            return;
        }
        if (parts.length < 1 || parts.length > 2) {
            throw new NotFoundException(req.getPathInfo());
        }
        long id = parseId(parts[0]);
        String action = parts.length == 2 ? parts[1] : "edit";
        String back = "/users/" + id;
        try {
            switch (action) {
                case "edit" -> {
                    service().update(me, id, req.getParameter("fullName"), req.getParameter("email"),
                            req.getParameter("role"), ip);
                    Flash.set(req, "User saved.");
                }
                case "approve" -> {
                    service().approve(me, id, req.getParameter("role"), ip);
                    Flash.set(req, "Request approved. They’ve been emailed.");
                    back = "/users?status=pending";
                }
                case "reject" -> {
                    service().reject(me, id, ip);
                    Flash.set(req, "Request rejected.");
                    back = "/users?status=pending";
                }
                case "activate" -> {
                    service().setActive(me, id, true, ip);
                    Flash.set(req, "User reactivated.");
                }
                case "deactivate" -> {
                    service().setActive(me, id, false, ip);
                    Flash.set(req, "User deactivated and signed out everywhere.");
                }
                case "reset" -> {
                    service().sendReset(me, id, ip);
                    Flash.set(req, "Password reset link sent.");
                }
                default -> throw new NotFoundException(action);
            }
        } catch (ValidationException e) {
            Flash.error(req, e.getMessage());
        }
        redirect(req, res, back);
    }
}
