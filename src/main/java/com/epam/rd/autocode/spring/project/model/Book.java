package com.epam.rd.autocode.spring.project.model;

import com.epam.rd.autocode.spring.project.model.enums.AgeGroup;
import com.epam.rd.autocode.spring.project.model.enums.Language;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

/*
 Книга. Таблиця BOOKS.
 */
@Entity
@Table(name = "BOOKS")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Book {

    // Первинний ключ, генерується базою
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Назва книги (за нею ми шукаємо книги в сервісах)
    private String name;

    // Жанр
    private String genre;

    // Вікова група. STRING - у базі лежить текст 'ADULT', а не номер константи.
    @Enumerated(EnumType.STRING)
    private AgeGroup ageGroup;

    // Ціна
    private BigDecimal price;

    // Дата публікації. У sql.sql колонка називається publication_year,
    // тому вказуємо ім'я колонки явно.
    @Column(name = "publication_year")
    private LocalDate publicationDate;

    // Автор
    private String author;

    // Кількість сторінок. У sql.sql колонка називається number_of_pages.
    @Column(name = "number_of_pages")
    private Integer pages;

    // Особливості книги (короткий опис)
    private String characteristics;

    // Повний опис
    private String description;

    // Мова книги (текстом у базі, як AgeGroup)
    @Enumerated(EnumType.STRING)
    private Language language;
}
