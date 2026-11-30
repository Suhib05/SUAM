package com.suam.controller;

import com.suam.config.Services;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Top-bar search across products, customers, sales and suppliers. */
@WebServlet("/search")
public class SearchServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        req.setAttribute("results", Services.search().search(currentUser(req), req.getParameter("q")));
        page(req, "", "Search", "Products, customers, sales" + (currentUser(req).isAdmin() ? " & suppliers" : ""));
        render(req, res, "search/index");
    }
}
