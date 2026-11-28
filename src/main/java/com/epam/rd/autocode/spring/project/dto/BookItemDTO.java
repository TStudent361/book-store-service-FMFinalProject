package com.epam.rd.autocode.spring.project.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/*
 DTO позиції замовлення: назва книги і кількість.
 Рівно 2 поля і 2 конструктори (порожній та з 2 параметрами).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BookItemDTO {

    // Назва книги. За нею сервіс знаходить книгу в базі.
    @NotBlank
    private String bookName;

    // Скільки примірників замовлено (має бути більше нуля)
    @NotNull
    @Positive
    private Integer quantity;
}
