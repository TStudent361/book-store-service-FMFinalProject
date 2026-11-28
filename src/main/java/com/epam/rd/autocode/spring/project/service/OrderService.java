package com.epam.rd.autocode.spring.project.service;

import com.epam.rd.autocode.spring.project.dto.OrderDTO;

import java.util.*;

/*
 Інтерфейс сервісу замовлень.
 Реалізація - OrderServiceImpl.
 */
public interface OrderService {

    // Усі замовлення клієнта за його email
    List<OrderDTO> getOrdersByClient(String clientEmail);

    // Усі замовлення, оброблені працівником з цим email
    List<OrderDTO> getOrdersByEmployee(String employeeEmail);

    // Створити нове замовлення
    OrderDTO addOrder(OrderDTO order);
}
