package com.suam.controller;

import com.suam.config.Services;
import com.suam.exception.ValidationException;
import com.suam.service.AuthService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * First-run setup: creates the first administrator. Reachable only while no active
 * admin exists; afterwards every request is redirected to /login.
 * No default password is ever shipped with SUAM.
 */
@WebServlet("/setup")
public class SetupServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        if (!Services.auth().isSetupRequired()) {
            redirect(req, res, "/login");
            return;
        }
        render(req, res, "auth/setup");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        AuthService auth = Services.auth();
        if (!auth.isSetupRequired()) {
            redirect(req, res, "/login");
            return;
        }
        try {
            auth.createInitialAdmin(
                    req.getParameter("fullName"),
                    req.getParameter("email"),
                    req.getParameter("password"),
                    req.getParameter("confirmPassword"),
                    clientIp(req));
            redirect(req, res, "/login?setupDone");
        } catch (ValidationException e) {
            res.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            req.setAttribute("error", e.getMessage());
            req.setAttribute("fullName", req.getParameter("fullName"));
            req.setAttribute("email", req.getParameter("email"));
            render(req, res, "auth/setup");
        }
    }
}
