package com.suam.support;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

/**
 * Minimal hand-written fakes for the Servlet API (no mocking library needed).
 * Only the calls SUAM's filters make are implemented; anything else returns a neutral default.
 */
public final class FakeHttp {

    private FakeHttp() {
    }

    public static final class Session {
        public final Map<String, Object> attributes = new HashMap<>();
        public boolean invalidated;
        public final HttpSession proxy = (HttpSession) Proxy.newProxyInstance(
                HttpSession.class.getClassLoader(), new Class<?>[]{HttpSession.class}, (p, m, a) -> switch (m.getName()) {
                    case "getAttribute" -> attributes.get((String) a[0]);
                    case "setAttribute" -> attributes.put((String) a[0], a[1]);
                    case "removeAttribute" -> attributes.remove((String) a[0]);
                    case "invalidate" -> {
                        invalidated = true;
                        attributes.clear();
                        yield null;
                    }
                    case "getId" -> "fake-session";
                    default -> defaultValue(m.getReturnType());
                });
    }

    public static final class Request {
        public final Map<String, Object> attributes = new HashMap<>();
        public final Map<String, String> params = new HashMap<>();
        public String method = "GET";
        public String path = "/";
        public Session session;
        public final HttpServletRequest proxy = (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(), new Class<?>[]{HttpServletRequest.class}, (p, m, a) -> switch (m.getName()) {
                    case "getRequestURI" -> "/suam" + path;
                    case "getContextPath" -> "/suam";
                    case "getMethod" -> method;
                    case "getParameter" -> params.get((String) a[0]);
                    case "getHeader" -> null;
                    case "getRemoteAddr" -> "203.0.113.7";
                    case "getAttribute" -> attributes.get((String) a[0]);
                    case "setAttribute" -> attributes.put((String) a[0], a[1]);
                    case "getSession" -> {
                        boolean create = a == null || a.length == 0 || (Boolean) a[0];
                        if (session == null && create) session = new Session();
                        yield session == null ? null : session.proxy;
                    }
                    default -> defaultValue(m.getReturnType());
                });

        public Request(String method, String path, Session session) {
            this.method = method;
            this.path = path;
            this.session = session;
        }
    }

    public static final class Response {
        public int status = 200;
        public String redirect;
        public final Map<String, String> headers = new HashMap<>();
        public final HttpServletResponse proxy = (HttpServletResponse) Proxy.newProxyInstance(
                HttpServletResponse.class.getClassLoader(), new Class<?>[]{HttpServletResponse.class}, (p, m, a) -> switch (m.getName()) {
                    case "sendRedirect" -> {
                        status = 302;
                        redirect = (String) a[0];
                        yield null;
                    }
                    case "sendError", "setStatus" -> {
                        status = (Integer) a[0];
                        yield null;
                    }
                    case "setHeader", "addHeader" -> headers.put((String) a[0], (String) a[1]);
                    default -> defaultValue(m.getReturnType());
                });
    }

    /** A chain that records whether the request was allowed through. */
    public static final class Chain implements FilterChain {
        public boolean called;

        @Override
        public void doFilter(jakarta.servlet.ServletRequest req, jakarta.servlet.ServletResponse res) {
            called = true;
        }
    }

    static Object defaultValue(Class<?> type) {
        if (type == boolean.class) return false;
        if (type == int.class) return 0;
        if (type == long.class) return 0L;
        if (type == short.class) return (short) 0;
        if (type == byte.class) return (byte) 0;
        return null;
    }
}
