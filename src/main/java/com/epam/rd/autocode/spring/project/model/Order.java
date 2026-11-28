package com.epam.rd.autocode.spring.project.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/*
 Замовлення. Таблиця називається ORDERS (а не ORDER), бо ORDER - це
 зарезервоване слово в SQL і викликало б помилку.
 Зв'язки:
  - багато замовлень -> один клієнт (client)
  - багато замовлень -> один працівник (employee), який його підтвердив
  - одне замовлення -> багато позицій BookItem (bookItems)
 OrderModelTest вимагає рівно 6 полів та конструктор з усіма 6 (даємо @AllArgsConstructor).
 */
@Entity
@Table(name = "ORDERS")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Хто зробив замовлення. У таблиці ORDERS буде колонка client_id (зовнішній ключ).
    @ManyToOne
    @JoinColumn(name = "client_id")
    private Client client;

    // Який працівник обробив замовлення (може бути null, поки не підтверджено).
    @ManyToOne
    @JoinColumn(name = "employee_id")
    private Employee employee;

    // Дата й час створення замовлення
    private LocalDateTime orderDate;

    // Загальна вартість замовлення
    private BigDecimal price;

    // Список позицій замовлення.
    //  mappedBy = "order"    - зв'язок "керується" полем order у класі BookItem
    //  cascade = ALL         - збереження/видалення замовлення автоматично зберігає/видаляє позиції
    //  orphanRemoval = true  - позиція, прибрана зі списку, видаляється з бази
    // @ToString.Exclude і @EqualsAndHashCode.Exclude потрібні, щоб Order і BookItem
    // не викликали toString()/hashCode() один одного по колу (нескінченна рекурсія).
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<BookItem> bookItems = new ArrayList<>();
}
