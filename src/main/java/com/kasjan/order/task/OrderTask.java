package com.kasjan.order.task;

import io.micronaut.serde.annotation.Serdeable;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Serdeable
@AllArgsConstructor
@NoArgsConstructor
public class OrderTask {
  private String orderId;
  private String xRayId;
}
