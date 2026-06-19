package com.kasjan.order.repository;

import com.kasjan.order.entity.Order;
import com.kasjan.common.model.OrderStatus;
import io.micronaut.data.jdbc.runtime.JdbcOperations;
import jakarta.inject.Singleton;
import java.util.Optional;
import java.util.UUID;

@Singleton
public class OrderRepository {

  private final JdbcOperations jdbcOperations;

  public OrderRepository(final JdbcOperations jdbcOperations) {
    this.jdbcOperations = jdbcOperations;
  }

  public Optional<Order> findByIdForUpdate(final String id) {
    return jdbcOperations.prepareStatement(
        "SELECT * FROM orders WHERE id = ? FOR UPDATE SKIP LOCKED",
        stmt -> {
          stmt.setString(1, id);
          final var resultSet = stmt.executeQuery();
          if (resultSet.next()) {
            Order order = new Order();
            order.setId(resultSet.getString("id"));
            order.setAccountId(resultSet.getString("user_id"));
            order.setStatus(OrderStatus.valueOf(resultSet.getString("status")));
            order.setAmount(resultSet.getDouble("amount"));
            order.setCurrency(resultSet.getString("currency"));
            order.setRestaurantId(resultSet.getString("restaurant_id"));
            order.setOrderCourierId(resultSet.getString("order_courier_id"));
            order.setTimesCourierAssigned(resultSet.getInt("times_courier_assigned"));
            order.setCanceling(resultSet.getBoolean("is_cancelling"));
            order.setCreatedAt(resultSet.getTimestamp("created_at").toInstant());

            return Optional.of(order);
          }
          return Optional.empty();
        }
    );
  }

  public Order mustFindByIdForUpdate(final String id) {
    return findByIdForUpdate(id).orElseThrow();
  }

  public void updateStatus(final String id, final OrderStatus status) {
    jdbcOperations.prepareStatement(
        "UPDATE orders SET status=? WHERE id=?",
        stmt -> {
          stmt.setString(1, status.name());
          stmt.setString(2, id);
          stmt.executeUpdate();

          return null;
        }
    );
  }

  public void save(final Order order) {
    jdbcOperations.prepareStatement(
        "INSERT INTO orders(id, user_id, status, amount, currency, restaurant_id, created_at) VALUES (?,?,?,?,?,?,?)",
        statement -> {
          statement.setString(1, order.getId());
          statement.setString(2, order.getAccountId());
          statement.setString(3, order.getStatus().name());
          statement.setDouble(4, order.getAmount());
          statement.setString(5, order.getCurrency());
          statement.setString(6, order.getRestaurantId());
          statement.setTimestamp(7, java.sql.Timestamp.from(order.getCreatedAt()));
          statement.executeUpdate();

          return null;
        }
    );
  }

  public void assignCourier(final String orderId, final String orderCourierId) {
    jdbcOperations.prepareStatement(
        """
            UPDATE orders
            SET order_courier_id = ?,
                times_courier_assigned = times_courier_assigned + 1
            WHERE id = ?
            """,
        stmt -> {
          stmt.setObject(1, UUID.fromString(orderCourierId));
          stmt.setString(2, orderId);
          stmt.executeUpdate();
          return null;
        }
    );
  }

  public void unassignCourier(final String orderId) {
    jdbcOperations.prepareStatement(
        "UPDATE orders SET order_courier_id = NULL, status = ? WHERE id = ?",
        stmt -> {
          stmt.setString(1, OrderStatus.COURIER_UNASSIGNED.name());
          stmt.setString(2, orderId);
          stmt.executeUpdate();
          return null;
        }
    );
  }

  public void canceling(final String id) {
    jdbcOperations.prepareStatement(
        "UPDATE orders SET is_cancelling='true' WHERE id = ?",
        stmt -> {
          stmt.setString(1, id);
          stmt.executeUpdate();
          return null;
        }
    );
  }
}
