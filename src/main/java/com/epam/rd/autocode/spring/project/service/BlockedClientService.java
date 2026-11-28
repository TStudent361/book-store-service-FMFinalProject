package com.epam.rd.autocode.spring.project.service;

import java.util.Set;

/**
 * Блокування і розблокування клієнтів (доступно працівникам).
 * Заблокований клієнт не може увійти в систему.
 */
public interface BlockedClientService {

    void block(String email);

    void unblock(String email);

    boolean isBlocked(String email);

    // Email-и всіх заблокованих клієнтів
    Set<String> getBlockedEmails();
}
