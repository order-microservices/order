package com.kasjan.order.repository;

import com.kasjan.common.model.Location;
import com.kasjan.common.model.OrderStatus;
import com.kasjan.order.entity.Order;
import com.kasjan.order.entity.OrderStatusChain;
import io.micronaut.data.jdbc.runtime.JdbcOperations;
import jakarta.inject.Singleton;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Singleton
public class OrderRepository {
  private static final Location ZERO_LOCATION = new Location(0, 0);

  private final JdbcOperations jdbcOperations;

  public OrderRepository(final JdbcOperations jdbcOperations) {
    this.jdbcOperations = jdbcOperations;
  }

  public Optional<Order> findByIdForUpdate(final String id) {
    return jdbcOperations.prepareStatement(
        "SELECT * FROM orders WHERE id = ? FOR UPDATE",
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
            order.setPickUpLocation(new Location(
                resultSet.getDouble("pickup_location_lat"),
                resultSet.getDouble("pickup_location_lon")
            ));
            order.setDeliveryLocation(new Location(
                resultSet.getDouble("delivery_location_lat"),
                resultSet.getDouble("delivery_location_lon")
            ));
            order.setCourierId(resultSet.getString("courier_id"));
            order.setTimesCourierAssigned(resultSet.getInt("times_courier_assigned"));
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

  public int save(final Order order) {
    return jdbcOperations.prepareStatement(
        """
            INSERT INTO orders(
                id,
                user_id,
                status,
                amount,
                currency,
                restaurant_id,
                pickup_location_lat,
                pickup_location_lon,
                delivery_location_lat,
                delivery_location_lon,
                created_at
            ) VALUES (?,?,?,?,?,?,?,?,?,?,?)
            """,
        statement -> {
          final var pickUpLocation = locationOrZero(order.getPickUpLocation());
          final var deliveryLocation = locationOrZero(order.getDeliveryLocation());
          statement.setString(1, order.getId());
          statement.setString(2, order.getAccountId());
          statement.setString(3, order.getStatus().name());
          statement.setDouble(4, order.getAmount());
          statement.setString(5, order.getCurrency());
          statement.setString(6, order.getRestaurantId());
          statement.setDouble(7, pickUpLocation.latitude());
          statement.setDouble(8, pickUpLocation.longitude());
          statement.setDouble(9, deliveryLocation.latitude());
          statement.setDouble(10, deliveryLocation.longitude());
          statement.setTimestamp(11, java.sql.Timestamp.from(order.getCreatedAt()));
          return statement.executeUpdate();
        }
    );
  }

  public void assignCourier(final String orderId, final String orderCourierId) {
    jdbcOperations.prepareStatement(
        """
            UPDATE orders
            SET courier_id = ?,
                times_courier_assigned = times_courier_assigned + 1
            WHERE id = ? AND courier_id IS NULL AND status = 'RESTAURANT_CHECKED'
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
        "UPDATE orders SET courier_id = NULL, status = ? WHERE id = ?",
        stmt -> {
          stmt.setString(1, OrderStatus.COURIER_UNASSIGNED.name());
          stmt.setString(2, orderId);
          stmt.executeUpdate();
          return null;
        }
    );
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

  public boolean isChainExists(final Order order, final OrderStatus status) {
    return findAllByOrderId(order.getId(), order.getCreatedAt())
        .stream()
        .anyMatch(chain -> chain.getStatus() == status);
  }

  private static Location locationOrZero(final Location location) {
    return location == null ? ZERO_LOCATION : location;
  }
}
