
package com.luxeretail.orderservice.dto;

import com.luxeretail.orderservice.enums.OrderStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record OrderResponse(

        Long id,
        Long customerId,
        Long productId,
        Integer quantity,
        BigDecimal unitPrice,
        BigDecimal totalAmount,
        boolean flashSale,
        OrderStatus status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt

) {
}
