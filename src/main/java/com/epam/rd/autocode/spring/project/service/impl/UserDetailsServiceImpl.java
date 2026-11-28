package com.epam.rd.autocode.spring.project.service.impl;

import com.epam.rd.autocode.spring.project.model.Client;
import com.epam.rd.autocode.spring.project.model.Employee;
import com.epam.rd.autocode.spring.project.repo.BlockedClientRepository;
import com.epam.rd.autocode.spring.project.repo.ClientRepository;
import com.epam.rd.autocode.spring.project.repo.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * Каже Spring Security, як знайти користувача за логіном (email) і яка в нього роль.
 *
 * Спочатку шукаємо серед працівників (роль EMPLOYEE), потім серед клієнтів (роль CLIENT).
 * Заблокований клієнт отримує "locked"-акаунт - вхід для нього неможливий.
 */
@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    private final EmployeeRepository employeeRepository;
    private final ClientRepository clientRepository;
    private final BlockedClientRepository blockedClientRepository;

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        // 1. Працівник?
        Optional<Employee> employee = employeeRepository.findByEmail(email);
        if (employee.isPresent()) {
            return org.springframework.security.core.userdetails.User
                    .withUsername(employee.get().getEmail())
                    .password(employee.get().getPassword())
                    .roles("EMPLOYEE") // стане authority ROLE_EMPLOYEE
                    .build();
        }

        // 2. Клієнт?
        Client client = clientRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + email));

        return org.springframework.security.core.userdetails.User
                .withUsername(client.getEmail())
                .password(client.getPassword())
                .roles("CLIENT")
                .accountLocked(blockedClientRepository.existsByEmail(email)) // заблокований?
                .build();
    }
}
