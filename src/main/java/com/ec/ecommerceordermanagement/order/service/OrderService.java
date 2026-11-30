package com.ec.ecommerceordermanagement.order.service;

import com.ec.ecommerceordermanagement.order.dto.OrderResponse;

import java.util.List;

/**
 * Defines business operations for the order
 */
public interface OrderService {

    /**
     * Places an order using the user's existing cart
     *
     * @param userId unique identifier of the user
     * @return the newly created order response
     */
    OrderResponse placeOrder(Long userId);

    /**
     * Retrieves a specific order belonging to the customer
     *
     * @param userId unique identifier of the customer
     * @param orderId unique identifier of the order
     * @return the requested order response
     */
    OrderResponse getOrderById(Long userId, Long orderId);

    /**
     * Retrieves all orders placed by a user
     *
     * @param userId unique identifier of the customer
     * @return the customer's order history
     */
    List<OrderResponse> getOrdersByUserId(Long userId);

    /**
     * Cancels an eligible order belonging to the user
     *
     * @param userId unique identifier of the user
     * @param orderId unique identifier of the order
     * @return the updated order response
     */
    OrderResponse cancelOrder(Long userId, Long orderId);
}
