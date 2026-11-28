package com.epam.rd.autocode.spring.project.conf;

import com.epam.rd.autocode.spring.project.security.JwtAuthenticationFilter;
import com.epam.rd.autocode.spring.project.security.JwtLoginSuccessHandler;
import com.epam.rd.autocode.spring.project.security.JwtService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;

import java.util.Arrays;

/**
 * Налаштування Spring Security: хто і куди має доступ.
 * (SecurityConfigTest перевіряє наявність @Configuration.)
 *
 * Автентифікація STATELESS на основі JWT:
 *  - сервер не створює і не зберігає сесій;
 *  - після входу користувач отримує токен (cookie "JWT"), який перевіряє JwtAuthenticationFilter;
 *  - CSRF-токен теж зберігається в cookie, а не в сесії.
 *
 * Ролі:
 *  - EMPLOYEE (працівник): керує книгами, підтверджує замовлення, блокує клієнтів
 *  - CLIENT   (клієнт):    кошик, замовлення, видалення свого акаунта
 * Будь-який автентифікований користувач бачить книги і свій профіль.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    /**
     * Хешування паролів алгоритмом BCrypt. У базі пароль зберігається
     * лише у вигляді хешу, відновити з нього початковий пароль неможливо.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   JwtService jwtService,
                                                   UserDetailsService userDetailsService) throws Exception {
        // Фільтр, що читає JWT із cookie (див. JwtAuthenticationFilter)
        JwtAuthenticationFilter jwtFilter = new JwtAuthenticationFilter(jwtService, userDetailsService);

        http
            // STATELESS: Spring Security не створює HTTP-сесій
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

            // CSRF-захист лишаємо, але токен зберігаємо в cookie (а не в сесії).
            // Thymeleaf сам додає його в усі форми з th:action.
            .csrf(csrf -> csrf.csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse()))

            .authorizeHttpRequests(auth -> auth
                // 1. Відкриті для всіх: головна, вхід, реєстрація, сторінка помилки
                .requestMatchers(ant("/", "/login", "/register", "/error")).permitAll()
                // 2. Тільки працівники
                .requestMatchers(ant("/books/new", "/books/*/edit", "/books/*/delete",
                        "/clients", "/clients/**", "/orders/manage", "/orders/*/confirm",
                        "/employee/**")).hasRole("EMPLOYEE")
                // 3. Тільки клієнти
                .requestMatchers(ant("/cart", "/cart/**", "/client/**", "/orders/*/cancel")).hasRole("CLIENT")
                // 4. Решта (список книг, деталі, замовлення) - для будь-якого користувача, що увійшов
                .anyRequest().authenticated()
            )

            // Наш фільтр має спрацювати раніше за стандартну перевірку логіна й пароля
            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)

            // Вхід через HTML-форму (/login). Замість сесії - видаємо JWT (JwtLoginSuccessHandler).
            .formLogin(form -> form
                .loginPage("/login")
                .successHandler(new JwtLoginSuccessHandler(jwtService))
                .failureHandler(loginFailureHandler())
                .permitAll()
            )

            // Вихід: POST /logout видаляє cookie з токеном
            .logout(logout -> logout
                .logoutSuccessUrl("/?logout")
                .deleteCookies(JwtService.COOKIE_NAME)
                .permitAll()
            );
        return http.build();
    }

    /**
     * Невдалий вхід (неправильний пароль, заблокований акаунт): просто повертаємо на /login?error.
     * Власний обробник потрібен, щоб Spring не створював сесію для збереження тексту помилки.
     */
    private AuthenticationFailureHandler loginFailureHandler() {
        return (request, response, exception) ->
                response.sendRedirect(request.getContextPath() + "/login?error");
    }

    /**
     * Допоміжний метод: створює Ant-матчери явно.
     * Це потрібно, бо при увімкненій H2-консолі (другий сервлет) Spring Security 6
     * не може сам визначити тип шаблону і кидає виняток під час старту.
     */
    private static RequestMatcher[] ant(String... patterns) {
        return Arrays.stream(patterns)
                .map(AntPathRequestMatcher::new)
                .toArray(RequestMatcher[]::new);
    }
}
