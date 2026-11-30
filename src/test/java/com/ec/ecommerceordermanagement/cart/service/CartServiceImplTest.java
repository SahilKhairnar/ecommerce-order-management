package com.ec.ecommerceordermanagement.cart.service;

import com.ec.ecommerceordermanagement.cart.dto.CartResponse;
import com.ec.ecommerceordermanagement.cart.entity.Cart;
import com.ec.ecommerceordermanagement.cart.entity.CartItem;
import com.ec.ecommerceordermanagement.cart.mapper.CartMapper;
import com.ec.ecommerceordermanagement.cart.repository.CartItemRepository;
import com.ec.ecommerceordermanagement.cart.repository.CartRepository;
import com.ec.ecommerceordermanagement.common.exception.ResourceNotFoundException;
import com.ec.ecommerceordermanagement.product.entity.Product;
import com.ec.ecommerceordermanagement.product.service.InventoryService;
import com.ec.ecommerceordermanagement.product.service.ProductService;
import com.ec.ecommerceordermanagement.user.entity.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CartServiceImplTest {

    @Mock
    private CartRepository cartRepository;

    @Mock
    private CartItemRepository cartItemRepository;

    @Mock
    private ProductService productService;

    @Mock
    private InventoryService inventoryService;

    @Mock
    private CartMapper cartMapper;

    @InjectMocks
    private CartServiceImpl cartServiceImpl;

    /**
     * Tests that the cart is built for the provided user
     */
    @Test
    void createCart_shouldSaveCart_whenUserIsProvided() {

        User user = User.builder()
                .id(1L)
                .build();

        cartServiceImpl.createCart(user);

        verify(cartRepository).save(argThat(
                cart -> cart.getUser().equals(user)
        ));
    }

    /**
     * Tests that the user's cart is successfully retrieved when it exists
     */
    @Test
    void getCart_shouldReturnCart_whenCartExists() {

        Long userId = 1L;

        Cart cart = Cart.builder()
                .id(1L)
                .build();

        CartResponse expectedResponse = CartResponse.builder()
                .id(1L)
                .userId(userId)
                .build();

        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));
        when(cartMapper.toCartResponse(cart)).thenReturn(expectedResponse);

        CartResponse response = cartServiceImpl.getCart(userId);

        assertEquals(expectedResponse, response);

        verify(cartRepository).findByUserId(userId);
        verify(cartMapper).toCartResponse(cart);
    }

    /**
     * Tests that retrieving a cart throws ResourceNotFoundException when no cart exists for the user
     */
    @Test
    void getCart_shouldThrowException_whenCartDoesNotExist() {

        Long userId = 1L;

        when(cartRepository.findByUserId(userId)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> cartServiceImpl.getCart(userId)
        );

        assertEquals("Cart not found for the user id: " + userId, exception.getMessage());

        verify(cartRepository).findByUserId(userId);
        verifyNoInteractions(cartMapper);
    }

    /**
     * Tests that a new product is successfully added to an empty cart when sufficient stock is available
     */
    @Test
    void addItem_shouldAddNewItem_whenProductIsNotInCart() {

        Long userId = 1L;
        Long productId = 5L;
        Integer quantity = 2;

        Cart cart = Cart.builder()
                .id(1L)
                .items(new ArrayList<>())
                .build();

        Product product = Product.builder()
                .id(productId)
                .build();

        CartResponse expectedResponse = CartResponse.builder()
                .id(1L)
                .userId(userId)
                .build();

        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));
        when(productService.getProductEntityById(productId)).thenReturn(product);
        when(cartItemRepository.findByCartIdAndProductId(cart.getId(), productId))
                .thenReturn(Optional.empty());
        when(inventoryService.hasSufficientStock(productId, quantity)).thenReturn(true);
        when(cartMapper.toCartResponse(cart)).thenReturn(expectedResponse);

        CartResponse response = cartServiceImpl.addItem(userId, productId, quantity);

        assertEquals(expectedResponse, response);
        assertEquals(1, cart.getItems().size());

        CartItem savedItem = cart.getItems().get(0);
        assertEquals(cart, savedItem.getCart());
        assertEquals(product, savedItem.getProduct());
        assertEquals(quantity, savedItem.getQuantity());

        verify(cartItemRepository).save(savedItem);
        verify(inventoryService).hasSufficientStock(productId, quantity);
    }

    /**
     * Tests that adding an existing product increases its quantity instead of creating a new cart item.
     */
    @Test
    void addItem_shouldIncreaseQuantity_whenProductAlreadyExistsInCart() {

        Long userId = 1L;
        Long productId = 5L;
        Integer quantity = 2;

        Cart cart = Cart.builder()
                .id(1L)
                .items(new ArrayList<>())
                .build();

        Product product = Product.builder()
                .id(productId)
                .build();

        CartItem existingItem = CartItem.builder()
                .cart(cart)
                .product(product)
                .quantity(3)
                .build();

        cart.getItems().add(existingItem);

        CartResponse expectedResponse = CartResponse.builder()
                .id(1L)
                .userId(userId)
                .build();

        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));
        when(productService.getProductEntityById(productId)).thenReturn(product);
        when(cartItemRepository.findByCartIdAndProductId(cart.getId(), productId))
                .thenReturn(Optional.of(existingItem));
        when(inventoryService.hasSufficientStock(productId, 5)).thenReturn(true);
        when(cartMapper.toCartResponse(cart)).thenReturn(expectedResponse);

        CartResponse response = cartServiceImpl.addItem(userId, productId, quantity);

        assertEquals(expectedResponse, response);
        assertEquals(5, existingItem.getQuantity());
        assertEquals(1, cart.getItems().size());

        verify(cartItemRepository).save(existingItem);
        verify(inventoryService).hasSufficientStock(productId, 5);
    }

    /**
     * Tests that adding a product throws an exception when sufficient inventory is unavailable
     */
    @Test
    void addItem_shouldThrowException_whenStockIsInsufficient() {

        Long userId = 1L;
        Long productId = 5L;
        Integer quantity = 5;

        Cart cart = Cart.builder()
                .id(1L)
                .items(new ArrayList<>())
                .build();

        Product product = Product.builder()
                .id(productId)
                .build();

        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));
        when(productService.getProductEntityById(productId)).thenReturn(product);
        when(cartItemRepository.findByCartIdAndProductId(cart.getId(), productId))
                .thenReturn(Optional.empty());
        when(inventoryService.hasSufficientStock(productId, quantity)).thenReturn(false);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> cartServiceImpl.addItem(userId, productId, quantity)
        );

        assertEquals("Insufficient stock", exception.getMessage());

        verify(cartItemRepository, never()).save(any(CartItem.class));
        verify(cartMapper, never()).toCartResponse(any(Cart.class));
    }

    /**
     * Tests that adding a product throws an exception when the requested quantity is null, zero, or negative.
     */
    @ParameterizedTest
    @NullSource
    @ValueSource(ints = {0, -1})
    void addItem_shouldThrowException_whenQuantityIsInvalid(Integer quantity) {

        Long userId = 1L;
        Long productId = 5L;

        Cart cart = Cart.builder()
                .id(1L)
                .items(new ArrayList<>())
                .build();

        Product product = Product.builder()
                .id(productId)
                .build();

        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));
        when(productService.getProductEntityById(productId)).thenReturn(product);
        when(cartItemRepository.findByCartIdAndProductId(cart.getId(), productId))
                .thenReturn(Optional.empty());

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> cartServiceImpl.addItem(userId, productId, quantity)
        );

        assertEquals("Quantity must be greater than zero", exception.getMessage());

        verifyNoInteractions(inventoryService, cartMapper);
        verify(cartItemRepository, never()).save(any(CartItem.class));
    }

    /**
     * Tests that an existing cart item's quantity is successfully updated when sufficient stock is available.
     */
    @Test
    void updateItemQuantity_shouldUpdateQuantity_whenItemExists() {

        Long userId = 1L;
        Long productId = 5L;
        Integer newQuantity = 4;

        Cart cart = Cart.builder()
                .id(1L)
                .items(new ArrayList<>())
                .build();

        Product product = Product.builder()
                .id(productId)
                .build();

        CartItem cartItem = CartItem.builder()
                .cart(cart)
                .product(product)
                .quantity(2)
                .build();

        cart.getItems().add(cartItem);

        CartResponse expectedResponse = CartResponse.builder()
                .id(1L)
                .userId(userId)
                .build();

        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByCartIdAndProductId(cart.getId(), productId))
                .thenReturn(Optional.of(cartItem));
        when(inventoryService.hasSufficientStock(productId, newQuantity)).thenReturn(true);
        when(cartMapper.toCartResponse(cart)).thenReturn(expectedResponse);

        CartResponse response = cartServiceImpl.updateItemQuantity(userId, productId, newQuantity);

        assertEquals(expectedResponse, response);
        assertEquals(newQuantity, cartItem.getQuantity());

        verify(cartItemRepository).save(cartItem);
        verify(inventoryService).hasSufficientStock(productId, newQuantity);
    }

    /**
     * Tests that updating a cart item's quantity throws an exception when sufficient inventory is unavailable.
     */
    @Test
    void updateItemQuantity_shouldThrowException_whenStockIsInsufficient() {

        Long userId = 1L;
        Long productId = 5L;
        Integer newQuantity = 10;

        Cart cart = Cart.builder()
                .id(1L)
                .items(new ArrayList<>())
                .build();

        CartItem cartItem = CartItem.builder()
                .cart(cart)
                .quantity(2)
                .build();

        cart.getItems().add(cartItem);

        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByCartIdAndProductId(cart.getId(), productId))
                .thenReturn(Optional.of(cartItem));
        when(inventoryService.hasSufficientStock(productId, newQuantity)).thenReturn(false);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> cartServiceImpl.updateItemQuantity(userId, productId, newQuantity)
        );

        assertEquals("Insufficient stock", exception.getMessage());
        assertEquals(2, cartItem.getQuantity());

        verify(cartItemRepository, never()).save(any(CartItem.class));
        verify(cartMapper, never()).toCartResponse(any(Cart.class));
    }

    /**
     * Tests that updating a cart item's quantity throws an exception when the requested quantity is null, zero, or negative.
     */
    @ParameterizedTest
    @NullSource
    @ValueSource(ints = {0, -1})
    void updateItemQuantity_shouldThrowException_whenQuantityIsInvalid(Integer quantity) {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> cartServiceImpl.updateItemQuantity(1L, 5L, quantity)
        );

        assertEquals("Quantity must be greater than zero", exception.getMessage());

        verifyNoInteractions(
                cartRepository,
                cartItemRepository,
                inventoryService,
                cartMapper
        );
    }

    /**
     * Tests that an existing cart item is successfully removed from the user's cart.
     */
    @Test
    void removeItem_shouldRemoveItem_whenItemExists() {

        Long userId = 1L;
        Long productId = 5L;

        Cart cart = Cart.builder()
                .id(1L)
                .items(new ArrayList<>())
                .build();

        CartItem cartItem = CartItem.builder()
                .cart(cart)
                .quantity(2)
                .build();

        cart.getItems().add(cartItem);

        CartResponse expectedResponse = CartResponse.builder()
                .id(1L)
                .userId(userId)
                .build();

        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByCartIdAndProductId(cart.getId(), productId))
                .thenReturn(Optional.of(cartItem));
        when(cartMapper.toCartResponse(cart)).thenReturn(expectedResponse);

        CartResponse response = cartServiceImpl.removeItem(userId, productId);

        assertEquals(expectedResponse, response);
        assertTrue(cart.getItems().isEmpty());

        verify(cartItemRepository).delete(cartItem);
        verify(cartMapper).toCartResponse(cart);
    }

    /**
     * Tests that all items are successfully removed from the user's cart
     */
    @Test
    void clearCart_shouldRemoveAllItems_whenCartContainsItems() {

        Long userId = 1L;

        Cart cart = Cart.builder()
                .id(1L)
                .items(new ArrayList<>())
                .build();

        CartItem item1 = CartItem.builder().cart(cart).quantity(2).build();
        CartItem item2 = CartItem.builder().cart(cart).quantity(3).build();

        cart.getItems().addAll(List.of(item1, item2));

        CartResponse expectedResponse = CartResponse.builder()
                .id(1L)
                .userId(userId)
                .build();

        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));
        when(cartMapper.toCartResponse(cart)).thenReturn(expectedResponse);

        CartResponse response = cartServiceImpl.clearCart(userId);

        assertEquals(expectedResponse, response);
        assertTrue(cart.getItems().isEmpty());

        verify(cartItemRepository).deleteAll(anyList());
        verify(cartMapper).toCartResponse(cart);
    }
}
