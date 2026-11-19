package com.suam.controller;

import com.suam.config.Services;
import com.suam.exception.ValidationException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

/** Public page reached from the emailed link: /reset-password?token=… */
@WebServlet("/reset-password")
public class ResetPasswordServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        String token = req.getParameter("token");
        req.setAttribute("token", token);
        req.setAttribute("valid", Services.accounts().isResetTokenValid(token));
        render(req, res, "auth/reset");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        String token = req.getParameter("token");
        try {
            Services.accounts().resetPassword(token, req.getParameter("password"),
                    req.getParameter("confirmPassword"), clientIp(req));
            HttpSession s = req.getSession(false);
            if (s != null) {
                s.invalidate();        // whoever was signed in here must sign in again
            }
            redirect(req, res, "/login?passwordReset");
        } catch (ValidationException e) {
            res.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            req.setAttribute("token", token);
            req.setAttribute("valid", Services.accounts().isResetTokenValid(token));
            req.setAttribute("error", e.getMessage());
            render(req, res, "auth/reset");
        }
    }
}
