package com.suam.controller;

import com.suam.config.Services;
import com.suam.dto.SessionUser;
import com.suam.service.AuthService;
import com.suam.service.AuthService.LoginResult;
import com.suam.util.CsrfTokens;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

@WebServlet("/login")
public class LoginServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        AuthService auth = Services.auth();
        if (auth.isSetupRequired()) {
            redirect(req, res, "/setup");
            return;
        }
        HttpSession session = req.getSession(false);
        if (session != null && session.getAttribute(SessionUser.SESSION_KEY) != null) {
            redirect(req, res, "/dashboard");
            return;
        }
        if (req.getParameter("expired") != null) {
            req.setAttribute("info", "Your session has ended. Please sign in again.");
        } else if (req.getParameter("loggedOut") != null) {
            req.setAttribute("info", "You have been signed out.");
        } else if (req.getParameter("setupDone") != null) {
            req.setAttribute("info", "Administrator account created. Sign in to continue.");
        } else if (req.getParameter("passwordReset") != null) {
            req.setAttribute("info", "Your password was changed. Sign in with your new password.");
        }
        render(req, res, "auth/login");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        String email = req.getParameter("email");
        String password = req.getParameter("password");

        LoginResult result = Services.auth().login(email, password, clientIp(req));

        switch (result.outcome()) {
            case SUCCESS -> {
                HttpSession session = req.getSession(true);
                req.changeSessionId();                 // defeat session fixation
                session.setAttribute(SessionUser.SESSION_KEY, result.user());
                CsrfTokens.rotate(session);
                redirect(req, res, "/dashboard");
            }
            case PENDING -> {
                res.setStatus(HttpServletResponse.SC_FORBIDDEN);
                req.setAttribute("info", AuthService.PENDING_MESSAGE);
                req.setAttribute("email", email);
                render(req, res, "auth/login");
            }
            case LOCKED -> {
                res.setStatus(429);
                req.setAttribute("error", AuthService.LOCKED_MESSAGE);
                req.setAttribute("email", email);
                render(req, res, "auth/login");
            }
            default -> {
                res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                req.setAttribute("error", AuthService.GENERIC_FAILURE);
                req.setAttribute("email", email);
                render(req, res, "auth/login");
            }
        }
    }
}
