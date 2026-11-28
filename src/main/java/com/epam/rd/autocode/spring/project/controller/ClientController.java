package com.epam.rd.autocode.spring.project.controller;

import com.epam.rd.autocode.spring.project.dto.ClientDTO;
import com.epam.rd.autocode.spring.project.service.BlockedClientService;
import com.epam.rd.autocode.spring.project.security.JwtService;
import com.epam.rd.autocode.spring.project.service.ClientService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.security.Principal;

/**
 * Усе, що стосується клієнтів:
 *  - /clients, /clients/block, /clients/unblock  - для працівника (список, блокування)
 *  - /client/profile, /client/delete             - для самого клієнта (профіль, видалення акаунта)
 */
@Controller
@RequiredArgsConstructor
public class ClientController {

    private final ClientService clientService;
    private final BlockedClientService blockedClientService;
    private final JwtService jwtService;

    // ---------- Для працівника ----------

    // Список зареєстрованих клієнтів зі статусом блокування
    @GetMapping("/clients")
    public String list(Model model) {
        model.addAttribute("clients", clientService.getAllClients());
        model.addAttribute("blocked", blockedClientService.getBlockedEmails());
        return "clients/list";
    }

    @PostMapping("/clients/block")
    public String block(@RequestParam String email) {
        blockedClientService.block(email);
        return "redirect:/clients";
    }

    @PostMapping("/clients/unblock")
    public String unblock(@RequestParam String email) {
        blockedClientService.unblock(email);
        return "redirect:/clients";
    }

    // ---------- Для клієнта ----------

    @GetMapping("/client/profile")
    public String profile(Principal principal, Model model) {
        ClientDTO dto = clientService.getClientByEmail(principal.getName());
        dto.setPassword(""); // хеш пароля у форму не передаємо
        model.addAttribute("profile", dto);
        model.addAttribute("email", principal.getName());
        return "profile/client";
    }

    @PostMapping("/client/profile")
    public String updateProfile(@Valid @ModelAttribute("profile") ClientDTO profile,
                                BindingResult result, Principal principal, Model model) {
        // Редагувати можна лише ім'я та пароль. Помилки інших полів (email, balance)
        // ігноруємо, бо ці поля з форми не приймаються.
        if (result.hasFieldErrors("name")) {
            model.addAttribute("email", principal.getName());
            // баланс з форми не приймається, тому підставляємо поточний із бази
            profile.setBalance(clientService.getClientByEmail(principal.getName()).getBalance());
            return "profile/client";
        }
        profile.setEmail(null);   // email змінювати не можна
        profile.setBalance(null); // баланс змінювати не можна
        // порожній пароль = "не змінювати пароль"
        if (profile.getPassword() != null && profile.getPassword().isBlank()) {
            profile.setPassword(null);
        }
        clientService.updateClientByEmail(principal.getName(), profile);
        return "redirect:/client/profile?saved";
    }

    // Поповнення балансу (імітація). Верхня межа суми - щоб не вводили абсурдні значення.
    private static final BigDecimal MAX_TOP_UP = new BigDecimal("100000");

    @PostMapping("/client/topup")
    public String topUp(@RequestParam(required = false) BigDecimal amount, Principal principal) {
        // сума має бути додатною і не більшою за ліміт
        if (amount == null || amount.signum() <= 0 || amount.compareTo(MAX_TOP_UP) > 0) {
            return "redirect:/client/profile?topupError";
        }
        clientService.topUpBalance(principal.getName(), amount);
        return "redirect:/client/profile?toppedUp";
    }

    // Клієнт видаляє власний акаунт і одразу "виходить": у stateless-схемі
    // вихід = видалення cookie з JWT (сесії, яку треба знищувати, немає)
    @PostMapping("/client/delete")
    public String deleteAccount(Principal principal, HttpServletResponse response) {
        clientService.deleteClientByEmail(principal.getName());
        response.addHeader(HttpHeaders.SET_COOKIE, jwtService.clearCookie().toString());
        return "redirect:/?deleted";
    }
}
