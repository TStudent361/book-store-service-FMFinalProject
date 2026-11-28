package com.epam.rd.autocode.spring.project.repo;

import com.epam.rd.autocode.spring.project.model.Client;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/*
 Репозиторій клієнтів (таблиця CLIENTS).
 Методи генеруються Spring Data за назвою.
 */
@Repository
public interface ClientRepository extends JpaRepository<Client, Long> {

    // Знайти клієнта за email
    Optional<Client> findByEmail(String email);

    // Чи є клієнт з таким email
    boolean existsByEmail(String email);
}
