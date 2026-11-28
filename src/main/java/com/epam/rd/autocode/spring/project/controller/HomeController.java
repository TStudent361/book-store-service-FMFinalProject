package com.epam.rd.autocode.spring.project.controller;

import com.epam.rd.autocode.spring.project.dto.ClientDTO;
import com.epam.rd.autocode.spring.project.exception.AlreadyExistException;
import com.epam.rd.autocode.spring.project.service.ClientService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

import java.math.BigDecimal;

/**
 * Публічні сторінки: головна, вхід, реєстрація нового клієнта.
 * Сам вхід (POST /login) обробляє Spring Security, не цей клас.
 */
@Controller
@RequiredArgsConstructor
public class HomeController {

    private final ClientService clientService;

    /**
     * Об'єкт форми реєстрації. Баланс одразу 0: самостійно задати собі
     * гроші користувач не може (див. @InitBinder нижче).
     */
    @ModelAttribute("clientForm")
    public ClientDTO clientForm() {
        ClientDTO dto = new ClientDTO();
        dto.setBalance(BigDecimal.ZERO);
        return dto;
    }

    // Забороняємо приймати поле balance з форми (захист від підміни)
    @InitBinder("clientForm")
    public void initBinder(WebDataBinder binder) {
        binder.setDisallowedFields("balance");
    }

    @GetMapping("/")
    public String index() {
        return "index";
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/register")
    public String registerForm() {
        return "register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("clientForm") ClientDTO form, BindingResult result) {
        // 1. Помилки валідації (порожнє ім'я, невірний email...) - показуємо форму знову
        if (result.hasErrors()) {
            return "register";
        }
        try {
            clientService.addClient(form);
        } catch (AlreadyExistException e) {
            // 2. Такий email уже зайнятий - помилка біля поля email
            result.rejectValue("email", "register.email.exists", "This email is already registered.");
            return "register";
        }
        // 3. Успіх - на сторінку входу з повідомленням
        return "redirect:/login?registered";
    }
}
