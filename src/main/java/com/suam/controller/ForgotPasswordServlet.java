package com.suam.controller;

import com.suam.config.Services;
import com.suam.exception.ValidationException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Public "Forgot password" page. Always shows the same confirmation. */
@WebServlet("/forgot-password")
public class ForgotPasswordServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        render(req, res, "auth/forgot");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        try {
            Services.accounts().forgotPassword(req.getParameter("email"), clientIp(req));
            req.setAttribute("submitted", true);
        } catch (ValidationException e) {
            res.setStatus(429);
            req.setAttribute("error", e.getMessage());
        }
        req.setAttribute("email", req.getParameter("email"));
        render(req, res, "auth/forgot");
    }
}
