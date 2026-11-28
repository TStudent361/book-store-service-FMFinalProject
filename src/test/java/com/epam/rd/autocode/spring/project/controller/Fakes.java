package com.epam.rd.autocode.spring.project.controller;

import com.epam.rd.autocode.spring.project.dto.BookDTO;
import com.epam.rd.autocode.spring.project.dto.ClientDTO;
import com.epam.rd.autocode.spring.project.dto.EmployeeDTO;
import com.epam.rd.autocode.spring.project.dto.OrderDTO;
import com.epam.rd.autocode.spring.project.dto.OrderSummaryDTO;
import com.epam.rd.autocode.spring.project.exception.AlreadyExistException;
import com.epam.rd.autocode.spring.project.exception.NotFoundException;
import com.epam.rd.autocode.spring.project.service.BlockedClientService;
import com.epam.rd.autocode.spring.project.service.BookService;
import com.epam.rd.autocode.spring.project.service.ClientService;
import com.epam.rd.autocode.spring.project.service.EmployeeService;
import com.epam.rd.autocode.spring.project.service.OrderConfirmationService;
import com.epam.rd.autocode.spring.project.service.OrderService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Прості "підставні" (fake) реалізації сервісів для тестів контролерів.
 *
 * Чому не Mockito: у проєкті підключено стару версію Mockito, яка не працює
 * з найновішими версіями Java. Власні fake-класи працюють усюди й до того ж
 * зручні: у них є публічні поля, куди записується, що саме викликав контролер
 * (наприклад, "added" чи "deletedName"), і яку помилку сервіс має "кинути".
 *
 * Контролери тестуються ізольовано: справжня база даних та сервіси не потрібні.
 */
final class Fakes {

    private Fakes() {
    }

    // ------------------------------------------------------------------ книги
    static class FakeBookService implements BookService {
        final Map<String, BookDTO> books = new LinkedHashMap<>();
        final List<Pageable> requestedPages = new ArrayList<>(); // усі запити getBooks
        String lastSearch;
        BookDTO added;
        String updatedName;
        BookDTO updatedWith;
        String deletedName;

        void put(BookDTO book) {
            books.put(book.getName(), book);
        }

        @Override
        public List<BookDTO> getAllBooks() {
            return new ArrayList<>(books.values());
        }

        /** Імітує пошук за назвою/автором та нарізку на сторінки (сортування не виконує). */
        @Override
        public Page<BookDTO> getBooks(String search, Pageable pageable) {
            lastSearch = search;
            requestedPages.add(pageable);
            String text = search == null ? "" : search.trim().toLowerCase();
            List<BookDTO> matching = new ArrayList<>();
            for (BookDTO book : books.values()) {
                if (text.isEmpty()
                        || book.getName().toLowerCase().contains(text)
                        || book.getAuthor().toLowerCase().contains(text)) {
                    matching.add(book);
                }
            }
            int from = (int) Math.min(pageable.getOffset(), matching.size());
            int to = Math.min(from + pageable.getPageSize(), matching.size());
            return new PageImpl<>(new ArrayList<>(matching.subList(from, to)), pageable, matching.size());
        }

        @Override
        public BookDTO getBookByName(String name) {
            BookDTO book = books.get(name);
            if (book == null) {
                throw new NotFoundException("Book not found: " + name);
            }
            return book;
        }

        @Override
        public BookDTO updateBookByName(String name, BookDTO book) {
            getBookByName(name); // NotFoundException, якщо немає
            updatedName = name;
            updatedWith = book;
            return book;
        }

        @Override
        public void deleteBookByName(String name) {
            getBookByName(name);
            deletedName = name;
            books.remove(name);
        }

        @Override
        public BookDTO addBook(BookDTO book) {
            if (books.containsKey(book.getName())) {
                throw new AlreadyExistException("Book already exists: " + book.getName());
            }
            added = book;
            books.put(book.getName(), book);
            return book;
        }
    }

    // --------------------------------------------------------------- клієнти
    static class FakeClientService implements ClientService {
        final Map<String, ClientDTO> clients = new LinkedHashMap<>();
        ClientDTO added;
        String updatedEmail;
        ClientDTO updatedWith;
        String deletedEmail;
        String toppedUpEmail;
        BigDecimal toppedUpAmount;

        void put(ClientDTO client) {
            clients.put(client.getEmail(), client);
        }

        // Повертаємо КОПІЮ: контролер змінює DTO (наприклад, очищає пароль),
        // а "база" не повинна від цього змінюватися.
        private ClientDTO copy(ClientDTO c) {
            return new ClientDTO(c.getEmail(), c.getPassword(), c.getName(), c.getBalance());
        }

        @Override
        public List<ClientDTO> getAllClients() {
            List<ClientDTO> result = new ArrayList<>();
            clients.values().forEach(c -> result.add(copy(c)));
            return result;
        }

