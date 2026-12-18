package org.cheeseboard.account;

import java.io.IOException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.web.filter.OncePerRequestFilter;

/** Runs before every request. A login attempt from a blocked IP gets "429 Too Many Requests". */
public class LoginRateLimitFilter extends OncePerRequestFilter {

    private final LoginAttempts attempts;

    public LoginRateLimitFilter(LoginAttempts attempts) {
        this.attempts = attempts;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        boolean isLogin = request.getMethod().equals("POST") && request.getRequestURI().equals("/api/auth/login");
        if (isLogin && attempts.blocked(request.getRemoteAddr())) {
            response.sendError(429, "Too many failed logins, try again later");
            return;
        }
        chain.doFilter(request, response);
    }
}
