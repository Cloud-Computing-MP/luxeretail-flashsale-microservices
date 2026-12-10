
package com.luxeretail.orderservice.client;

import com.luxeretail.orderservice.dto.InventoryRequest;
import com.luxeretail.orderservice.dto.InventoryResponse;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class InventoryClient {

    private final RestClient inventoryRestClient;

    public InventoryClient(RestClient inventoryRestClient) {
        this.inventoryRestClient = inventoryRestClient;
    }

    // Reserve Stock
    public InventoryResponse reserveStock(InventoryRequest request) {

        return inventoryRestClient.post()
                .uri("/api/inventory/reserve")
                .body(request)
                .retrieve()
                .body(InventoryResponse.class);
    }

    // Release Stock
    public InventoryResponse releaseStock(InventoryRequest request) {

        return inventoryRestClient.post()
                .uri("/api/inventory/release")
                .body(request)
                .retrieve()
                .body(InventoryResponse.class);
    }

    // Complete Reservation
    public InventoryResponse completeReservation(InventoryRequest request) {

        return inventoryRestClient.post()
                .uri("/api/inventory/complete")
                .body(request)
                .retrieve()
                .body(InventoryResponse.class);
    }
}
