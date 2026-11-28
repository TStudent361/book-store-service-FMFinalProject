package com.epam.rd.autocode.spring.project.repo;

import com.epam.rd.autocode.spring.project.model.Employee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/*
 Репозиторій працівників (таблиця EMPLOYEES).
 */
@Repository
public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    // Знайти працівника за email
    Optional<Employee> findByEmail(String email);

    // Чи є працівник з таким email
    boolean existsByEmail(String email);
}
