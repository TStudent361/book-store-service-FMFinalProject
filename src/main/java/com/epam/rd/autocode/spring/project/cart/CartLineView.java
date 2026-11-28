package com.epam.rd.autocode.spring.project.cart;

import com.epam.rd.autocode.spring.project.dto.BookDTO;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;

/**
 * Один рядок кошика для показу на сторінці: книга, кількість і сума (ціна * кількість).
 */
@Getter
@AllArgsConstructor
public class CartLineView {
    private final BookDTO book;
    private final int quantity;
    private final BigDecimal subtotal;
}
