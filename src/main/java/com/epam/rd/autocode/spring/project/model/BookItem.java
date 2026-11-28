package com.epam.rd.autocode.spring.project.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

/*
 Позиція замовлення: яка книга і скільки примірників.
 Таблиця BOOK_ITEMS. Одне замовлення (Order) містить багато таких позицій.
 BookItemModelTest вимагає рівно 4 поля та конструктор з усіма 4
 (порядок: id, order, book, quantity - його дає @AllArgsConstructor).
 */
@Entity
@Table(name = "BOOK_ITEMS")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BookItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // До якого замовлення належить позиція (колонка order_id).
    // Exclude - щоб уникнути нескінченної рекурсії в toString()/hashCode().
    @ManyToOne
    @JoinColumn(name = "order_id")
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Order order;

    // Яка книга замовлена (колонка book_id)
    @ManyToOne
    @JoinColumn(name = "book_id")
    private Book book;

    // Кількість примірників
    private Integer quantity;
}
