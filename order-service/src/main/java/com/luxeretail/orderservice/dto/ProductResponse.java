
package com.luxeretail.orderservice.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ProductResponse(

        Long id,
        String name,
        String description,
        BigDecimal price,
        String category,
        String imageUrl,
        String status,
        boolean isFlashSale,
        BigDecimal flashSalePrice,
        LocalDateTime saleStartTime,
        LocalDateTime saleEndTime,
        LocalDateTime createdAt,
        LocalDateTime updatedAt

) {
}
