package com.epam.rd.autocode.spring.project.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Date;

/**
 * Робота з JWT (JSON Web Token) - токеном, який підтверджує, хто користувач.
 *
 * Як це працює:
 *  1. Після успішного входу сервер створює токен: у ньому email користувача та роль,
 *     і підписує його секретним ключем.
 *  2. Токен лежить у HttpOnly-cookie "JWT" і браузер надсилає його з кожним запитом.
 *  3. Сервер перевіряє підпис і термін дії. Жодних серверних сесій не потрібно -
 *     це і є "stateless" (без збереження стану на сервері) автентифікація.
 *
 * Секрет і термін дії беруться з application.properties (app.jwt.*).
 */
@Service
public class JwtService {

    // Назва cookie, у якій зберігається токен
    public static final String COOKIE_NAME = "JWT";

    private final SecretKey key;
    private final long expirationMinutes;

    public JwtService(
            // Секрет для підпису. Для алгоритму HS256 потрібно щонайменше 32 символи (256 біт).
            // Значення за замовчуванням тут лише на випадок, якщо властивість не задано.
            @Value("${app.jwt.secret:change-this-secret-key-before-production-0123456789abcdef}") String secret,
            // Скільки хвилин токен дійсний
            @Value("${app.jwt.expiration-minutes:60}") long expirationMinutes) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMinutes = expirationMinutes;
    }

    /**
     * Створює підписаний токен для користувача.
     *
     * @param username email користувача (потрапляє в поле subject)
     * @param role     роль (EMPLOYEE або CLIENT), зберігається як додаткове поле
     */
    public String generateToken(String username, String role) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + Duration.ofMinutes(expirationMinutes).toMillis());
        return Jwts.builder()
                .subject(username)
                .claim("role", role)
                .issuedAt(now)
                .expiration(expiry)
                .signWith(key)
                .compact();
    }

    /**
     * Перевіряє підпис і термін дії токена та повертає email користувача.
     * Якщо токен підроблений чи прострочений - кидає JwtException.
     */
    public String extractUsername(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
        return claims.getSubject();
    }

    // Cookie з токеном: HttpOnly (JavaScript не бачить), SameSite=Lax (захист від CSRF)
    public ResponseCookie createCookie(String token) {
        return ResponseCookie.from(COOKIE_NAME, token)
                .httpOnly(true)
                .path("/")
                .maxAge(Duration.ofMinutes(expirationMinutes))
                .sameSite("Lax")
                .build();
    }

    // "Порожня" cookie з нульовим терміном - так браузеру кажуть видалити cookie (вихід)
    public ResponseCookie clearCookie() {
        // Значення "deleted" (а не порожнє): для браузера важливий лише Max-Age=0,
        // а непорожнє значення коректно розбирають усі клієнти й тестові інструменти.
        return ResponseCookie.from(COOKIE_NAME, "deleted")
                .httpOnly(true)
                .path("/")
                .maxAge(0)
                .sameSite("Lax")
                .build();
    }
}
