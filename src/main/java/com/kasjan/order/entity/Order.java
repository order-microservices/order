package com.kasjan.order.entity;

import com.kasjan.common.model.OrderStatus;
import com.kasjan.common.model.Location;
import java.time.Instant;
import lombok.Data;

@Data
public class Order {
  private String id;
  private String accountId;
  private OrderStatus status;
  private Double amount;
  private String currency;
  private String restaurantId;
  private Location pickUpLocation;
  private Location deliveryLocation;
  private String orderCourierId;
  private int timesCourierAssigned;
  private boolean isCanceling;
  private Instant createdAt;
}
