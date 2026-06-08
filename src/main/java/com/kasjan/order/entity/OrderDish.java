package com.kasjan.order.entity;

import java.time.Instant;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.Table;
import lombok.Data;

@Entity
@Data
@Table(name = "order_dish")
public class OrderDish {
  @Id
  @Column(insertable = false, updatable = false)
  private String orderId;
  private String dishId;
  @Column(nullable = false)
  private Integer quantity = 1;
  @Column(nullable = false, precision = 12, scale = 2)
  private Double amount;
  @Column(length = 3, nullable = false)
  private String currency;
  private Instant createdAt;
}
