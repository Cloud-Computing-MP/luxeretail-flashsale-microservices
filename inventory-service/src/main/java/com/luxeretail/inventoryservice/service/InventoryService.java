
package com.luxeretail.inventoryservice.service;

import com.luxeretail.inventoryservice.dto.*;
import com.luxeretail.inventoryservice.entity.Inventory;
import com.luxeretail.inventoryservice.entity.StockReservation;
import com.luxeretail.inventoryservice.enums.ReservationStatus;
import com.luxeretail.inventoryservice.exception.ResourceNotFoundException;
import com.luxeretail.inventoryservice.repository.InventoryRepository;
import com.luxeretail.inventoryservice.repository.StockReservationRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class InventoryService {

    private final InventoryRepository inventoryRepository;
    private final StockReservationRepository reservationRepository;

    public InventoryService(
            InventoryRepository inventoryRepository,
            StockReservationRepository reservationRepository
    ) {
        this.inventoryRepository = inventoryRepository;
        this.reservationRepository = reservationRepository;
    }

    // Create Inventory
    public InventoryResponse createInventory(InventoryRequest request) {

        if (inventoryRepository.findByProductId(request.productId()).isPresent()) {
            throw new IllegalArgumentException(
                    "Inventory already exists for this product"
            );
        }

        Inventory inventory = new Inventory();

        inventory.setProductId(request.productId());
        inventory.setTotalQuantity(request.totalQuantity());
        inventory.setReservedQuantity(0);

        Inventory savedInventory = inventoryRepository.save(inventory);

        return mapToResponse(savedInventory);
    }

    // Get All Inventory
    @Transactional(readOnly = true)
    public List<InventoryResponse> getAllInventory() {

        return inventoryRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Get Inventory By Product ID
    @Transactional(readOnly = true)
    public InventoryResponse getInventoryByProductId(Long productId) {

        Inventory inventory = findInventory(productId);

        return mapToResponse(inventory);
    }

    // Update Total Stock Quantity
    public InventoryResponse updateInventory(
            Long productId,
            InventoryRequest request
    ) {

        if (!productId.equals(request.productId())) {
            throw new IllegalArgumentException(
                    "Product ID in URL and request body must match"
            );
        }

        Inventory inventory = findInventoryForUpdate(productId);

        if (request.totalQuantity() < inventory.getReservedQuantity()) {
            throw new IllegalArgumentException(
                    "Total quantity cannot be less than reserved quantity"
            );
        }

        inventory.setTotalQuantity(request.totalQuantity());

        Inventory updatedInventory = inventoryRepository.save(inventory);

        return mapToResponse(updatedInventory);
    }

    // Reserve Stock
    public InventoryResponse reserveStock(ReserveRequest request) {

        Inventory inventory = findInventoryForUpdate(request.productId());

        var existingReservation =
                reservationRepository.findByOrderIdAndProductId(
                        request.orderId(),
                        request.productId()
                );

        if (existingReservation.isPresent()) {
            throw new IllegalArgumentException(
                    "Reservation already exists for this order and product"
            );
        }

        int availableQuantity =
                inventory.getTotalQuantity() - inventory.getReservedQuantity();

        if (availableQuantity < request.quantity()) {
            throw new IllegalArgumentException(
                    "Insufficient stock. Available quantity: " + availableQuantity
            );
        }

        inventory.setReservedQuantity(
                inventory.getReservedQuantity() + request.quantity()
        );

        StockReservation reservation = new StockReservation();

        reservation.setOrderId(request.orderId());
        reservation.setProductId(request.productId());
        reservation.setQuantity(request.quantity());
        reservation.setStatus(ReservationStatus.RESERVED);

        inventoryRepository.save(inventory);
        reservationRepository.save(reservation);

        return mapToResponse(inventory);
    }

    // Release Reserved Stock
    public InventoryResponse releaseStock(ReleaseRequest request) {

        Inventory inventory = findInventoryForUpdate(request.productId());

        StockReservation reservation =
                findReservation(request.orderId(), request.productId());

        if (reservation.getStatus() != ReservationStatus.RESERVED) {
            throw new IllegalArgumentException(
                    "Only reserved stock can be released"
            );
        }

        inventory.setReservedQuantity(
                inventory.getReservedQuantity() - reservation.getQuantity()
        );

        reservation.setStatus(ReservationStatus.RELEASED);

        inventoryRepository.save(inventory);
        reservationRepository.save(reservation);

        return mapToResponse(inventory);
    }

    // Complete Order and Deduct Stock
    public InventoryResponse completeReservation(ReleaseRequest request) {

        Inventory inventory = findInventoryForUpdate(request.productId());

        StockReservation reservation =
                findReservation(request.orderId(), request.productId());

        if (reservation.getStatus() != ReservationStatus.RESERVED) {
            throw new IllegalArgumentException(
                    "Only reserved stock can be completed"
            );
        }

        inventory.setTotalQuantity(
                inventory.getTotalQuantity() - reservation.getQuantity()
        );

        inventory.setReservedQuantity(
                inventory.getReservedQuantity() - reservation.getQuantity()
        );

        reservation.setStatus(ReservationStatus.COMPLETED);

        inventoryRepository.save(inventory);
        reservationRepository.save(reservation);

        return mapToResponse(inventory);
    }

    // Find Inventory
    private Inventory findInventory(Long productId) {

        return inventoryRepository.findByProductId(productId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Inventory not found for product ID: " + productId
                        )
                );
    }

    // Find Inventory With Database Lock
    private Inventory findInventoryForUpdate(Long productId) {

        return inventoryRepository.findByProductIdForUpdate(productId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Inventory not found for product ID: " + productId
                        )
                );
    }

    // Find Reservation
    private StockReservation findReservation(
            Long orderId,
            Long productId
    ) {

        return reservationRepository
                .findByOrderIdAndProductId(orderId, productId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Reservation not found for order ID: " + orderId
                        )
                );
    }

    // Convert Entity to Response
    private InventoryResponse mapToResponse(Inventory inventory) {

        int availableQuantity =
                inventory.getTotalQuantity() - inventory.getReservedQuantity();

        return new InventoryResponse(
                inventory.getId(),
                inventory.getProductId(),
                inventory.getTotalQuantity(),
                inventory.getReservedQuantity(),
                availableQuantity,
                inventory.getCreatedAt(),
                inventory.getUpdatedAt()
        );
    }
}
