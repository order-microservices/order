package com.kasjan.order.model;

import com.kasyan.common.model.Coordinate;
import com.kasyan.common.model.OrderStatus;
import io.micronaut.serde.annotation.Serdeable;
import java.time.ZonedDateTime;

@Serdeable
public record OrderDto(
    String id,
    OrderStatus status,
    Double amount,
    String currency,
    String userId,
    String restaurantId,
    String dishId,
    ZonedDateTime deliveryTime,
    Coordinate coordinate
) {
}
