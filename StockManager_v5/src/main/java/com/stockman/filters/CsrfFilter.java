package com.stockman.filters;

import com.stockman.util.CSRFUtil;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * Rejects any POST that does not carry the session's CSRF token.
 * Every form includes it with:  <%= CSRFUtil.getHiddenField(request) %>
 */
public class CsrfFilter implements Filter {

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;

        if ("POST".equalsIgnoreCase(request.getMethod()) && !CSRFUtil.isValid(request)) {
            String path = request.getRequestURI().substring(request.getContextPath().length());
            if (path.startsWith("/login") || path.startsWith("/register")) {
                // Usually an expired login page: just show it again with a fresh token.
                request.setAttribute("errorMessage", "Your session expired. Please try again.");
                request.getRequestDispatcher("/index.jsp").forward(request, response);
                return;
            }
            response.sendError(HttpServletResponse.SC_FORBIDDEN,
                    "Security token missing or expired. Go back, refresh the page and try again.");
            return;
        }
        chain.doFilter(req, res);
    }
}
