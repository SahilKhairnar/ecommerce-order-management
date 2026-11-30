package com.ec.ecommerceordermanagement.order.repository;

import com.ec.ecommerceordermanagement.order.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Repository for accessing and managing Order entities
 */
public interface OrderRepository extends JpaRepository<Order, Long> {

    /**
     * Retrieves list of all the order for a user
     *
     * @param userId unique identifier for the user
     * @return the list of order objects
     */
    List<Order> findByUserId(Long userId);
}
