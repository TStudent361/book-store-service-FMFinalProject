package com.epam.rd.autocode.spring.project.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/*
 DTO замовлення. OrderDTOTest вимагає рівно 5 полів і 2 конструктори.
 Деякі поля (employeeEmail, orderDate, price) не мають @NotNull, бо їх
 заповнює система, а не користувач: працівник підтверджує замовлення пізніше,
 дата ставиться автоматично, а сума рахується на сервері.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderDTO {

    // Email клієнта, який робить замовлення (обов'язковий)
    @NotBlank
    @Email
    private String clientEmail;

    // Email працівника, що обробив замовлення (спочатку може бути null)
    private String employeeEmail;

    // Дата й час замовлення (ставить сервер)
    private LocalDateTime orderDate;

    // Загальна ціна (рахує сервер)
    private BigDecimal price;

    // Список позицій: не може бути порожнім.
    // @Valid змушує перевіряти і кожен BookItemDTO всередині списку.
    @NotEmpty
    @Valid
    private List<BookItemDTO> bookItems;
}
