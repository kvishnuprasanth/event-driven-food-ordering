package com.foodorder.kitchen.repository;

import com.foodorder.kitchen.entity.KitchenOrder;
import com.foodorder.order.model.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface KitchenOrderRepository extends JpaRepository<KitchenOrder, String> {

    List<KitchenOrder> findByRestaurantId(String restaurantId);

    List<KitchenOrder> findByStatus(OrderStatus status);

    long countByStatus(OrderStatus status);

    /**
     * Returns [restaurantId, totalRevenue] pairs for the analytics endpoint.
     * GROUP BY ensures one row per restaurant regardless of order count.
     */
    @Query("SELECT k.restaurantId, SUM(k.totalAmount) FROM KitchenOrder k GROUP BY k.restaurantId")
    List<Object[]> revenueByRestaurant();
}
