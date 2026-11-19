package com.suam.controller;

import com.suam.config.Services;
import com.suam.exception.ValidationException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Public "Request access" page. Creates a pending account an Admin must approve. */
@WebServlet("/register")
public class RegisterServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        if (Services.auth().isSetupRequired()) {
            redirect(req, res, "/setup");
            return;
        }
        render(req, res, "auth/register");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        try {
            Services.accounts().requestAccess(req.getParameter("fullName"), req.getParameter("email"),
                    req.getParameter("password"), req.getParameter("confirmPassword"), clientIp(req));
            req.setAttribute("submitted", true);
            render(req, res, "auth/register");
        } catch (ValidationException e) {
            res.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            req.setAttribute("error", e.getMessage());
            req.setAttribute("fullName", req.getParameter("fullName"));
            req.setAttribute("email", req.getParameter("email"));
            render(req, res, "auth/register");
        }
    }
}
