package com.epam.rd.autocode.spring.project.cart;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Кошик покупця, який зберігається в COOKIE браузера, а не на сервері.
 *
 * Чому cookie, а не сесія: автентифікація в нас stateless (JWT), тож і кошик
 * не повинен залежати від серверної сесії.
 *
 * Що зберігається: пари "назва книги -> кількість" та email власника кошика
 * (щоб інший користувач у тому самому браузері не бачив чужий кошик).
 * Усе кодується в Base64, щоб у cookie потрапляли лише безпечні символи.
 *
 * Сам клас без стану (singleton): кошик читається із запиту і записується у відповідь.
 */
@Component
public class Cart {

    private static final String COOKIE_NAME = "CART";

    // Обмеження, щоб cookie не перевищила ліміт браузера (~4 КБ)
    public static final int MAX_DISTINCT_ITEMS = 25;
    public static final int MAX_QUANTITY = 1000;

    /**
     * Читає кошик поточного користувача із cookie запиту.
     * Якщо cookie немає, пошкоджена або належить іншому користувачеві - повертає порожній кошик.
     */
    public Map<String, Integer> load(HttpServletRequest request, String owner) {
        Map<String, Integer> items = new LinkedHashMap<>();
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return items;
        }
        for (Cookie cookie : cookies) {
            if (COOKIE_NAME.equals(cookie.getName())) {
                decode(cookie.getValue(), owner, items);
                break;
            }
        }
        return items;
    }

    /**
     * Записує кошик у cookie відповіді. Порожній кошик - просто видаляє cookie.
     */
    public void save(HttpServletResponse response, String owner, Map<String, Integer> items) {
        if (items.isEmpty()) {
            clear(response);
            return;
        }
        // Формат до кодування: перший рядок - email власника, далі "назва <TAB> кількість"
        StringBuilder raw = new StringBuilder(owner);
        items.forEach((name, quantity) -> raw.append('\n').append(name).append('\t').append(quantity));
        String value = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(raw.toString().getBytes(StandardCharsets.UTF_8));

        ResponseCookie cookie = ResponseCookie.from(COOKIE_NAME, value)
                .httpOnly(true)
                .path("/")
                .maxAge(Duration.ofDays(7))
                .sameSite("Lax")
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    // Видаляє cookie кошика (після оформлення замовлення)
    public void clear(HttpServletResponse response) {
        // Max-Age=0 наказує браузеру видалити cookie; значення "deleted" - просто заглушка
        ResponseCookie cookie = ResponseCookie.from(COOKIE_NAME, "deleted")
                .httpOnly(true)
                .path("/")
                .maxAge(0)
                .sameSite("Lax")
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    // Розбирає значення cookie. Будь-які помилки формату мовчки ігноруються (кошик буде порожнім).
    private void decode(String value, String owner, Map<String, Integer> items) {
        try {
            String raw = new String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8);
            String[] lines = raw.split("\n");
            if (lines.length == 0 || !lines[0].equals(owner)) {
                return; // кошик іншого користувача
            }
            for (int i = 1; i < lines.length; i++) {
                int tab = lines[i].lastIndexOf('\t');
                if (tab <= 0) {
                    continue; // пошкоджений рядок
                }
                String name = lines[i].substring(0, tab);
                int quantity = Integer.parseInt(lines[i].substring(tab + 1));
                if (quantity >= 1 && quantity <= MAX_QUANTITY) {
                    items.put(name, quantity);
                }
            }
        } catch (IllegalArgumentException e) {
            items.clear(); // не Base64 або не число - вважаємо кошик порожнім
        }
    }
}
