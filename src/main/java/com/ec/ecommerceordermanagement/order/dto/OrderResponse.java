package com.ec.ecommerceordermanagement.order.dto;

import com.ec.ecommerceordermanagement.order.entity.OrderStatus;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;

/**
 * Represents the response returned by the API for the order
 */
@Builder
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class OrderResponse {

    /**
     * Unique identifier of the order
     */
    private Long id;

    /**
     * Current status of the order
     */
    private OrderStatus status;

    /**
     * Total amount of the order including all the items
     */
    private BigDecimal totalAmount;

    /**
     * List of items this order has
     */
    private List<OrderItemResponse> items;
}
