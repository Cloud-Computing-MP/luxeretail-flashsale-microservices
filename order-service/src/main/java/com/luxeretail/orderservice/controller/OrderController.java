
package com.luxeretail.orderservice.controller;

import com.luxeretail.orderservice.dto.OrderRequest;
import com.luxeretail.orderservice.dto.OrderResponse;
import com.luxeretail.orderservice.service.OrderService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    // Create Order
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse createOrder(
            @Valid @RequestBody OrderRequest request
    ) {
        return orderService.createOrder(request);
    }

    // Get All Orders
    @GetMapping
    public List<OrderResponse> getAllOrders() {
        return orderService.getAllOrders();
    }

    // Get Order By ID
    @GetMapping("/{id}")
    public OrderResponse getOrderById(
            @PathVariable Long id
    ) {
        return orderService.getOrderById(id);
    }

    // Get Orders By Customer ID
    @GetMapping("/customer/{customerId}")
    public List<OrderResponse> getOrdersByCustomerId(
            @PathVariable Long customerId
    ) {
        return orderService.getOrdersByCustomerId(customerId);
    }

    // Confirm Order
    @PostMapping("/{id}/confirm")
    public OrderResponse confirmOrder(
            @PathVariable Long id
    ) {
        return orderService.confirmOrder(id);
    }

    // Fail Order
    @PostMapping("/{id}/fail")
    public OrderResponse failOrder(
            @PathVariable Long id
    ) {
        return orderService.failOrder(id);
    }
}
