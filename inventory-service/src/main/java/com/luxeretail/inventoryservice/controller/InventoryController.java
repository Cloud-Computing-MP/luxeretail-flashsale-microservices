
package com.luxeretail.inventoryservice.controller;

import com.luxeretail.inventoryservice.dto.*;
import com.luxeretail.inventoryservice.service.InventoryService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    // Create Inventory
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public InventoryResponse createInventory(
            @Valid @RequestBody InventoryRequest request
    ) {
        return inventoryService.createInventory(request);
    }

    // Get All Inventory
    @GetMapping
    public List<InventoryResponse> getAllInventory() {
        return inventoryService.getAllInventory();
    }

    // Get Inventory By Product ID
    @GetMapping("/{productId}")
    public InventoryResponse getInventoryByProductId(
            @PathVariable Long productId
    ) {
        return inventoryService.getInventoryByProductId(productId);
    }

    // Update Inventory
    @PutMapping("/{productId}")
    public InventoryResponse updateInventory(
            @PathVariable Long productId,
            @Valid @RequestBody InventoryRequest request
    ) {
        return inventoryService.updateInventory(productId, request);
    }

    // Reserve Stock
    @PostMapping("/reserve")
    public InventoryResponse reserveStock(
            @Valid @RequestBody ReserveRequest request
    ) {
        return inventoryService.reserveStock(request);
    }

    // Release Stock
    @PostMapping("/release")
    public InventoryResponse releaseStock(
            @Valid @RequestBody ReleaseRequest request
    ) {
        return inventoryService.releaseStock(request);
    }

    // Complete Reservation and Deduct Stock
    @PostMapping("/complete")
    public InventoryResponse completeReservation(
            @Valid @RequestBody ReleaseRequest request
    ) {
        return inventoryService.completeReservation(request);
    }
}
