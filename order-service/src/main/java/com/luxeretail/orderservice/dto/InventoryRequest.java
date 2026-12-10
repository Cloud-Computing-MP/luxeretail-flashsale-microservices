
package com.luxeretail.orderservice.dto;

public record InventoryRequest(

        Long orderId,
        Long productId,
        Integer quantity

) {
}
