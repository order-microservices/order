package com.kasjan.order.repository;

import com.kasjan.order.entity.Order;
import com.kasyan.common.model.OrderStatus;
import io.micronaut.data.jdbc.runtime.JdbcOperations;
import jakarta.inject.Singleton;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;


@Singleton
@RequiredArgsConstructor
public class OrderRepository {

  private final JdbcOperations jdbcOperations;

  public Optional<Order> findByIdForUpdate(final String id) {
    return jdbcOperations.prepareStatement(
        "SELECT * FROM orders WHERE id = ? FOR UPDATE SKIP LOCKED",
        stmt -> {
          stmt.setString(1, id);
          final var resultSet = stmt.executeQuery();
          if (resultSet.next()) {
            Order order = new Order();
            order.setId(resultSet.getString("id"));
            order.setUserId(resultSet.getString("user_id"));
            order.setStatus(OrderStatus.valueOf(resultSet.getString("status")));
            order.setAmount(resultSet.getDouble("amount"));
            order.setCurrency(resultSet.getString("currency"));
            order.setCreatedAt(Instant.parse(resultSet.getString("created_at")));

            return Optional.of(order);
          }
          return Optional.empty();
        }
    );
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
        "INSERT INTO orders(id, user_id, status, amount, currency, created_at) VALUES (?,?,?,?,?,?)",
        statement -> {
          statement.setString(1, order.getId());
          statement.setString(2, order.getUserId());
          statement.setString(3, order.getStatus().name());
          statement.setDouble(4, order.getAmount());
          statement.setString(5, order.getCurrency());
          statement.setTimestamp(6, java.sql.Timestamp.from(order.getCreatedAt()));
          statement.executeUpdate();

          return null;
        }
    );
  }
}
