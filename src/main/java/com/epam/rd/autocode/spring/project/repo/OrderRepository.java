package com.epam.rd.autocode.spring.project.repo;

import com.epam.rd.autocode.spring.project.model.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Репозиторій замовлень (таблиця ORDERS).
 */
@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    // Усі замовлення клієнта за його email
    List<Order> findByClientEmail(String email);

    // Усі замовлення, оброблені працівником з цим email
    List<Order> findByEmployeeEmail(String email);

    // Замовлення, які ще ніхто не підтвердив (працівник не призначений)
    List<Order> findByEmployeeIsNull();
}
