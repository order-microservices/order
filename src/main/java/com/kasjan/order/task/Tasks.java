package com.kasjan.order.task;

import java.util.Arrays;
import lombok.Getter;

@Getter
public enum Tasks {
  CHECK_ORDER_PAYMENT_AUTHORIZED("check-order-payment-authorized"),
  CHECK_ORDER_PAYMENT_VOIDED("check-order-payment-voided"),
  CHECK_RESTAURANT_VALIDATED("check-restaurant-validated"),
  CHECK_COURIER_ASSIGNED("check-courier-assigned"),
  CHECK_COURIER_UNASSIGNED("check-courier-unassigned"),
  CHECK_COURIER_TOOK_ORDER("check-courier-took-order"),
  CHECK_ORDER_DELIVERED("check-order-delivered"),
  CHECK_ORDER_CANCELLED("check-order-cancelled"),
  // events
  OUTBOX_SEND_ORDER_EVENT("outbox-send-order-event"),
  // commands
  OUTBOX_SEND_VALIDATE_PAYMENT("outbox-send-validate-payment"),
  OUTBOX_SEND_VOID_PAYMENT("outbox-send-void-payment"),
  OUTBOX_SEND_ASSIGN_COURIER("outbox-send-assign-courier"),
  OUTBOX_SEND_UNASSIGN_COURIER("outbox-send-unassign-courier"),
  OUTBOX_SEND_VALIDATE_RESTAURANT("outbox-send-validate-restaurant");

  private final String name;

  Tasks(final String name) {
    this.name = name;
  }

  public boolean isCheckTask() {
    return this.name.startsWith("check");
  }

  public boolean isOutboxTask() {
    return this.name.startsWith("outbox");
  }

  public static Tasks fromName(final String name) {
    return Arrays.stream(Tasks.values())
        .filter(task -> task.name.equals(name))
        .findFirst()
        .orElseThrow();
  }
}
