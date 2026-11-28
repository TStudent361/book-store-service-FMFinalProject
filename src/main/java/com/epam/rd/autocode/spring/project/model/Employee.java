package com.epam.rd.autocode.spring.project.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.time.LocalDate;

/*
 Працівник магазину. Наслідує User, додає телефон і дату народження.
 Таблиця EMPLOYEES (так у sql.sql). Поле birthDate автоматично
 відображається на колонку BIRTH_DATE (Spring перетворює camelCase у snake_case).
 EmployeeModelTest вимагає: рівно 2 власні поля, 2 конструктори
 (порожній та з 6 параметрами: 4 від User + phone + birthDate).
 */
@Entity
@Table(name = "EMPLOYEES")
@Getter
@Setter
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class Employee extends User {

    // Телефон працівника
    private String phone;

    // Дата народження
    private LocalDate birthDate;

    // Конструктор з 6 параметрами: поля User + phone + birthDate
    public Employee(Long id, String email, String password, String name,
                    String phone, LocalDate birthDate) {
        super(id, email, password, name);
        this.phone = phone;
        this.birthDate = birthDate;
    }
}
