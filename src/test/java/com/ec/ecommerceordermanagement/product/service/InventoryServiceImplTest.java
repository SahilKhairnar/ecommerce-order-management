package com.ec.ecommerceordermanagement.product.service;

import com.ec.ecommerceordermanagement.common.exception.ResourceNotFoundException;
import com.ec.ecommerceordermanagement.product.dto.InventoryResponse;
import com.ec.ecommerceordermanagement.product.dto.UpdateInventoryRequest;
import com.ec.ecommerceordermanagement.product.entity.Inventory;
import com.ec.ecommerceordermanagement.product.entity.Product;
import com.ec.ecommerceordermanagement.product.mapper.InventoryMapper;
import com.ec.ecommerceordermanagement.product.repository.InventoryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class InventoryServiceImplTest {

    @Mock
    private InventoryRepository inventoryRepository;

    @Mock
    private InventoryMapper inventoryMapper;

    @InjectMocks
    private InventoryServiceImpl inventoryServiceImpl;

    /**
     * Tests that inventory is successfully retrieved for an existing product
     */
    @Test
    void getInventoryByProductId_shouldReturnInventory_whenInventoryExists() {

        Long productId = 1L;

        Inventory inventory = Inventory.builder()
                .product(Product.builder().id(productId).build())
                .availableQuantity(50)
                .reservedQuantity(10)
                .build();

        InventoryResponse expectedResponse = new InventoryResponse();
        expectedResponse.setProductId(productId);
        expectedResponse.setAvailableQuantity(50);
        expectedResponse.setReservedQuantity(10);

        when(inventoryRepository.findById(productId))
                .thenReturn(Optional.of(inventory));

        when(inventoryMapper.toResponse(inventory))
                .thenReturn(expectedResponse);

        // Act
        InventoryResponse actualResponse =
                inventoryServiceImpl.getInventoryByProductId(productId);

        // Assert
        assertNotNull(actualResponse);
        assertEquals(productId, actualResponse.getProductId());
        assertEquals(50, actualResponse.getAvailableQuantity());
        assertEquals(10, actualResponse.getReservedQuantity());

        // Verify
        verify(inventoryRepository).findById(productId);
        verify(inventoryMapper).toResponse(inventory);
    }

    /**
     * Tests that ResourceNotFoundException is thrown when inventory does not exist.
     */
    @Test
    void getInventoryByProductId_shouldThrowException_whenInventoryDoesNotExist() {

        Long productId = 999L;

        when(inventoryRepository.findById(productId))
                .thenReturn(Optional.empty());

        // Act and Assert
        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> inventoryServiceImpl.getInventoryByProductId(productId)
        );

        assertEquals(
                "Inventory not found for the product id: " + productId,
                exception.getMessage()
        );

        // Verify
        verify(inventoryRepository).findById(productId);
        verify(inventoryMapper, never()).toResponse(any(Inventory.class));
    }

    /**
     * Tests that true is returned when sufficient stock is available.
     */
    @Test
    void hasSufficientStock_shouldReturnTrue_whenStockIsSufficient() {

        Long productId = 1L;
        Integer quantity = 5;

        Inventory inventory = Inventory.builder()
                .availableQuantity(50)
                .reservedQuantity(10)
                .build();

        when(inventoryRepository.findById(productId))
                .thenReturn(Optional.of(inventory));

        // Act
        boolean result = inventoryServiceImpl.hasSufficientStock(productId, quantity);

        // Assert
        assertTrue(result);

        // Verify
        verify(inventoryRepository).findById(productId);
    }

    /**
     * Tests that false is returned when available stock is insufficient.
     */
    @Test
    void hasSufficientStock_shouldReturnFalse_whenStockIsInsufficient() {

        Long productId = 1L;
        Integer quantity = 60;

        Inventory inventory = Inventory.builder()
                .availableQuantity(50)
                .reservedQuantity(10)
                .build();

        when(inventoryRepository.findById(productId))
                .thenReturn(Optional.of(inventory));

        // Act
        boolean result = inventoryServiceImpl.hasSufficientStock(productId, quantity);

        // Assert
        assertFalse(result);

        // Verify
        verify(inventoryRepository).findById(productId);
    }

    /**
     * Tests that IllegalArgumentException is thrown for invalid quantities.
     */
    @ParameterizedTest
    @NullSource
    @ValueSource(ints = {0, -1})
    void hasSufficientStock_shouldThrowException_whenQuantityIsInvalid(Integer quantity) {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> inventoryServiceImpl.hasSufficientStock(1L, quantity)
        );

        assertEquals("Quantity must be greater than zero", exception.getMessage());

        verifyNoInteractions(inventoryRepository, inventoryMapper);
    }

    /**
     * Tests that inventory is initialized with zero available and reserved quantities.
     */
    @Test
    void initializeInventory_shouldCreateInventoryWithZeroQuantities() {

        Product product = Product.builder()
                .id(1L)
                .name("Mechanical Keyboard")
                .build();

        // Act
        inventoryServiceImpl.initializeInventory(product);

        // Verify
        verify(inventoryRepository).save(argThat(inventory ->
                inventory.getProduct().equals(product)
                        && inventory.getAvailableQuantity() == 0
                        && inventory.getReservedQuantity() == 0
        ));
    }

    /**
     * Tests that available inventory quantity is successfully updated.
     */
    @Test
    void updateInventory_shouldUpdateAvailableQuantity_whenInventoryExists() {

        Long productId = 1L;

        Inventory inventory = Inventory.builder()
                .product(Product.builder().id(productId).build())
                .availableQuantity(50)
                .reservedQuantity(10)
                .build();

        UpdateInventoryRequest request = new UpdateInventoryRequest();
        request.setAvailableQuantity(100);

        InventoryResponse expectedResponse = new InventoryResponse();
        expectedResponse.setProductId(productId);
        expectedResponse.setAvailableQuantity(100);
        expectedResponse.setReservedQuantity(10);

        when(inventoryRepository.findById(productId))
                .thenReturn(Optional.of(inventory));

        when(inventoryRepository.save(inventory))
                .thenReturn(inventory);

        when(inventoryMapper.toResponse(inventory))
                .thenReturn(expectedResponse);

        // Act
        InventoryResponse actualResponse =
                inventoryServiceImpl.updateInventory(productId, request);

        // Assert
        assertEquals(100, actualResponse.getAvailableQuantity());
        assertEquals(10, actualResponse.getReservedQuantity());

        // Verify
        verify(inventoryRepository).findById(productId);
        verify(inventoryRepository).save(inventory);
        verify(inventoryMapper).toResponse(inventory);
    }

    /**
     * Tests that ResourceNotFoundException is thrown when inventory does not exist.
     */
    @Test
    void updateInventory_shouldThrowException_whenInventoryDoesNotExist() {

        Long productId = 999L;

        UpdateInventoryRequest request = new UpdateInventoryRequest();
        request.setAvailableQuantity(100);

        when(inventoryRepository.findById(productId))
                .thenReturn(Optional.empty());

        // Act and Assert
        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> inventoryServiceImpl.updateInventory(productId, request)
        );

        assertEquals(
                "Inventory not found with the product id: " + productId,
                exception.getMessage()
        );

        // Verify
        verify(inventoryRepository).findById(productId);
        verify(inventoryRepository, never()).save(any(Inventory.class));
        verifyNoInteractions(inventoryMapper);
    }

    /**
     * Tests that stock is successfully moved from available to reserved quantity.
     */
    @Test
    void moveToReserveQuantity_shouldMoveStock_whenSufficientStockExists() {

        Long productId = 1L;
        Integer quantity = 10;

        Inventory inventory = Inventory.builder()
                .product(Product.builder().id(productId).build())
                .availableQuantity(50)
                .reservedQuantity(10)
                .build();

        when(inventoryRepository.findById(productId))
                .thenReturn(Optional.of(inventory));

        // Act
        inventoryServiceImpl.moveToReserveQuantity(productId, quantity);

        // Assert
        assertEquals(40, inventory.getAvailableQuantity());
        assertEquals(20, inventory.getReservedQuantity());

        // Verify
        verify(inventoryRepository).findById(productId);
        verify(inventoryRepository).save(inventory);
    }

    /**
     * Tests that stock cannot be reserved when available quantity is insufficient.
     */
    @Test
    void moveToReserveQuantity_shouldThrowException_whenStockIsInsufficient() {

        Long productId = 1L;
        Integer quantity = 60;

        Inventory inventory = Inventory.builder()
                .availableQuantity(50)
                .reservedQuantity(10)
                .build();

        when(inventoryRepository.findById(productId))
                .thenReturn(Optional.of(inventory));

        // Act and Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> inventoryServiceImpl.moveToReserveQuantity(productId, quantity)
        );

        assertEquals(
                "Insufficient stock to move to reserved quantity",
                exception.getMessage()
        );

        // Verify
        assertEquals(50, inventory.getAvailableQuantity());
        assertEquals(10, inventory.getReservedQuantity());

        verify(inventoryRepository).findById(productId);
        verify(inventoryRepository, never()).save(any(Inventory.class));
    }

    /**
     * Tests that invalid quantities cannot be moved to reserved stock.
     */
    @ParameterizedTest
    @NullSource
    @ValueSource(ints = {0, -1})
    void moveToReserveQuantity_shouldThrowException_whenQuantityIsInvalid(Integer quantity) {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> inventoryServiceImpl.moveToReserveQuantity(1L, quantity)
        );

        assertEquals(
                "Quantity to move to reserved quantity must be positive",
                exception.getMessage()
        );

        verifyNoInteractions(inventoryRepository, inventoryMapper);
    }

    /**
     * Tests that reserved stock is successfully restored to available quantity.
     */
    @Test
    void restoreReservedQuantity_shouldRestoreStock_whenSufficientReservedQuantityExists() {

        Long productId = 1L;
        Integer quantity = 10;

        Inventory inventory = Inventory.builder()
                .product(Product.builder().id(productId).build())
                .availableQuantity(40)
                .reservedQuantity(20)
                .build();

        when(inventoryRepository.findById(productId))
                .thenReturn(Optional.of(inventory));

        // Act
        inventoryServiceImpl.restoreReservedQuantity(productId, quantity);

        // Assert
        assertEquals(50, inventory.getAvailableQuantity());
        assertEquals(10, inventory.getReservedQuantity());

        // Verify
        verify(inventoryRepository).findById(productId);
        verify(inventoryRepository).save(inventory);
    }

    /**
     * Tests that reserved stock cannot be restored when reserved quantity is insufficient.
     */
    @Test
    void restoreReservedQuantity_shouldThrowException_whenReservedQuantityIsInsufficient() {

        Long productId = 1L;
        Integer quantity = 30;

        Inventory inventory = Inventory.builder()
                .availableQuantity(40)
                .reservedQuantity(20)
                .build();

        when(inventoryRepository.findById(productId))
                .thenReturn(Optional.of(inventory));

        // Act and Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> inventoryServiceImpl.restoreReservedQuantity(productId, quantity)
        );

        assertEquals(
                "Insufficient reserved quantity to restore",
                exception.getMessage()
        );

        // Verify inventory remains unchanged
        assertEquals(40, inventory.getAvailableQuantity());
        assertEquals(20, inventory.getReservedQuantity());

        verify(inventoryRepository).findById(productId);
        verify(inventoryRepository, never()).save(any(Inventory.class));
    }

    /**
     * Tests that invalid quantities cannot be restored from reserved stock.
     */
    @ParameterizedTest
    @NullSource
    @ValueSource(ints = {0, -1})
    void restoreReservedQuantity_shouldThrowException_whenQuantityIsInvalid(Integer quantity) {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> inventoryServiceImpl.restoreReservedQuantity(1L, quantity)
        );

        assertEquals(
                "Quantity to restore must be positive",
                exception.getMessage()
        );

        verifyNoInteractions(inventoryRepository, inventoryMapper);
    }
}
