package com.epam.rd.autocode.spring.project.dto;

import com.epam.rd.autocode.spring.project.model.enums.AgeGroup;
import com.epam.rd.autocode.spring.project.model.enums.Language;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import org.springframework.format.annotation.DateTimeFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * DTO (Data Transfer Object) книги - "обгортка" даних для передачі
 * між контролером, сервісом і шаблонами. Це не сутність бази даних:
 * тут немає id, і користувач бачить лише потрібні поля.
 *
 * BookDTOTest вимагає: рівно 10 приватних полів, 2 публічні конструктори
 * (порожній та з 10 параметрами). Тому тут не можна додавати зайві поля.
 *
 * Анотації @NotBlank, @NotNull, @Positive та ін. - це ВАЛІДАЦІЯ (вимога завдання).
 * Вони спрацюють, коли в контролері параметр позначено @Valid.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BookDTO {

    // Не може бути null або порожнім рядком чи пробілами
    @NotBlank
    private String name;

    @NotBlank
    private String genre;

    // Обов'язково має бути вибрана вікова група
    @NotNull
    private AgeGroup ageGroup;

    // Обов'язкова і строго більша за нуль
    @NotNull
    @Positive
    private BigDecimal price;

    // Дата не може бути в майбутньому
    // Формат ISO (yyyy-MM-dd) - саме його надсилає і показує <input type="date">
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    @PastOrPresent
    private LocalDate publicationDate;

    @NotBlank
    private String author;

    // Кількість сторінок: обов'язкова і більша за нуль
    @NotNull
    @Positive
    private Integer pages;

    // Необов'язкові поля - без обмежень
    private String characteristics;
    private String description;

    @NotNull
    private Language language;
}
