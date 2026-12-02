package com.stockman.util;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * CSRF token generation and validation utility.
 * Generates a per-session token and validates it on form submissions.
 */
public class CSRFUtil {

    private static final String TOKEN_ATTR = "_csrf_token";
    private static final SecureRandom RANDOM = new SecureRandom();

    private CSRFUtil() {}

    /** Returns the current CSRF token for the session, creating one if needed. */
    public static String getToken(HttpServletRequest request) {
        HttpSession session = request.getSession(true);
        String token = (String) session.getAttribute(TOKEN_ATTR);
        if (token == null) {
            token = generateToken();
            session.setAttribute(TOKEN_ATTR, token);
        }
        return token;
    }

    /** Validates the submitted CSRF token against the session token. */
    public static boolean isValid(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) return false;
        String sessionToken = (String) session.getAttribute(TOKEN_ATTR);
        String submittedToken = request.getParameter("_csrf");
        if (submittedToken == null) {
            submittedToken = request.getHeader("X-CSRF-Token");
        }
        return sessionToken != null && sessionToken.equals(submittedToken);
    }

    /** Generates a new random token. */
    private static String generateToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /** Returns an HTML hidden input field containing the CSRF token. */
    public static String getHiddenField(HttpServletRequest request) {
        return "<input type=\"hidden\" name=\"_csrf\" value=\"" + getToken(request) + "\">";
    }
}
