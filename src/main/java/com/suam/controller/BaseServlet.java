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
        req.getRequestDispatcher(VIEWS + view + ".jsp").forward(req, res);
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
