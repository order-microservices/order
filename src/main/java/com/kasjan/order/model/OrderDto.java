package com.kasjan.order.model;

import com.kasjan.common.model.Coordinate;
import com.kasjan.common.model.OrderStatus;
import io.micronaut.serde.annotation.Serdeable;
import java.time.ZonedDateTime;

@Serdeable
public record OrderDto(
    String id,
    OrderStatus status,
    Double amount,
    String currency,
    String accountId,
    String restaurantId,
    String dishId,
    ZonedDateTime deliveryTime,
    Coordinate coordinate
) {

  public OrderDto withAccountId(final String accountId) {
    return new OrderDto(id, status, amount, currency, accountId, restaurantId, dishId, deliveryTime, coordinate);
  }
}
