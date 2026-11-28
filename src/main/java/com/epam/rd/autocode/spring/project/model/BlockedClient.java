package com.epam.rd.autocode.spring.project.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Запис про заблокованого клієнта (окрема таблиця BLOCKED_CLIENTS).
 *
 * Чому окрема сутність: тести моделі забороняють додавати нові поля
 * в Client/User (кількість полів перевіряється). Тому "прапорець блокування"
 * зберігаємо окремо: є запис з email - клієнт заблокований.
 */
@Entity
@Table(name = "BLOCKED_CLIENTS")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BlockedClient {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Email заблокованого клієнта (унікальний)
    @Column(unique = true)
    private String email;
}
