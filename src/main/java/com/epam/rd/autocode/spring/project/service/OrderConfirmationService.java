package com.epam.rd.autocode.spring.project.service;

import com.epam.rd.autocode.spring.project.dto.OrderSummaryDTO;

import java.util.List;

/**
 * Дії над окремими замовленнями (за id): підтвердження працівником
 * та скасування клієнтом. Окремий сервіс, щоб не змінювати OrderService із завдання.
 */
public interface OrderConfirmationService {

    // Замовлення, які чекають на підтвердження
    List<OrderSummaryDTO> getPendingOrders();

    // Працівник з цим email підтверджує замовлення з цим id
    void confirmOrder(Long orderId, String employeeEmail);

    // Усі замовлення клієнта (з id і статусом), найновіші першими
    List<OrderSummaryDTO> getClientOrders(String clientEmail);

    // Клієнт скасовує СВОЄ замовлення. Можливо лише доки його не підтвердив працівник.
    void cancelOrder(Long orderId, String clientEmail);
}
