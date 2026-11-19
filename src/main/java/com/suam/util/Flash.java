package com.suam.util;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/** One-time success message carried across a POST → redirect → GET. */
public final class Flash {

    private static final String KEY = "suam.flash";
    private static final String KIND = "suam.flashKind";

    private Flash() {
    }

    public static void set(HttpServletRequest req, String message) {
        req.getSession().setAttribute(KEY, message);
        req.getSession().setAttribute(KIND, "success");
    }

    /** A problem the user can fix, shown in red after the redirect. */
    public static void error(HttpServletRequest req, String message) {
        req.getSession().setAttribute(KEY, message);
        req.getSession().setAttribute(KIND, "error");
    }

    /** Moves a pending message (if any) into the request as ${flash}. */
    public static void expose(HttpServletRequest req) {
        HttpSession s = req.getSession(false);
        if (s != null) {
            Object msg = s.getAttribute(KEY);
            if (msg != null) {
                s.removeAttribute(KEY);
                req.setAttribute("flash", msg);
                req.setAttribute("flashKind", s.getAttribute(KIND) == null ? "success" : s.getAttribute(KIND));
                s.removeAttribute(KIND);
            }
        }
    }
}
