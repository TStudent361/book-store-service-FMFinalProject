package com.epam.rd.autocode.spring.project.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/*
 DTO клієнта. ClientDTOTest вимагає рівно 4 поля:
 email, password, name, balance та 2 конструктори (порожній і з 4 параметрами).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ClientDTO {

    // Має бути непорожнім і мати формат email
    @NotBlank
    @Email
    private String email;

    @NotBlank
    private String password;

    @NotBlank
    private String name;

    // Баланс: обов'язковий, не може бути від'ємним (нуль дозволений)
    @NotNull
    @PositiveOrZero
    private BigDecimal balance;
}
