package com.ec.ecommerceordermanagement.order.controller;

import com.ec.ecommerceordermanagement.order.dto.OrderResponse;
import com.ec.ecommerceordermanagement.order.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST controller responsible for handling product-related HTTP requests
 */
@RestController
@RequestMapping("/api/users/{userId}/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    /**
     * Places the order for the user
     *
     * @param userId unique identifier of the user
     * @return response containing the created order with HTTP status 201
     */
    @PostMapping
    public ResponseEntity<OrderResponse> placeOrder(@PathVariable Long userId) {
        OrderResponse response = orderService.placeOrder(userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * To retrieve a specific order belonging to the user
     *
     * @param userId unique identifier for the user
     * @param orderId unique identifier for the order
     * @return the retrieved order details
     */
    @GetMapping("/{orderId}")
    public ResponseEntity<OrderResponse> getOrder(
            @PathVariable Long userId, @PathVariable Long orderId) {

        OrderResponse response = orderService.getOrderById(userId, orderId);
        return ResponseEntity.ok(response);
    }

    /**
     * To retrieve all the orders belonging to the user
     *
     * @param userId unique identifier for the user
     * @return the retrieved orders list
     */
    @GetMapping
    public ResponseEntity<List<OrderResponse>> getAllOrders(@PathVariable Long userId) {
        List<OrderResponse> response = orderService.getOrdersByUserId(userId);
        return ResponseEntity.ok(response);
    }

    /**
     * To cancel an eligible order belonging to the user
     *
     * @param userId unique identifier for the user
     * @param orderId unique identifier for the order
     * @return the updated order details
     */
    @PutMapping("/{orderId}/cancel")
    public ResponseEntity<OrderResponse> cancelOrder(
            @PathVariable Long userId, @PathVariable Long orderId) {
        OrderResponse response = orderService.cancelOrder(userId, orderId);
        return ResponseEntity.ok(response);
    }
}
