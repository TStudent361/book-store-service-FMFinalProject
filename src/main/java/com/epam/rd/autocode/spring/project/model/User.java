package com.epam.rd.autocode.spring.project.model;

import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/*
 Базовий клас для Client та Employee (спільні поля: id, email, password, name).
 @MappedSuperclass означає: це НЕ окрема таблиця. Поля цього класу
 просто додаються як колонки в таблиці кожного нащадка (CLIENTS і EMPLOYEES).
 Так зроблено тому, що в sql.sql немає таблиці USERS - email, name і password
 лежать окремо в обох таблицях.
 Lombok:
  @Data               - генерує getters, setters, equals, hashCode, toString
  @NoArgsConstructor  - порожній конструктор (потрібен JPA)
  @AllArgsConstructor - конструктор з усіма 4 полями (id, email, password, name)
 */
@MappedSuperclass
@Data
@NoArgsConstructor
@AllArgsConstructor
public class User {

    // Первинний ключ. IDENTITY - id генерує сама база (auto-increment).
    // Це обов'язково, бо в sql.sql рядки вставляються БЕЗ id.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Email - логін користувача
    private String email;

    // Пароль
    private String password;

    // Ім'я користувача
    private String name;
}
