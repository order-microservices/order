package com.kasjan.order.entity;

import com.kasyan.common.model.OrderStatus;
import java.time.Instant;
import java.util.UUID;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import lombok.Data;

@Entity
@Data
@Table(name = "order_status_chain")
public class OrderStatusChain {
  @Id
  private UUID id;
  private String orderId;
  private OrderStatus status;
  private Instant createdAt;
}
