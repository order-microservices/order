package com.kasjan.order.repository;

import com.kasjan.order.entity.OrderStatusChain;
import com.kasyan.common.model.OrderStatus;
import io.micronaut.data.jdbc.runtime.JdbcOperations;
import jakarta.inject.Singleton;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Singleton
public class OrderStatusChainRepository {

  private final JdbcOperations jdbcOperations;

  public OrderStatusChainRepository(final JdbcOperations jdbcOperations) {
    this.jdbcOperations = jdbcOperations;
  }

  public List<OrderStatusChain> findAllByOrderId(String orderId, Instant orderCreatedAt) {
    return jdbcOperations.prepareStatement(
        "SELECT * FROM order_status_chain WHERE order_id=? AND created_at > ?",
        stmt -> {
          stmt.setString(1, orderId);
          stmt.setTimestamp(2, java.sql.Timestamp.from(orderCreatedAt));
          final var resultSet = stmt.executeQuery();
          List<OrderStatusChain> orderStatusChains = new ArrayList<>();
          while (resultSet.next()) {
            OrderStatusChain orderStatusChain = new OrderStatusChain();
            orderStatusChain.setId(UUID.fromString(resultSet.getString("id")));
            orderStatusChain.setOrderId(resultSet.getString("order_id"));
            orderStatusChain.setStatus(OrderStatus.valueOf(resultSet.getString("status")));
            orderStatusChain.setCreatedAt(resultSet.getTimestamp("created_at").toInstant());

            orderStatusChains.add(orderStatusChain);
          }
          return orderStatusChains;
        }
    );
  }

  public void save(final OrderStatusChain orderStatusChain) {
    jdbcOperations.prepareStatement(
        "INSERT INTO order_status_chain(order_id, status, created_at) VALUES (?,?,?)",
        statement -> {
          statement.setString(1, orderStatusChain.getOrderId());
          statement.setString(2, orderStatusChain.getStatus().name());
          statement.setTimestamp(3, java.sql.Timestamp.from(orderStatusChain.getCreatedAt()));
          statement.executeUpdate();

          return null;
        }
    );
  }
}
