package com.epam.rd.autocode.spring.project.service.impl;

import com.epam.rd.autocode.spring.project.dto.BookItemDTO;
import com.epam.rd.autocode.spring.project.dto.OrderSummaryDTO;
import com.epam.rd.autocode.spring.project.exception.AlreadyExistException;
import com.epam.rd.autocode.spring.project.exception.ClientBlockedException;
import com.epam.rd.autocode.spring.project.exception.NotEnoughBalanceException;
import com.epam.rd.autocode.spring.project.exception.NotFoundException;
import com.epam.rd.autocode.spring.project.model.Client;
import com.epam.rd.autocode.spring.project.model.Employee;
import com.epam.rd.autocode.spring.project.model.Order;
import com.epam.rd.autocode.spring.project.repo.BlockedClientRepository;
import com.epam.rd.autocode.spring.project.repo.ClientRepository;
import com.epam.rd.autocode.spring.project.repo.EmployeeRepository;
import com.epam.rd.autocode.spring.project.repo.OrderRepository;
import com.epam.rd.autocode.spring.project.service.OrderConfirmationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

/**
 * Замовлення вважається підтвердженим, коли в ньому вказано працівника.
 * Нове замовлення створюється без працівника (employee = null).
 *
 * При підтвердженні:
 *  - клієнт не повинен бути заблокований;
 *  - на балансі клієнта має вистачати коштів;
 *  - сума замовлення списується з балансу клієнта.
 *
 * Скасувати замовлення клієнт може лише ДО підтвердження (гроші ще не списані,
 * тому повертати нічого не потрібно). Скасоване замовлення видаляється.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderConfirmationServiceImpl implements OrderConfirmationService {

    private final OrderRepository orderRepository;
    private final EmployeeRepository employeeRepository;
    private final ClientRepository clientRepository;
    private final BlockedClientRepository blockedClientRepository;

    @Override
    @Transactional(readOnly = true)
    public List<OrderSummaryDTO> getPendingOrders() {
        return orderRepository.findByEmployeeIsNull().stream()
                .map(this::toSummary)
                .toList();
    }

    @Override
    @Transactional
    public void confirmOrder(Long orderId, String employeeEmail) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new NotFoundException("Order not found: " + orderId));

        // 1. Не можна підтвердити замовлення двічі
        if (order.getEmployee() != null) {
            throw new AlreadyExistException("Order already confirmed: " + orderId);
        }

        // 2. Замовлення заблокованого клієнта підтверджувати не можна
        Client client = order.getClient();
        if (blockedClientRepository.existsByEmail(client.getEmail())) {
            throw new ClientBlockedException("Client is blocked: " + client.getEmail());
        }

        // 3. Перевіряємо, чи вистачає коштів (баланс міг змінитися після оформлення)
        BigDecimal balance = client.getBalance() == null ? BigDecimal.ZERO : client.getBalance();
        if (balance.compareTo(order.getPrice()) < 0) {
            throw new NotEnoughBalanceException("Not enough funds: balance " + balance
                    + ", order total " + order.getPrice());
        }

        Employee employee = employeeRepository.findByEmail(employeeEmail)
                .orElseThrow(() -> new NotFoundException("Employee not found: " + employeeEmail));

        // 4. Списуємо гроші та позначаємо замовлення підтвердженим.
        //    Усе в одній транзакції: якщо щось піде не так, зміни відкотяться.
        client.setBalance(balance.subtract(order.getPrice()));
        clientRepository.save(client);
        order.setEmployee(employee);
        orderRepository.save(order);
        log.info("Order {} confirmed by '{}', charged {} from '{}'",
                orderId, employeeEmail, order.getPrice(), client.getEmail());
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderSummaryDTO> getClientOrders(String clientEmail) {
        return orderRepository.findByClientEmail(clientEmail).stream()
                .map(this::toSummary)
                // найновіші замовлення першими
                .sorted(Comparator.comparing(OrderSummaryDTO::getOrderDate,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    @Override
    @Transactional
    public void cancelOrder(Long orderId, String clientEmail) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new NotFoundException("Order not found: " + orderId));

        // Чуже замовлення скасувати не можна. Відповідаємо "не знайдено",
        // щоб не розкривати, що таке замовлення взагалі існує.
        if (!order.getClient().getEmail().equals(clientEmail)) {
            throw new NotFoundException("Order not found: " + orderId);
        }

        // Підтверджене замовлення вже оплачене, його скасувати не можна
        if (order.getEmployee() != null) {
            throw new AlreadyExistException("Order already confirmed and cannot be cancelled: " + orderId);
        }

        // cascade = ALL: разом із замовленням видаляються і його позиції
        orderRepository.delete(order);
        log.info("Order {} cancelled by client '{}'", orderId, clientEmail);
    }

    // Сутність Order -> OrderSummaryDTO (вручну, бо структури різні)
    private OrderSummaryDTO toSummary(Order order) {
        List<BookItemDTO> items = order.getBookItems().stream()
                .map(i -> new BookItemDTO(i.getBook().getName(), i.getQuantity()))
                .toList();
        String employeeEmail = order.getEmployee() == null ? null : order.getEmployee().getEmail();
        return new OrderSummaryDTO(order.getId(), order.getClient().getEmail(), employeeEmail,
                order.getOrderDate(), order.getPrice(), items);
    }
}
