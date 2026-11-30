package com.ec.ecommerceordermanagement.order.dto;

import lombok.*;

import java.math.BigDecimal;

/**
 * Represents the response returned by the API containing order item details
 */
@Builder
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class OrderItemResponse {

    /**
     * Unique identifier of the order item
     */
    private Long id;

    /**
     * Unique identifier of the product it represents
     */
    private Long productId;

    /**
     * Name of the product it represents
     */
    private String productName;

    /**
     * Unit price of the product it represents
     */
    private BigDecimal unitPrice;

    /**
     * Quantity of this product included in the order
     */
    private Integer quantity;

    /**
     * Total price of this order item, calculated as unit price multiplied by quantity
     */
    private BigDecimal subtotal;
}
