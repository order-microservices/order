package com.kasjan.order.repository;

import com.kasjan.order.entity.OrderDish;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface OrderDishRepository extends JpaRepository<OrderDish, String> {
  List<OrderDish> findByOrderId(String orderId);
}
