package com.kasjan.order.repository;

import com.kasjan.order.entity.OrderCourier;
import io.micronaut.data.jdbc.runtime.JdbcOperations;
import jakarta.inject.Singleton;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Singleton
public class OrderCourierRepository {

  private final JdbcOperations jdbcOperations;

  public OrderCourierRepository(final JdbcOperations jdbcOperations) {
    this.jdbcOperations = jdbcOperations;
  }

  public String save(final OrderCourier orderCourier) {
    final var id = UUID.randomUUID().toString();
    jdbcOperations.prepareStatement(
        "INSERT INTO order_courier(id, order_id, courier_id, assigned, created_at) VALUES (?,?,?,?,?)",
        stmt -> {
          stmt.setObject(1, UUID.fromString(id));
          stmt.setString(2, orderCourier.getOrderId());
          stmt.setString(3, orderCourier.getCourierId());
          stmt.setBoolean(4, orderCourier.isAssigned());
          stmt.setTimestamp(5, Timestamp.from(orderCourier.getCreatedAt()));
          stmt.executeUpdate();
          return null;
        }
    );
    orderCourier.setId(id);
    return id;
  }

  public List<OrderCourier> findByOrderId(final String orderId) {
    return jdbcOperations.prepareStatement(
        "SELECT * FROM order_courier WHERE order_id = ?",
        stmt -> {
          stmt.setString(1, orderId);
          final var resultSet = stmt.executeQuery();
          final List<OrderCourier> orderCouriers = new ArrayList<>();
          while (resultSet.next()) {
            orderCouriers.add(mapOrderCourier(resultSet));
          }
          return orderCouriers;
        }
    );
  }

  public Optional<OrderCourier> findByIdForUpdate(final String id) {
    return jdbcOperations.prepareStatement(
        "SELECT * FROM order_courier WHERE id = ? FOR UPDATE SKIP LOCKED",
        stmt -> {
          stmt.setObject(1, UUID.fromString(id));
          final var resultSet = stmt.executeQuery();
          if (resultSet.next()) {
            return Optional.of(mapOrderCourier(resultSet));
          }
          return Optional.empty();
        }
    );
  }

  public void unassignCourier(final String id) {
    jdbcOperations.prepareStatement(
        "UPDATE order_courier SET assigned = false WHERE id = ?",
        stmt -> {
          stmt.setObject(1, UUID.fromString(id));
          stmt.executeUpdate();
          return null;
        }
    );
  }

  private OrderCourier mapOrderCourier(final java.sql.ResultSet resultSet) throws java.sql.SQLException {
    final var orderCourier = new OrderCourier();
    orderCourier.setId(resultSet.getString("id"));
    orderCourier.setOrderId(resultSet.getString("order_id"));
    orderCourier.setCourierId(resultSet.getString("courier_id"));
    orderCourier.setAssigned(resultSet.getBoolean("assigned"));
    orderCourier.setCreatedAt(resultSet.getTimestamp("created_at").toInstant());
    return orderCourier;
  }

  public OrderCourier findById(final String orderCourierId) {
    return jdbcOperations.prepareStatement(
        "SELECT * FROM order_courier WHERE id=?",
        statement -> {
          statement.setObject(1, UUID.fromString(orderCourierId));
          final var resultSet = statement.executeQuery();
          if (resultSet.next()) {
            return mapOrderCourier(resultSet);
          }
          return null;
        }
    );
  }
}
