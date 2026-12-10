
package com.luxeretail.orderservice.service;

import com.luxeretail.orderservice.client.InventoryClient;
import com.luxeretail.orderservice.client.ProductClient;

import com.luxeretail.orderservice.dto.*;
import com.luxeretail.orderservice.entity.Order;
import com.luxeretail.orderservice.enums.OrderStatus;
import com.luxeretail.orderservice.exception.ResourceNotFoundException;
import com.luxeretail.orderservice.repository.OrderRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.ResourceAccessException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductClient productClient;
    private final InventoryClient inventoryClient;

    public OrderService(
            OrderRepository orderRepository,
            ProductClient productClient,
            InventoryClient inventoryClient
    ) {
        this.orderRepository = orderRepository;
        this.productClient = productClient;
        this.inventoryClient = inventoryClient;
    }

    // Create Order
    public OrderResponse createOrder(OrderRequest request) {

        // 1. Get Product Details
        ProductResponse product;

        try {
            product = productClient.getProduct(request.productId());

        } catch (RestClientResponseException exception) {

            if (exception.getStatusCode().value() == 404) {
                throw new ResourceNotFoundException(
                        "Product not found with ID: " + request.productId()
                );
            }

            throw new IllegalStateException(
                    "Product Service returned an error"
            );

        } catch (ResourceAccessException exception) {

            throw new IllegalStateException(
                    "Product Service is unavailable"
            );
        }

        if (product == null) {
            throw new IllegalStateException(
                    "Invalid response from Product Service"
            );
        }

        // 2. Check Product Status
        if (!"ACTIVE".equals(product.status())) {
            throw new IllegalArgumentException(
                    "Product is not available for ordering"
            );
        }

        // 3. Check Flash Sale and Select Price
        boolean flashSaleActive = isFlashSaleActive(product);

        BigDecimal selectedPrice = flashSaleActive
                ? product.flashSalePrice()
                : product.price();

        // 4. Create Order
        Order order = new Order();

        order.setCustomerId(request.customerId());
        order.setProductId(request.productId());
        order.setQuantity(request.quantity());
        order.setUnitPrice(selectedPrice);

        order.setTotalAmount(
                selectedPrice.multiply(
                        BigDecimal.valueOf(request.quantity())
                )
        );

        order.setFlashSale(flashSaleActive);
        order.setStatus(OrderStatus.CREATED);

        // Save first to generate Order ID
        Order savedOrder = orderRepository.save(order);

        // 5. Reserve Inventory
        InventoryRequest inventoryRequest = new InventoryRequest(
                savedOrder.getId(),
                savedOrder.getProductId(),
                savedOrder.getQuantity()
        );

        try {

            inventoryClient.reserveStock(inventoryRequest);

        } catch (RestClientResponseException exception) {

            savedOrder.setStatus(OrderStatus.FAILED);
            orderRepository.save(savedOrder);

            if (exception.getStatusCode().value() == 404) {
                throw new ResourceNotFoundException(
                        "Inventory not found for product ID: "
                                + request.productId()
                );
            }

            throw new IllegalArgumentException(
                    "Stock reservation failed: " + exception.getStatusText()
            );

        } catch (ResourceAccessException exception) {

            savedOrder.setStatus(OrderStatus.FAILED);
            orderRepository.save(savedOrder);

            throw new IllegalStateException(
                    "Inventory Service is unavailable"
            );
        }

        // 6. Return Created Order
        return mapToResponse(savedOrder);
    }

    // Get All Orders
    @Transactional(readOnly = true)
    public List<OrderResponse> getAllOrders() {

        return orderRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Get Order By ID
    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long id) {

        Order order = findOrder(id);

        return mapToResponse(order);
    }

    // Get Orders By Customer ID
    @Transactional(readOnly = true)
    public List<OrderResponse> getOrdersByCustomerId(Long customerId) {

        return orderRepository.findByCustomerId(customerId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Confirm Order
    public OrderResponse confirmOrder(Long id) {

        Order order = findOrder(id);

        if (order.getStatus() != OrderStatus.CREATED) {
            throw new IllegalArgumentException(
                    "Only CREATED orders can be confirmed"
            );
        }

        InventoryRequest inventoryRequest = new InventoryRequest(
                order.getId(),
                order.getProductId(),
                order.getQuantity()
        );

        try {

            // Deduct reserved stock
            inventoryClient.completeReservation(inventoryRequest);

        } catch (RestClientResponseException exception) {

            throw new IllegalArgumentException(
                    "Order confirmation failed: " + exception.getStatusText()
            );

        } catch (ResourceAccessException exception) {

            throw new IllegalStateException(
                    "Inventory Service is unavailable"
            );
        }

        order.setStatus(OrderStatus.CONFIRMED);

        Order updatedOrder = orderRepository.save(order);

        return mapToResponse(updatedOrder);
    }

    // Fail Order and Release Stock
    public OrderResponse failOrder(Long id) {

        Order order = findOrder(id);

        if (order.getStatus() != OrderStatus.CREATED) {
            throw new IllegalArgumentException(
                    "Only CREATED orders can be failed"
            );
        }

        InventoryRequest inventoryRequest = new InventoryRequest(
                order.getId(),
                order.getProductId(),
                order.getQuantity()
        );

        try {

            // Release reserved stock
            inventoryClient.releaseStock(inventoryRequest);

        } catch (RestClientResponseException exception) {

            throw new IllegalArgumentException(
                    "Stock release failed: " + exception.getStatusText()
            );

        } catch (ResourceAccessException exception) {

            throw new IllegalStateException(
                    "Inventory Service is unavailable"
            );
        }

        order.setStatus(OrderStatus.FAILED);

        Order updatedOrder = orderRepository.save(order);

        return mapToResponse(updatedOrder);
    }

    // Check Whether Flash Sale Is Currently Active
    private boolean isFlashSaleActive(ProductResponse product) {

        if (!product.isFlashSale()) {
            return false;
        }

        if (product.flashSalePrice() == null ||
                product.saleStartTime() == null ||
                product.saleEndTime() == null) {
            return false;
        }

        LocalDateTime now = LocalDateTime.now();

        return !now.isBefore(product.saleStartTime())
                && !now.isAfter(product.saleEndTime());
    }

    // Find Order
    private Order findOrder(Long id) {

        return orderRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Order not found with ID: " + id
                        )
                );
    }

    // Convert Entity to Response
    private OrderResponse mapToResponse(Order order) {

        return new OrderResponse(
                order.getId(),
                order.getCustomerId(),
                order.getProductId(),
                order.getQuantity(),
                order.getUnitPrice(),
                order.getTotalAmount(),
                order.isFlashSale(),
                order.getStatus(),
                order.getCreatedAt(),
                order.getUpdatedAt()
        );
    }
}
