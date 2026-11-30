package com.ec.ecommerceordermanagement.order.service;

import com.ec.ecommerceordermanagement.cart.dto.CartItemResponse;
import com.ec.ecommerceordermanagement.cart.dto.CartResponse;
import com.ec.ecommerceordermanagement.cart.service.CartService;
import com.ec.ecommerceordermanagement.common.exception.ResourceNotFoundException;
import com.ec.ecommerceordermanagement.order.dto.OrderResponse;
import com.ec.ecommerceordermanagement.order.entity.Order;
import com.ec.ecommerceordermanagement.order.entity.OrderItem;
import com.ec.ecommerceordermanagement.order.entity.OrderStatus;
import com.ec.ecommerceordermanagement.order.mapper.OrderMapper;
import com.ec.ecommerceordermanagement.order.repository.OrderRepository;
import com.ec.ecommerceordermanagement.product.entity.Product;
import com.ec.ecommerceordermanagement.product.service.InventoryService;
import com.ec.ecommerceordermanagement.product.service.ProductService;
import com.ec.ecommerceordermanagement.user.entity.User;
import com.ec.ecommerceordermanagement.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

/**
 * Provides the business logic for the order related operations
 */
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService{

    private final OrderRepository orderRepository;
    private final OrderMapper orderMapper;
    private final ProductService productService;
    private final CartService cartService;
    private final InventoryService inventoryService;
    private final UserRepository userRepository;

    /**
     * Places an order using the user's existing cart
     *
     * @param userId unique identifier of the user
     * @return the newly created order response
     */
    @Transactional
    @Override
    public OrderResponse placeOrder(Long userId) {

        // Retrieve the user's cart
        CartResponse cart = cartService.getCart(userId);

        if (cart.getItems().isEmpty()) {
            throw new IllegalArgumentException(
                    "Cannot place an order with an empty cart"
            );
        }

        // Retrieve user entity
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User not found with id: " + userId
                ));

        // Build the Order for the retrieved entity
        Order order = Order.builder()
                .user(user)
                .status(OrderStatus.PLACED)
                .totalAmount(BigDecimal.ZERO)
                .build();

        Map<Long,Product> productMap = new HashMap<>();

        // Check the available stock for all the items
        List<String> stockErrorMessages = new ArrayList<>();
        for (CartItemResponse cartItem : cart.getItems()) {
            // Retrieve the products and save in the hash map to retrieve later using product id
            Product product = productService.getProductEntityById(cartItem.getProductId());
            productMap.put(product.getId(), product);

            if (!inventoryService.hasSufficientStock(product.getId(),cartItem.getQuantity())) {
                stockErrorMessages.add("Insufficient Stock for the product: " + product.getName());
            }
        }
        if (!stockErrorMessages.isEmpty()) {
            String stockErrorMessage = String.join(", ", stockErrorMessages);
            throw new IllegalArgumentException(stockErrorMessage);
        }

        // Variable to calculate the total amount for the cart
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (CartItemResponse cartItem : cart.getItems()) {

            // Construct the OrderItem object for every cart item and
            OrderItem orderItem = OrderItem.builder()
                    .order(order)
                    .product(productMap.get(cartItem.getProductId()))
                    .productName(cartItem.getProductName())
                    .unitPrice(cartItem.getProductPrice())
                    .quantity(cartItem.getQuantity())
                    .subtotal(cartItem.getSubtotal())
                    .build();

            // Add the order item to the order items list and add the subtotal to the total amount
            order.getOrderItems().add(orderItem);
            totalAmount = totalAmount.add(orderItem.getSubtotal());
        }

        // Set the total amount for the order object
        order.setTotalAmount(totalAmount);

        // Save the order to the database
        Order savedOrder = orderRepository.save(order);

        // Move the inventory to the reserved quantity
        for (OrderItem orderItem : order.getOrderItems()) {
            inventoryService.moveToReserveQuantity(orderItem.getProduct().getId(), orderItem.getQuantity());
        }

        // Clear the user's cart
        cartService.clearCart(userId);

        return orderMapper.toOrderResponse(savedOrder);
    }

    /**
     * Retrieves a specific order belonging to the user
     *
     * @param userId unique identifier of the user
     * @param orderId unique identifier of the order
     * @return the requested order response
     */
    @Transactional(readOnly = true)
    @Override
    public OrderResponse getOrderById(Long userId, Long orderId) {

        // Retrieve the order from the order repository
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Order not found with the id: " + orderId
                ));

        // Verify that the order belongs to the same user
        if (!Objects.equals(order.getUser().getId(), userId))
            throw new ResourceNotFoundException("Order not found with the id: " + orderId);

        return orderMapper.toOrderResponse(order);
    }

    /**
     * Retrieves all orders placed by a user
     *
     * @param userId unique identifier of the customer
     * @return the customer's order history
     */
    @Transactional(readOnly = true)
    @Override
    public List<OrderResponse> getOrdersByUserId(Long userId) {

        // Validate if the user exists
        userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User not found with the id: " + userId
                ));

        // Retrieve the list of order from the repository
        List<Order> orders = orderRepository.findByUserId(userId);

        // Convert to the list of order response and return
        return orders.stream()
                .map(orderMapper :: toOrderResponse)
                .toList();
    }

    /**
     * Cancels an eligible order belonging to the user
     *
     * @param userId unique identifier of the user
     * @param orderId unique identifier of the order
     * @return the updated order response
     */
    @Transactional
    @Override
    public OrderResponse cancelOrder(Long userId, Long orderId) {

        // Retrieve the order using order id
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Order not found with the id: " + orderId
                ));

        // Verify that the order belongs to the same user
        if (!Objects.equals(order.getUser().getId(), userId))
            throw new ResourceNotFoundException("Order not found with the id: " + orderId);

        // Check the current status of the order
        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new IllegalArgumentException("The order has been cancelled already");
        } else if (order.getStatus() == OrderStatus.CONFIRMED) {
            throw new IllegalArgumentException("The order is confirmed and cannot be cancelled");
        }

        // Restore the inventory from reserved quantity to available quantity
        for (OrderItem orderItem : order.getOrderItems()) {
            inventoryService.restoreReservedQuantity(
                    orderItem.getProduct().getId(),
                    orderItem.getQuantity()
            );
        }

        // Change the order status to CANCELLED
        order.setStatus(OrderStatus.CANCELLED);

        orderRepository.save(order);

        return orderMapper.toOrderResponse(order);
    }
}
