package com.kasjan.order.entity;

import com.kasyan.common.model.OrderStatus;
import java.time.Instant;
import java.util.List;
import javax.persistence.CascadeType;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.OneToMany;
import javax.persistence.Table;
import lombok.Data;

@Entity
@Data
@Table(name = "orders")
public class Order {
  @Id
  private String id;
  private String userId;
  private OrderStatus status;
  private Double amount;
  private String currency;
  private String restaurantId;
  private Instant createdAt;
}
