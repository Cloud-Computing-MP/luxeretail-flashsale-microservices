
package com.luxeretail.productservice.dto;

import com.luxeretail.productservice.enums.ProductStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ProductResponse(

        Long id,
        String name,
        String description,
        BigDecimal price,
        String category,
        String imageUrl,
        ProductStatus status,
        boolean isFlashSale,
        BigDecimal flashSalePrice,
        LocalDateTime saleStartTime,
        LocalDateTime saleEndTime,
        LocalDateTime createdAt,
        LocalDateTime updatedAt

) {
}
