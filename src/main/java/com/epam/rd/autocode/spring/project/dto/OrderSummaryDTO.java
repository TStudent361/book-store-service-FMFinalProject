package com.epam.rd.autocode.spring.project.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Замовлення разом з його id - для дій над конкретним замовленням:
 * підтвердження (працівник) і скасування (клієнт).
 *
 * Звичайний OrderDTO id не містить (так вимагає тест OrderDTOTest), тому
 * для таких дій потрібен окремий DTO.
 *
 * Статус визначається полем employeeEmail:
 *  null  = замовлення чекає підтвердження,
 *  email = його підтвердив цей працівник.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderSummaryDTO {
    private Long id;
    private String clientEmail;
    private String employeeEmail;
    private LocalDateTime orderDate;
    private BigDecimal price;
    private List<BookItemDTO> bookItems;
}
