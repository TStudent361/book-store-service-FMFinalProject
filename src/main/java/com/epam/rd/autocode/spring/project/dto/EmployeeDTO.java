package com.epam.rd.autocode.spring.project.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import org.springframework.format.annotation.DateTimeFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * DTO працівника. EmployeeDTOTest вимагає рівно 5 полів:
 * email, password, name, phone, birthDate та 2 конструктори.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class EmployeeDTO {

    @NotBlank
    @Email
    private String email;

    @NotBlank
    private String password;

    @NotBlank
    private String name;

    // Телефон необов'язковий
    private String phone;

    // Дата народження має бути в минулому
    // Формат ISO (yyyy-MM-dd) - саме його надсилає і показує <input type="date">
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    @Past
    private LocalDate birthDate;
}
