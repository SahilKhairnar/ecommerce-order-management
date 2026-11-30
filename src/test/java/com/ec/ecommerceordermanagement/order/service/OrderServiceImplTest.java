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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class OrderServiceImplTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private CartService cartService;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ProductService productService;

    @Mock
    private InventoryService inventoryService;

    @Mock
    private OrderMapper orderMapper;

    @InjectMocks
    private OrderServiceImpl orderServiceImpl;

    /**
     * Tests that placing an order throws an exception when the user's cart is empty.
     */
    @Test
    void placeOrder_shouldThrowException_whenCartIsEmpty() {

        Long userId = 1L;

        CartResponse cartResponse = CartResponse.builder()
                .id(1L)
                .userId(userId)
                .items(new ArrayList<>())
                .build();

        when(cartService.getCart(userId)).thenReturn(cartResponse);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> orderServiceImpl.placeOrder(userId)
        );

        assertEquals("Cannot place an order with an empty cart", exception.getMessage());

        verify(cartService).getCart(userId);
        verifyNoInteractions(
                userRepository,
                orderRepository,
                productService,
                inventoryService,
                orderMapper
        );
    }

    /**
     * Tests that placing an order throws ResourceNotFoundException when the user does not exist.
     */
    @Test
    void placeOrder_shouldThrowException_whenUserDoesNotExist() {

        Long userId = 1L;

        CartItemResponse cartItem = CartItemResponse.builder()
                .productId(5L)
                .quantity(2)
                .build();

        CartResponse cartResponse = CartResponse.builder()
                .id(1L)
                .userId(userId)
                .items(List.of(cartItem))
                .build();

        when(cartService.getCart(userId)).thenReturn(cartResponse);
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> orderServiceImpl.placeOrder(userId)
        );

        assertEquals("User not found with id: " + userId, exception.getMessage());

        verify(cartService).getCart(userId);
        verify(userRepository).findById(userId);
        verifyNoInteractions(orderRepository, productService, inventoryService, orderMapper);
    }

    /**
     * Tests that an order is successfully placed when the cart contains valid items.
     */
    @Test
    void placeOrder_shouldCreateOrder_whenCartContainsValidItems() {

        Long userId = 1L;
        Long productId = 5L;
        Integer quantity = 2;

        BigDecimal unitPrice = new BigDecimal("2500.00");
        BigDecimal subtotal = new BigDecimal("5000.00");

        User user = User.builder()
                .id(userId)
                .build();

        Product product = Product.builder()
                .id(productId)
                .name("Wireless Mouse")
                .build();

        CartItemResponse cartItem = CartItemResponse.builder()
                .productId(productId)
                .productName("Wireless Mouse")
                .productPrice(unitPrice)
                .quantity(quantity)
                .subtotal(subtotal)
                .build();

        CartResponse cartResponse = CartResponse.builder()
                .id(1L)
                .userId(userId)
                .items(List.of(cartItem))
                .build();

        OrderResponse expectedResponse = OrderResponse.builder()
                .id(1L)
                .totalAmount(subtotal)
                .status(OrderStatus.PLACED)
                .build();

        when(cartService.getCart(userId)).thenReturn(cartResponse);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(productService.getProductEntityById(productId)).thenReturn(product);
        when(inventoryService.hasSufficientStock(productId, quantity)).thenReturn(true);
        when(orderRepository.save(any(Order.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(orderMapper.toOrderResponse(any(Order.class))).thenReturn(expectedResponse);

        OrderResponse response = orderServiceImpl.placeOrder(userId);

        assertEquals(expectedResponse, response);

        verify(orderRepository).save(argThat(order ->
                order.getUser().equals(user)
                        && order.getStatus() == OrderStatus.PLACED
                        && order.getTotalAmount().compareTo(subtotal) == 0
                        && order.getOrderItems().size() == 1
                        && order.getOrderItems().get(0).getProductName().equals("Wireless Mouse")
                        && order.getOrderItems().get(0).getUnitPrice().compareTo(unitPrice) == 0
                        && order.getOrderItems().get(0).getQuantity().equals(quantity)
        ));

        verify(inventoryService).moveToReserveQuantity(productId, quantity);
        verify(cartService).clearCart(userId);
    }

    /**
     * Tests that placing an order throws an exception when inventory is insufficient.
     */
    @Test
    void placeOrder_shouldThrowException_whenStockIsInsufficient() {

        Long userId = 1L;
        Long productId = 5L;
        Integer quantity = 2;

        User user = User.builder()
                .id(userId)
                .build();

        Product product = Product.builder()
                .id(productId)
                .name("Wireless Mouse")
                .build();

        CartItemResponse cartItem = CartItemResponse.builder()
                .productId(productId)
                .productName("Wireless Mouse")
                .quantity(quantity)
                .build();

        CartResponse cartResponse = CartResponse.builder()
                .id(1L)
                .userId(userId)
                .items(List.of(cartItem))
                .build();

        when(cartService.getCart(userId)).thenReturn(cartResponse);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(productService.getProductEntityById(productId)).thenReturn(product);
        when(inventoryService.hasSufficientStock(productId, quantity)).thenReturn(false);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> orderServiceImpl.placeOrder(userId)
        );

        assertEquals(
                "Insufficient Stock for the product: Wireless Mouse",
                exception.getMessage()
        );

        verify(orderRepository, never()).save(any(Order.class));
        verify(inventoryService, never()).moveToReserveQuantity(anyLong(), anyInt());
        verify(cartService, never()).clearCart(userId);
    }

    /**
     * Tests that an order is successfully retrieved when it belongs to the requesting user.
     */
    @Test
    void getOrderById_shouldReturnOrder_whenOrderBelongsToUser() {

        Long userId = 1L;
        Long orderId = 10L;

        User user = User.builder()
                .id(userId)
                .build();

        Order order = Order.builder()
                .id(orderId)
                .user(user)
                .status(OrderStatus.PLACED)
                .totalAmount(new BigDecimal("5000.00"))
                .build();

        OrderResponse expectedResponse = OrderResponse.builder()
                .id(orderId)
                .status(OrderStatus.PLACED)
                .totalAmount(new BigDecimal("5000.00"))
                .build();

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));
        when(orderMapper.toOrderResponse(order)).thenReturn(expectedResponse);

        OrderResponse response = orderServiceImpl.getOrderById(userId, orderId);

        assertEquals(expectedResponse, response);

        verify(orderRepository).findById(orderId);
        verify(orderMapper).toOrderResponse(order);
    }

    /**
     * Tests that retrieving an order throws ResourceNotFoundException when the order does not exist.
     */
    @Test
    void getOrderById_shouldThrowException_whenOrderDoesNotExist() {

        Long userId = 1L;
        Long orderId = 10L;

        when(orderRepository.findById(orderId)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> orderServiceImpl.getOrderById(userId, orderId)
        );

        assertEquals("Order not found with the id: " + orderId, exception.getMessage());

        verify(orderRepository).findById(orderId);
        verifyNoInteractions(orderMapper);
    }

    /**
     * Tests that retrieving an order throws ResourceNotFoundException when it belongs to another user.
     */
    @Test
    void getOrderById_shouldThrowException_whenOrderBelongsToAnotherUser() {

        Long userId = 1L;
        Long orderId = 10L;

        User anotherUser = User.builder()
                .id(2L)
                .build();

        Order order = Order.builder()
                .id(orderId)
                .user(anotherUser)
                .build();

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> orderServiceImpl.getOrderById(userId, orderId)
        );

        assertEquals("Order not found with the id: " + orderId, exception.getMessage());

        verify(orderRepository).findById(orderId);
        verifyNoInteractions(orderMapper);
    }

    /**
     * Tests that all orders belonging to an existing user are successfully retrieved.
     */
    @Test
    void getOrdersByUserId_shouldReturnOrders_whenUserExists() {

        Long userId = 1L;

        User user = User.builder()
                .id(userId)
                .build();

        Order order1 = Order.builder()
                .id(10L)
                .user(user)
                .build();

        Order order2 = Order.builder()
                .id(11L)
                .user(user)
                .build();

        OrderResponse response1 = OrderResponse.builder()
                .id(10L)
                .status(OrderStatus.PLACED)
                .build();

        OrderResponse response2 = OrderResponse.builder()
                .id(11L)
                .status(OrderStatus.CONFIRMED)
                .build();

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(orderRepository.findByUserId(userId)).thenReturn(List.of(order1, order2));
        when(orderMapper.toOrderResponse(order1)).thenReturn(response1);
        when(orderMapper.toOrderResponse(order2)).thenReturn(response2);

        List<OrderResponse> responses = orderServiceImpl.getOrdersByUserId(userId);

        assertEquals(2, responses.size());
        assertEquals(response1, responses.get(0));
        assertEquals(response2, responses.get(1));

        verify(userRepository).findById(userId);
        verify(orderRepository).findByUserId(userId);
        verify(orderMapper).toOrderResponse(order1);
        verify(orderMapper).toOrderResponse(order2);
    }

    /**
     * Tests that retrieving order history throws ResourceNotFoundException when the user does not exist.
     */
    @Test
    void getOrdersByUserId_shouldThrowException_whenUserDoesNotExist() {

        Long userId = 1L;

        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> orderServiceImpl.getOrdersByUserId(userId)
        );

        assertEquals("User not found with the id: " + userId, exception.getMessage());

        verify(userRepository).findById(userId);
        verify(orderRepository, never()).findByUserId(userId);
        verifyNoInteractions(orderMapper);
    }

    /**
     * Tests that a PLACED order is successfully canceled and its reserved inventory is restored.
     */
    @Test
    void cancelOrder_shouldCancelOrder_whenOrderIsPlaced() {

        Long userId = 1L;
        Long orderId = 10L;
        Long productId = 5L;
        Integer quantity = 2;

        User user = User.builder()
                .id(userId)
                .build();

        Product product = Product.builder()
                .id(productId)
                .build();

        OrderItem orderItem = OrderItem.builder()
                .product(product)
                .quantity(quantity)
                .build();

        Order order = Order.builder()
                .id(orderId)
                .user(user)
                .status(OrderStatus.PLACED)
                .orderItems(new ArrayList<>(List.of(orderItem)))
                .build();

        OrderResponse expectedResponse = OrderResponse.builder()
                .id(orderId)
                .status(OrderStatus.CANCELLED)
                .build();

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));
        when(orderRepository.save(order)).thenReturn(order);
        when(orderMapper.toOrderResponse(order)).thenReturn(expectedResponse);

        OrderResponse response = orderServiceImpl.cancelOrder(userId, orderId);

        assertEquals(expectedResponse, response);
        assertEquals(OrderStatus.CANCELLED, order.getStatus());

        verify(inventoryService).restoreReservedQuantity(productId, quantity);
        verify(orderRepository).save(order);
        verify(orderMapper).toOrderResponse(order);
    }

    /**
     * Tests that cancelling an already CANCELLED order throws an IllegalArgumentException.
     */
    @Test
    void cancelOrder_shouldThrowException_whenOrderIsAlreadyCancelled() {

        Long userId = 1L;
        Long orderId = 10L;

        User user = User.builder()
                .id(userId)
                .build();

        Order order = Order.builder()
                .id(orderId)
                .user(user)
                .status(OrderStatus.CANCELLED)
                .build();

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> orderServiceImpl.cancelOrder(userId, orderId)
        );

        assertEquals("The order has been cancelled already", exception.getMessage());

        verify(inventoryService, never()).restoreReservedQuantity(anyLong(), anyInt());
        verify(orderRepository, never()).save(any(Order.class));
        verifyNoInteractions(orderMapper);
    }

    /**
     * Tests that cancelling a CONFIRMED order throws an IllegalArgumentException.
     */
    @Test
    void cancelOrder_shouldThrowException_whenOrderIsConfirmed() {

        Long userId = 1L;
        Long orderId = 10L;

        User user = User.builder()
                .id(userId)
                .build();

        Order order = Order.builder()
                .id(orderId)
                .user(user)
                .status(OrderStatus.CONFIRMED)
                .build();

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> orderServiceImpl.cancelOrder(userId, orderId)
        );

        assertEquals("The order is confirmed and cannot be cancelled", exception.getMessage());

        verify(inventoryService, never()).restoreReservedQuantity(anyLong(), anyInt());
        verify(orderRepository, never()).save(any(Order.class));
        verifyNoInteractions(orderMapper);
    }

    /**
     * Tests that cancelling a non-existent order throws a ResourceNotFoundException.
     */
    @Test
    void cancelOrder_shouldThrowException_whenOrderDoesNotExist() {

        Long userId = 1L;
        Long orderId = 10L;

        when(orderRepository.findById(orderId)).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> orderServiceImpl.cancelOrder(userId, orderId)
        );

        verify(inventoryService, never()).restoreReservedQuantity(anyLong(), anyInt());
        verify(orderRepository, never()).save(any(Order.class));
        verifyNoInteractions(orderMapper);
    }

    /**
     * Tests that cancelling another user's order throws a ResourceNotFoundException.
     */
    @Test
    void cancelOrder_shouldThrowException_whenOrderBelongsToAnotherUser() {

        Long userId = 1L;
        Long anotherUserId = 2L;
        Long orderId = 10L;

        User anotherUser = User.builder()
                .id(anotherUserId)
                .build();

        Order order = Order.builder()
                .id(orderId)
                .user(anotherUser)
                .status(OrderStatus.PLACED)
                .build();

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

        assertThrows(
                ResourceNotFoundException.class,
                () -> orderServiceImpl.cancelOrder(userId, orderId)
        );

        verify(inventoryService, never()).restoreReservedQuantity(anyLong(), anyInt());
        verify(orderRepository, never()).save(any(Order.class));
        verifyNoInteractions(orderMapper);
    }
}
