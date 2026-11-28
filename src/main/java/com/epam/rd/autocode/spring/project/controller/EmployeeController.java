package com.epam.rd.autocode.spring.project.controller;

import com.epam.rd.autocode.spring.project.dto.EmployeeDTO;
import com.epam.rd.autocode.spring.project.service.EmployeeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

import java.security.Principal;

/**
 * Профіль працівника: перегляд і редагування особистих даних.
 */
@Controller
@RequiredArgsConstructor
public class EmployeeController {

    private final EmployeeService employeeService;

    @GetMapping("/employee/profile")
    public String profile(Principal principal, Model model) {
        EmployeeDTO dto = employeeService.getEmployeeByEmail(principal.getName());
        dto.setPassword(""); // хеш пароля у форму не передаємо
        model.addAttribute("profile", dto);
        model.addAttribute("email", principal.getName());
        return "profile/employee";
    }

    @PostMapping("/employee/profile")
    public String updateProfile(@Valid @ModelAttribute("profile") EmployeeDTO profile,
                                BindingResult result, Principal principal, Model model) {
        // Перевіряємо лише поля, які можна редагувати (email і пароль з форми не валідуємо)
        if (result.hasFieldErrors("name") || result.hasFieldErrors("birthDate")) {
            model.addAttribute("email", principal.getName());
            return "profile/employee";
        }
        profile.setEmail(null); // email змінювати не можна
        // порожній пароль = "не змінювати пароль"
        if (profile.getPassword() != null && profile.getPassword().isBlank()) {
            profile.setPassword(null);
        }
        employeeService.updateEmployeeByEmail(principal.getName(), profile);
        return "redirect:/employee/profile?saved";
    }
}
