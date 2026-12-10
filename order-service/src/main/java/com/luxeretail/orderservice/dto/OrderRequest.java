
package com.luxeretail.orderservice.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record OrderRequest(

        @NotNull(message = "Customer ID is required")
        @Min(value = 1, message = "Customer ID must be positive")
        Long customerId,

        @NotNull(message = "Product ID is required")
        @Min(value = 1, message = "Product ID must be positive")
        Long productId,

        @NotNull(message = "Quantity is required")
        @Min(value = 1, message = "Quantity must be at least 1")
        Integer quantity

) {
}
