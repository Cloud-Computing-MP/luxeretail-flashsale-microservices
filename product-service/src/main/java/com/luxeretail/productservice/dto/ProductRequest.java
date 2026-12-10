
package com.luxeretail.productservice.dto;

import com.luxeretail.productservice.enums.ProductStatus;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ProductRequest(

        @NotBlank(message = "Product name is required")
        @Size(max = 150)
        String name,

        String description,

        @NotNull(message = "Product price is required")
        @DecimalMin(value = "0.01", message = "Price must be greater than zero")
        @Digits(integer = 8, fraction = 2)
        BigDecimal price,

        @NotBlank(message = "Category is required")
        @Size(max = 100)
        String category,

        @Size(max = 500)
        String imageUrl,

        @NotNull(message = "Product status is required")
        ProductStatus status,

        boolean isFlashSale,

        @DecimalMin(value = "0.01", message = "Flash sale price must be greater than zero")
        @Digits(integer = 8, fraction = 2)
        BigDecimal flashSalePrice,

        LocalDateTime saleStartTime,

        LocalDateTime saleEndTime

) {
}
