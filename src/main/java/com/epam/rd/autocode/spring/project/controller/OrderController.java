package com.epam.rd.autocode.spring.project.controller;

import com.epam.rd.autocode.spring.project.cart.Cart;
import com.epam.rd.autocode.spring.project.cart.CartLineView;
import com.epam.rd.autocode.spring.project.dto.BookDTO;
import com.epam.rd.autocode.spring.project.dto.BookItemDTO;
import com.epam.rd.autocode.spring.project.dto.OrderDTO;
import com.epam.rd.autocode.spring.project.exception.AlreadyExistException;
import com.epam.rd.autocode.spring.project.exception.ClientBlockedException;
import com.epam.rd.autocode.spring.project.exception.NotEnoughBalanceException;
import com.epam.rd.autocode.spring.project.exception.NotFoundException;
import com.epam.rd.autocode.spring.project.service.BlockedClientService;
import com.epam.rd.autocode.spring.project.service.BookService;
import com.epam.rd.autocode.spring.project.service.ClientService;
import com.epam.rd.autocode.spring.project.service.OrderConfirmationService;
import com.epam.rd.autocode.spring.project.service.OrderService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Кошик та замовлення.
 *  Клієнт:    /cart, /cart/add, /cart/remove, /cart/checkout, /orders, /orders/{id}/cancel
 *  Працівник: /orders/manage, /orders/{id}/confirm
 *
 * Кошик зберігається в cookie (клас Cart), тому кожен метод кошика читає його із запиту
 * (HttpServletRequest) і, якщо кошик змінився, записує у відповідь (HttpServletResponse).
 */
@Controller
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final OrderConfirmationService orderConfirmationService;
    private final BookService bookService;
    private final ClientService clientService;
    private final BlockedClientService blockedClientService;
    private final Cart cart; // робота з cookie-кошиком

    // ---------- Кошик (клієнт) ----------

    @GetMapping("/cart")
    public String showCart(Authentication authentication, HttpServletRequest request,
                           HttpServletResponse response, Model model) {
        String owner = authentication.getName();
        Map<String, Integer> items = cart.load(request, owner);

        List<CartLineView> lines = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        boolean changed = false;

        // працюємо з копією, бо в циклі можемо видаляти з кошика
        for (Map.Entry<String, Integer> entry : new LinkedHashMap<>(items).entrySet()) {
            try {
                BookDTO book = bookService.getBookByName(entry.getKey());
                BigDecimal subtotal = book.getPrice().multiply(BigDecimal.valueOf(entry.getValue()));
                lines.add(new CartLineView(book, entry.getValue(), subtotal));
                total = total.add(subtotal);
            } catch (NotFoundException e) {
                items.remove(entry.getKey()); // книгу видалили з магазину - прибираємо з кошика
                changed = true;
            }
        }
        if (changed) {
            cart.save(response, owner, items);
        }
        model.addAttribute("lines", lines);
        model.addAttribute("total", total);
        // поточний баланс клієнта - щоб було видно, чи вистачить коштів
        model.addAttribute("balance", clientService.getClientByEmail(owner).getBalance());
        return "cart";
    }

    @PostMapping("/cart/add")
    public String addToCart(@RequestParam String bookName,
                            @RequestParam(defaultValue = "1") int quantity,
                            Authentication authentication,
                            HttpServletRequest request, HttpServletResponse response) {
        bookService.getBookByName(bookName); // перевірка, що книга існує (інакше 404)

        String owner = authentication.getName();
        Map<String, Integer> items = cart.load(request, owner);

        // кошик не може бути безмежним (cookie має обмежений розмір)
        if (!items.containsKey(bookName) && items.size() >= Cart.MAX_DISTINCT_ITEMS) {
            return "redirect:/books?cartFull";
        }
        int amount = Math.min(Cart.MAX_QUANTITY, Math.max(1, quantity)); // від 1 до MAX
        items.merge(bookName, amount, (a, b) -> Math.min(Cart.MAX_QUANTITY, a + b));
        cart.save(response, owner, items);
        return "redirect:/books?added";
    }

    @PostMapping("/cart/remove")
    public String removeFromCart(@RequestParam String bookName, Authentication authentication,
                                 HttpServletRequest request, HttpServletResponse response) {
        String owner = authentication.getName();
        Map<String, Integer> items = cart.load(request, owner);
        items.remove(bookName);
        cart.save(response, owner, items);
        return "redirect:/cart";
    }

    // Оформлення замовлення: кошик -> OrderDTO -> OrderService
    @PostMapping("/cart/checkout")
    public String checkout(Authentication authentication,
                           HttpServletRequest request, HttpServletResponse response) {
        String owner = authentication.getName();
        Map<String, Integer> items = cart.load(request, owner);
        if (items.isEmpty()) {
            return "redirect:/cart";
        }
        List<BookItemDTO> bookItems = new ArrayList<>();
        items.forEach((name, qty) -> bookItems.add(new BookItemDTO(name, qty)));

        // email клієнта беремо з автентифікації, а не з форми: підробити його не можна.
        // Працівник, дата й ціна заповнюються на сервері.
        OrderDTO order = new OrderDTO(owner, null, null, null, bookItems);
        try {
            orderService.addOrder(order);
        } catch (NotEnoughBalanceException e) {
            // коштів не вистачає - кошик НЕ очищуємо, клієнт може поповнити баланс і спробувати ще раз
            return "redirect:/cart?insufficient";
        } catch (ClientBlockedException e) {
            return "redirect:/cart?blocked";
        }
        cart.clear(response);
        return "redirect:/orders?ordered";
    }

    // ---------- Замовлення ----------

    // Клієнт бачить свої замовлення; працівника перенаправляємо на сторінку керування
    @GetMapping("/orders")
    public String myOrders(Authentication authentication, Model model) {
        boolean employee = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_EMPLOYEE"));
        if (employee) {
            return "redirect:/orders/manage";
        }
        model.addAttribute("orders", orderConfirmationService.getClientOrders(authentication.getName()));
        return "orders/list";
    }

    // Клієнт скасовує своє замовлення (лише поки його не підтвердив працівник)
    @PostMapping("/orders/{id}/cancel")
    public String cancel(@PathVariable Long id, Authentication authentication) {
        try {
            orderConfirmationService.cancelOrder(id, authentication.getName());
        } catch (AlreadyExistException e) {
            return "redirect:/orders?notCancellable";
        }
        return "redirect:/orders?cancelled";
    }

    // Працівник: замовлення, що чекають підтвердження, і ті, які він уже підтвердив
    @GetMapping("/orders/manage")
    public String manageOrders(Authentication authentication, Model model) {
        model.addAttribute("pending", orderConfirmationService.getPendingOrders());
        model.addAttribute("confirmed", orderService.getOrdersByEmployee(authentication.getName()));
        // email-и заблокованих клієнтів: для таких замовлень кнопку "Підтвердити" не показуємо
        model.addAttribute("blocked", blockedClientService.getBlockedEmails());
        return "orders/manage";
    }

    @PostMapping("/orders/{id}/confirm")
    public String confirm(@PathVariable Long id, Authentication authentication) {
        try {
            orderConfirmationService.confirmOrder(id, authentication.getName());
        } catch (NotEnoughBalanceException e) {
            return "redirect:/orders/manage?insufficient";
        } catch (ClientBlockedException e) {
            return "redirect:/orders/manage?blocked";
        }
        return "redirect:/orders/manage?confirmed";
    }
}
