package com.kasjan.order.repository;

import com.kasjan.order.entity.OrderDish;
import io.micronaut.data.jdbc.runtime.JdbcOperations;
import jakarta.inject.Singleton;
import java.util.ArrayList;
import java.util.List;

@Singleton
public class OrderDishRepository {

  private final JdbcOperations jdbcOperations;

  public OrderDishRepository(final JdbcOperations jdbcOperations) {
    this.jdbcOperations = jdbcOperations;
  }

  public List<OrderDish> findByOrderId(String orderId) {
    return jdbcOperations.prepareStatement(
        "SELECT * FROM order_dish WHERE order_id=?",
        stmt -> {
          stmt.setString(1, orderId);
          final var resultSet = stmt.executeQuery();
          List<OrderDish> orderDishes = new ArrayList<>();
          while (resultSet.next()) {
            OrderDish orderDish = new OrderDish();
            orderDish.setDishId(resultSet.getString("dish_id"));
            orderDish.setOrderId(resultSet.getString("order_id"));
            orderDish.setQuantity(resultSet.getInt("quantity"));
            orderDish.setAmount(resultSet.getDouble("amount"));
            orderDish.setCurrency(resultSet.getString("currency"));
            orderDish.setCreatedAt(resultSet.getTimestamp("created_at").toInstant());
            orderDishes.add(orderDish);
          }
          return orderDishes;
        }
    );
  }
}
