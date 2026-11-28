package com.epam.rd.autocode.spring.project.repo;

import com.epam.rd.autocode.spring.project.model.BlockedClient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Репозиторій заблокованих клієнтів (таблиця BLOCKED_CLIENTS).
 */
@Repository
public interface BlockedClientRepository extends JpaRepository<BlockedClient, Long> {

    // Чи заблокований клієнт з цим email
    boolean existsByEmail(String email);

    // Розблокувати: видалити запис (викликати всередині транзакції)
    void deleteByEmail(String email);
}
