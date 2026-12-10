
package com.luxeretail.inventoryservice.dto;

import java.time.LocalDateTime;

public record InventoryResponse(

        Long id,
        Long productId,
        Integer totalQuantity,
        Integer reservedQuantity,
        Integer availableQuantity,
        LocalDateTime createdAt,
        LocalDateTime updatedAt

) {
}
