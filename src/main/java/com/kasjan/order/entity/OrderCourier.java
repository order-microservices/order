package com.kasjan.order.entity;

import java.time.Instant;
import lombok.Data;

@Data
public class OrderCourier {
  private String id;
  private String orderId;
  private String courierId;
  private boolean isAssigned;
  private Instant createdAt;
}
