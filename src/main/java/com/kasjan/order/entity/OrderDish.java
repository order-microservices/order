package com.kasjan.order.entity;

import java.time.Instant;
import lombok.Data;

@Data
public class OrderDish {
  private String orderId;
  private String dishId;
  private Integer quantity = 1;
  private Double amount;
  private String currency;
  private Instant createdAt;
}
