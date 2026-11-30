package com.suam.controller;

import com.suam.config.AppConfig;
import com.suam.config.Services;
import com.suam.dto.ListQuery;
import com.suam.dto.PageResult;
import com.suam.dto.AuditEntry;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.ZoneId;
import java.util.Set;

/** Read-only audit log (Admin). Entries can't be edited or deleted — the database forbids it. */
@WebServlet("/audit")
public class AuditServlet extends BaseServlet {

    private static final int PAGE_SIZE = 25;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        requireAdmin(req);
        ListQuery q = ListQuery.of(req.getParameter("q"), null, Set.of(), null, req.getParameter("from"),
                req.getParameter("to"), null, req.getParameter("page"), PAGE_SIZE);
        ZoneId zone = AppConfig.get().zone();
        long total = Services.audit().count(q.getQ(), q.getFrom(), q.getTo(), zone);
        req.setAttribute("query", q);
        req.setAttribute("result", new PageResult<AuditEntry>(
                Services.audit().search(q.getQ(), q.getFrom(), q.getTo(), zone, PAGE_SIZE, q.getOffset()),
                total, q.getPage(), PAGE_SIZE));
        page(req, "audit", "Audit Log", "Who did what, and when");
        render(req, res, "audit/index");
    }
}
