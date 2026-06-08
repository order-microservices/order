package com.kasjan.order.repository;

import com.kasjan.order.entity.OrderStatusChain;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface OrderStatusChainRepository extends JpaRepository<OrderStatusChain, String> {

  @Query(
      value = "SELECT * FROM order_status_chain WHERE order_id=?1 AND created_at > ?2",
      nativeQuery = true
  )
  List<OrderStatusChain> findAllByOrderId(String orderId, Instant orderCreatedAt);
}
