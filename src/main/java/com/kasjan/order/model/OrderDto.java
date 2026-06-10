package com.kasjan.order.model;

import com.kasyan.common.model.Coordinate;
import com.kasyan.common.model.OrderStatus;
import io.micronaut.serde.annotation.Serdeable;
import java.time.ZonedDateTime;
import lombok.Data;

@Data
@Serdeable
public class OrderDto {
  private String id; // null for new
  private OrderStatus status; // null for new
  private Double amount;
  private String currency;
  private String userId;
  private String restaurantId;
  private String dishId;
  private ZonedDateTime deliveryTime;
  private Coordinate coordinate;
}
