package com.epam.rd.autocode.spring.project.security;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Фільтр, який виконується на КОЖНОМУ запиті ДО перевірки прав доступу.
 *
 * Що робить:
 *  1. Дістає токен із cookie "JWT".
 *  2. Перевіряє підпис і термін дії (JwtService).
 *  3. Завантажує користувача з бази і, якщо акаунт не заблокований,
 *     "пускає" його: записує в SecurityContext, звідки його бачать контролери й шаблони.
 *
 * Оскільки користувача перевіряємо в базі щоразу, блокування клієнта
 * і видалення акаунта діють НЕГАЙНО, а не лише після наступного входу.
 *
 * Цей клас НЕ є Spring-компонентом (@Component) навмисно: його створює SecurityConfig
 * і вставляє в ланцюжок безпеки. Інакше Spring Boot зареєстрував би його ще й вдруге,
 * поза ланцюжком безпеки.
 */
@Slf4j
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;

    public JwtAuthenticationFilter(JwtService jwtService, UserDetailsService userDetailsService) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
    }

    // Виконувати фільтр і для сторінки помилки (/error), щоб там теж було видно, хто увійшов
    @Override
    protected boolean shouldNotFilterErrorDispatch() {
        return false;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String token = extractToken(request);

        if (token != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            try {
                String username = jwtService.extractUsername(token);
                UserDetails user = userDetailsService.loadUserByUsername(username);

                // заблокований або вимкнений акаунт - не автентифікуємо
                if (user.isAccountNonLocked() && user.isEnabled()) {
                    UsernamePasswordAuthenticationToken authentication =
                            new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities());
                    authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                }
            } catch (JwtException | IllegalArgumentException | UsernameNotFoundException e) {
                // токен підроблений, прострочений, порожній або користувача вже немає:
                // просто не автентифікуємо, далі Spring Security відправить на сторінку входу
                log.debug("JWT rejected: {}", e.getMessage());
            }
        }
        filterChain.doFilter(request, response);
    }

    // Шукаємо cookie з токеном серед усіх cookie запиту
    private String extractToken(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (JwtService.COOKIE_NAME.equals(cookie.getName())) {
                String value = cookie.getValue();
                return (value == null || value.isBlank()) ? null : value;
            }
        }
        return null;
    }
}