        @Override
        public ClientDTO getClientByEmail(String email) {
            ClientDTO client = clients.get(email);
            if (client == null) {
                throw new NotFoundException("Client not found: " + email);
            }
            return copy(client);
        }

        @Override
        public ClientDTO updateClientByEmail(String email, ClientDTO client) {
            getClientByEmail(email);
            updatedEmail = email;
            updatedWith = client;
            return client;
        }

        @Override
        public void deleteClientByEmail(String email) {
            getClientByEmail(email);
            deletedEmail = email;
            clients.remove(email);
        }

        @Override
        public ClientDTO addClient(ClientDTO client) {
            if (clients.containsKey(client.getEmail())) {
                throw new AlreadyExistException("Client already exists: " + client.getEmail());
            }
            added = client;
            clients.put(client.getEmail(), client);
            return client;
        }

        @Override
        public ClientDTO topUpBalance(String email, BigDecimal amount) {
            ClientDTO client = getClientByEmail(email);
            toppedUpEmail = email;
            toppedUpAmount = amount;
            return client;
        }
    }

    // ------------------------------------------------------------ працівники
    static class FakeEmployeeService implements EmployeeService {
        final Map<String, EmployeeDTO> employees = new LinkedHashMap<>();
        String updatedEmail;
        EmployeeDTO updatedWith;

        void put(EmployeeDTO employee) {
            employees.put(employee.getEmail(), employee);
        }

        private EmployeeDTO copy(EmployeeDTO e) {
            return new EmployeeDTO(e.getEmail(), e.getPassword(), e.getName(), e.getPhone(), e.getBirthDate());
        }

        @Override
        public List<EmployeeDTO> getAllEmployees() {
            List<EmployeeDTO> result = new ArrayList<>();
            employees.values().forEach(e -> result.add(copy(e)));
            return result;
        }

        @Override
        public EmployeeDTO getEmployeeByEmail(String email) {
            EmployeeDTO employee = employees.get(email);
            if (employee == null) {
                throw new NotFoundException("Employee not found: " + email);
            }
            return copy(employee);
        }

        @Override
        public EmployeeDTO updateEmployeeByEmail(String email, EmployeeDTO employee) {
            getEmployeeByEmail(email);
            updatedEmail = email;
            updatedWith = employee;
            return employee;
        }

        @Override
        public void deleteEmployeeByEmail(String email) {
            getEmployeeByEmail(email);
            employees.remove(email);
        }

        @Override
        public EmployeeDTO addEmployee(EmployeeDTO employee) {
            employees.put(employee.getEmail(), employee);
            return employee;
        }
    }

    // ------------------------------------------------------------ замовлення
    static class FakeOrderService implements OrderService {
        final List<OrderDTO> clientOrders = new ArrayList<>();
        final List<OrderDTO> employeeOrders = new ArrayList<>();
        OrderDTO added;
        RuntimeException addOrderFailure; // якщо задано - addOrder кидає цей виняток

        @Override
        public List<OrderDTO> getOrdersByClient(String clientEmail) {
            return clientOrders;
        }

        @Override
        public List<OrderDTO> getOrdersByEmployee(String employeeEmail) {
            return employeeOrders;
        }

        @Override
        public OrderDTO addOrder(OrderDTO order) {
            if (addOrderFailure != null) {
                throw addOrderFailure;
            }
            added = order;
            return order;
        }
    }

    static class FakeOrderConfirmationService implements OrderConfirmationService {
        final List<OrderSummaryDTO> pending = new ArrayList<>();
        final List<OrderSummaryDTO> clientOrders = new ArrayList<>();
        RuntimeException failure; // якщо задано - confirm/cancel кидають цей виняток
        Long confirmedId;
        String confirmedBy;
        Long cancelledId;
        String cancelledBy;

        @Override
        public List<OrderSummaryDTO> getPendingOrders() {
            return pending;
        }

        @Override
        public void confirmOrder(Long orderId, String employeeEmail) {
            if (failure != null) {
                throw failure;
            }
            confirmedId = orderId;
            confirmedBy = employeeEmail;
        }

        @Override
        public List<OrderSummaryDTO> getClientOrders(String clientEmail) {
            return clientOrders;
        }

        @Override
        public void cancelOrder(Long orderId, String clientEmail) {
            if (failure != null) {
                throw failure;
            }
            cancelledId = orderId;
            cancelledBy = clientEmail;
        }
    }

    // ------------------------------------------------------------ блокування
    static class FakeBlockedClientService implements BlockedClientService {
        final Set<String> blocked = new LinkedHashSet<>();

        @Override
        public void block(String email) {
            blocked.add(email);
        }

        @Override
        public void unblock(String email) {
            blocked.remove(email);
        }

        @Override
        public boolean isBlocked(String email) {
            return blocked.contains(email);
        }

        @Override
        public Set<String> getBlockedEmails() {
            return blocked;
        }
    }
}
