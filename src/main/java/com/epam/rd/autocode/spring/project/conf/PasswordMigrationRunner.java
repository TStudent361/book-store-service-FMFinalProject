package com.epam.rd.autocode.spring.project.conf;

import com.epam.rd.autocode.spring.project.repo.ClientRepository;
import com.epam.rd.autocode.spring.project.repo.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Запускається один раз при старті застосунку, ПІСЛЯ завантаження sql.sql.
 *
 * Навіщо: тестові дані з sql.sql містять паролі відкритим текстом (pass123 тощо).
 * Тут ми хешуємо їх BCrypt, щоб у базі не лишилось відкритих паролів.
 * Входити можна з тими самими паролями, що в sql.sql: хеш перевіряється при вході.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PasswordMigrationRunner implements ApplicationRunner {

    private final ClientRepository clientRepository;
    private final EmployeeRepository employeeRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        clientRepository.findAll().stream()
                .filter(c -> needsHashing(c.getPassword()))
                .forEach(c -> {
                    c.setPassword(passwordEncoder.encode(c.getPassword()));
                    clientRepository.save(c);
                });
        employeeRepository.findAll().stream()
                .filter(e -> needsHashing(e.getPassword()))
                .forEach(e -> {
                    e.setPassword(passwordEncoder.encode(e.getPassword()));
                    employeeRepository.save(e);
                });
        log.info("Seed passwords have been hashed with BCrypt");
    }

    // BCrypt-хеші завжди починаються з "$2" - такі пароли вже захешовані
    private boolean needsHashing(String password) {
        return password != null && !password.startsWith("$2");
    }
}
