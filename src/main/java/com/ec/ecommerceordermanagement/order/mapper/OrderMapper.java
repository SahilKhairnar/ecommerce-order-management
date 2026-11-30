package com.ec.ecommerceordermanagement.order.mapper;

import com.ec.ecommerceordermanagement.order.dto.OrderItemResponse;
import com.ec.ecommerceordermanagement.order.dto.OrderResponse;
import com.ec.ecommerceordermanagement.order.entity.Order;
import com.ec.ecommerceordermanagement.order.entity.OrderItem;
import org.springframework.stereotype.Component;

/**
 * Provides mapping operations between order entities and order DTOs
 */
@Component
public class OrderMapper {

    /**
     * Converts an OrderItem entity into an OrderItemResponse DTO
     *
     * @param orderItem the order item entity to convert
     * @return the corresponding order item response
     */
    public OrderItemResponse toOrderItemResponse(OrderItem orderItem) {
        return OrderItemResponse.builder()
                .id(orderItem.getId())
                .productId(orderItem.getProduct().getId())
                .productName(orderItem.getProductName())
                .unitPrice(orderItem.getUnitPrice())
                .quantity(orderItem.getQuantity())
                .subtotal(orderItem.getSubtotal())
                .build();
    }

    /**
     * Converts an order entity into an OrderResponse DTO
     *
     * @param order the order entity to convert
     * @return the corresponding order response
     */
    public OrderResponse toOrderResponse(Order order) {
        return OrderResponse.builder()
                .id(order.getId())
                .status(order.getStatus())
                .totalAmount(order.getTotalAmount())
                .items(order.getOrderItems().stream()
                        .map(this::toOrderItemResponse)
                        .toList())
                .build();
    }
}
