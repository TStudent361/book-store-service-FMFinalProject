package com.epam.rd.autocode.spring.project.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

import java.io.IOException;

/**
 * Викликається Spring Security після УСПІШНОГО входу через форму /login.
 * Замість створення серверної сесії видає користувачу JWT у cookie
 * і перенаправляє на список книг.
 */
public class JwtLoginSuccessHandler implements AuthenticationSuccessHandler {

    private final JwtService jwtService;

    public JwtLoginSuccessHandler(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        // роль із authority "ROLE_CLIENT" -> "CLIENT"
        String role = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .map(authority -> authority.replace("ROLE_", ""))
                .findFirst()
                .orElse("USER");

        String token = jwtService.generateToken(authentication.getName(), role);
        response.addHeader(HttpHeaders.SET_COOKIE, jwtService.createCookie(token).toString());
        response.sendRedirect(request.getContextPath() + "/books");
    }
}
