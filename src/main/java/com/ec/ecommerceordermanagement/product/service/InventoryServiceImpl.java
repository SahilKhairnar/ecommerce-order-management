package com.ec.ecommerceordermanagement.product.service;

import com.ec.ecommerceordermanagement.common.exception.ResourceNotFoundException;
import com.ec.ecommerceordermanagement.product.dto.InventoryResponse;
import com.ec.ecommerceordermanagement.product.dto.UpdateInventoryRequest;
import com.ec.ecommerceordermanagement.product.entity.Inventory;
import com.ec.ecommerceordermanagement.product.entity.Product;
import com.ec.ecommerceordermanagement.product.mapper.InventoryMapper;
import com.ec.ecommerceordermanagement.product.repository.InventoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implements business operations related to the product inventory
 */
@Service
@RequiredArgsConstructor
public class InventoryServiceImpl implements InventoryService{

    private final InventoryRepository inventoryRepository;
    private final InventoryMapper inventoryMapper;

    /**
     * Retrieves inventory details for a specific product
     *
     * @param productId unique identifier of the product
     * @return inventory details for a product
     */
    @Override
    public InventoryResponse getInventoryByProductId(Long productId) {
        Inventory inventory = inventoryRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Inventory not found for the product id: " + productId
                ));
        return inventoryMapper.toResponse(inventory);
    }

    /**
     * Checks whether sufficient stock is available for a requested quantity
     *
     * @param productId unique identifier of the product
     * @param quantity requested quantity
     * @return true if sufficient stock is available, otherwise false
     */
    @Override
    public boolean hasSufficientStock(Long productId, Integer quantity) {

        if (quantity == null || quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than zero");
        }

        Inventory inventory = inventoryRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Inventory not found for the product id: " + productId
                ));
        return inventory.getAvailableQuantity() >= quantity;
    }

    /**
     * Initializes inventory for a newly created product.
     *
     * @param product product for which inventory should be initialized
     */
    @Override
    public void initializeInventory(Product product) {

        Inventory inventory = Inventory.builder()
                .product(product)
                .availableQuantity(0)
                .reservedQuantity(0)
                .build();

        inventoryRepository.save(inventory);
    }

    /**
     * Updates the available quantity for a product
     *
     * @param productId unique identifier of the product
     * @param request request containing the new available quantity
     * @return updated inventory details
     */
    @Transactional
    @Override
    public InventoryResponse updateInventory(Long productId, UpdateInventoryRequest request) {

        Inventory inventory = inventoryRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Inventory not found with the product id: " + productId
                ));

        inventory.setAvailableQuantity(request.getAvailableQuantity());

        Inventory updatedInventory = inventoryRepository.save(inventory);

        return inventoryMapper.toResponse(updatedInventory);
    }

    /**
     * Moves the stock from available quantity to reserved quantity
     *
     * @param productId unique identifier of the product
     * @param quantity quantity to move from available to reserve
     */
    @Override
    public void moveToReserveQuantity(Long productId, Integer quantity) {

        // Validate the quantity
        if (quantity == null || quantity <= 0)
            throw new IllegalArgumentException("Quantity to move to reserved quantity must be positive");

        // Retrieve the Inventory entity
        Inventory inventory = inventoryRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Inventory not found with the id: " + productId
                ));

        // Verify if the quantity to update is valid
        if (inventory.getAvailableQuantity() < quantity) {
            throw new IllegalArgumentException("Insufficient stock to move to reserved quantity");
        }

        // Calculate and set the new available and reserved quantities
        Integer newAvailableQuantity = inventory.getAvailableQuantity() - quantity;
        Integer newReservedQuantity = inventory.getReservedQuantity() + quantity;

        inventory.setAvailableQuantity(newAvailableQuantity);
        inventory.setReservedQuantity(newReservedQuantity);

        inventoryRepository.save(inventory);
    }

    /**
     * Restores the inventory stock from reserved quantity to available quantity
     *
     * @param productId unique identifier of the product
     * @param quantity quantity to move from reserved to available
     */
    @Override
    public void restoreReservedQuantity(Long productId, Integer quantity) {

        // Validate the quantity
        if (quantity == null || quantity <= 0)
            throw new IllegalArgumentException("Quantity to restore must be positive");

        // Retrieve the Inventory entity
        Inventory inventory = inventoryRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Inventory not found with the id: " + productId
                ));

        // Verify if the quantity to update is valid
        if (inventory.getReservedQuantity() < quantity) {
            throw new IllegalArgumentException("Insufficient reserved quantity to restore");
        }

        // Calculate and set the new available and reserved quantities
        Integer newReservedQuantity = inventory.getReservedQuantity() - quantity;
        Integer newAvailableQuantity = inventory.getAvailableQuantity() + quantity;

        inventory.setAvailableQuantity(newAvailableQuantity);
        inventory.setReservedQuantity(newReservedQuantity);

        inventoryRepository.save(inventory);
    }
}
