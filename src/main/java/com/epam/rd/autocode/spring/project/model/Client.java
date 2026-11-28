package com.epam.rd.autocode.spring.project.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

/*
 Клієнт (покупець). Наслідує User, додає тільки баланс.
 Таблиця називається CLIENTS - так вона названа в sql.sql.
 !!! ClientModelTest вимагає, щоб у цьому класі було рівно 1 власне поле
 (balance) і рівно 2 конструктори: порожній та з 5 параметрами
 (4 від User + balance). Тому повний конструктор написано вручну:
 @AllArgsConstructor тут не підходить, він взяв би лише поле balance.
 Замість @Data використано @Getter/@Setter + callSuper, щоб equals/hashCode/toString
 враховували і поля батьківського класу User.
 */
@Entity
@Table(name = "CLIENTS")
@Getter
@Setter
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class Client extends User {

    // Баланс рахунку клієнта (гроші для покупок)
    private BigDecimal balance;

    // Конструктор з 5 параметрами: поля User + balance
    public Client(Long id, String email, String password, String name, BigDecimal balance) {
        super(id, email, password, name); // передаємо спільні поля в батьківський клас
        this.balance = balance;
    }
}
