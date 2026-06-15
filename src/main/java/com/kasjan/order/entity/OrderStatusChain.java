package com.kasjan.order.entity;

import com.kasjan.common.model.OrderStatus;
import java.time.Instant;
import java.util.UUID;
import lombok.Data;

@Data
public class OrderStatusChain {
  private UUID id;
  private String orderId;
  private OrderStatus status;
  private Instant createdAt;
}
