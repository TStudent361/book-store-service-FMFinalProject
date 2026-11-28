package com.epam.rd.autocode.spring.project.service.impl;

import com.epam.rd.autocode.spring.project.dto.BookItemDTO;
import com.epam.rd.autocode.spring.project.dto.OrderDTO;
import com.epam.rd.autocode.spring.project.exception.ClientBlockedException;
import com.epam.rd.autocode.spring.project.exception.NotEnoughBalanceException;
import com.epam.rd.autocode.spring.project.exception.NotFoundException;
import com.epam.rd.autocode.spring.project.model.Book;
import com.epam.rd.autocode.spring.project.model.BookItem;
import com.epam.rd.autocode.spring.project.model.Client;
import com.epam.rd.autocode.spring.project.model.Employee;
import com.epam.rd.autocode.spring.project.model.Order;
import com.epam.rd.autocode.spring.project.repo.BlockedClientRepository;
import com.epam.rd.autocode.spring.project.repo.BookRepository;
import com.epam.rd.autocode.spring.project.repo.ClientRepository;
import com.epam.rd.autocode.spring.project.repo.EmployeeRepository;
import com.epam.rd.autocode.spring.project.repo.OrderRepository;
import com.epam.rd.autocode.spring.project.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Бізнес-логіка замовлень.
 *
 * Тут ModelMapper не використовується: OrderDTO має "плоскі" поля
 * (clientEmail, bookName), а сутність Order - вкладені об'єкти,
 * тому перетворення зроблено вручну в методі toDto().
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final ClientRepository clientRepository;
    private final EmployeeRepository employeeRepository;
    private final BookRepository bookRepository;
    private final BlockedClientRepository blockedClientRepository;

    @Override
    @Transactional(readOnly = true)
    public List<OrderDTO> getOrdersByClient(String clientEmail) {
        return orderRepository.findByClientEmail(clientEmail).stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderDTO> getOrdersByEmployee(String employeeEmail) {
        return orderRepository.findByEmployeeEmail(employeeEmail).stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    @Transactional
    public OrderDTO addOrder(OrderDTO dto) {
        // 1. Знаходимо клієнта (без нього замовлення неможливе)
        Client client = clientRepository.findByEmail(dto.getClientEmail())
                .orElseThrow(() -> new NotFoundException("Client not found: " + dto.getClientEmail()));

        // 2. Заблокований клієнт не може оформлювати замовлення
        //    (навіть якщо він залишився в системі зі старою сесією)
        if (blockedClientRepository.existsByEmail(client.getEmail())) {
            throw new ClientBlockedException("Client is blocked: " + client.getEmail());
        }

        // 3. Працівник необов'язковий: його призначають при підтвердженні
        Employee employee = null;
        if (dto.getEmployeeEmail() != null) {
            employee = employeeRepository.findByEmail(dto.getEmployeeEmail())
                    .orElseThrow(() -> new NotFoundException("Employee not found: " + dto.getEmployeeEmail()));
        }

        // 4. Створюємо замовлення, дату ставить сервер
        Order order = new Order();
        order.setClient(client);
        order.setEmployee(employee);
        order.setOrderDate(LocalDateTime.now());

        // 5. Перебираємо позиції, знаходимо книги і рахуємо загальну ціну
        BigDecimal total = BigDecimal.ZERO;
        for (BookItemDTO itemDto : dto.getBookItems()) {
            Book book = bookRepository.findByName(itemDto.getBookName())
                    .orElseThrow(() -> new NotFoundException("Book not found: " + itemDto.getBookName()));

            // id = null, бо позиція нова; зв'язуємо її із замовленням і книгою
            order.getBookItems().add(new BookItem(null, order, book, itemDto.getQuantity()));

            // сума += ціна книги * кількість
            total = total.add(book.getPrice().multiply(BigDecimal.valueOf(itemDto.getQuantity())));
        }
        order.setPrice(total);

        // 6. Перевіряємо баланс: замовлення, яке клієнт не може оплатити, не створюється
        BigDecimal balance = client.getBalance() == null ? BigDecimal.ZERO : client.getBalance();
        if (balance.compareTo(total) < 0) {
            throw new NotEnoughBalanceException("Not enough funds: balance " + balance + ", order total " + total);
        }

        log.info("Adding order for client '{}', total {}", client.getEmail(), total);

        // cascade = ALL у Order: разом із замовленням збережуться і всі BookItem
        return toDto(orderRepository.save(order));
    }

    // Перетворення сутності Order у OrderDTO вручну
    private OrderDTO toDto(Order order) {
        // кожну позицію перетворюємо в BookItemDTO (назва книги + кількість)
        List<BookItemDTO> items = order.getBookItems().stream()
                .map(item -> new BookItemDTO(item.getBook().getName(), item.getQuantity()))
                .toList();

        // працівника ще може не бути
        String employeeEmail = order.getEmployee() == null ? null : order.getEmployee().getEmail();

        return new OrderDTO(order.getClient().getEmail(), employeeEmail,
                order.getOrderDate(), order.getPrice(), items);
    }
}
