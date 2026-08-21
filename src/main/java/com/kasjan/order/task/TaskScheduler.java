package com.kasjan.order.task;

import com.kasjan.Scheduler;
import com.kasjan.command.proto.Courier;
import com.kasjan.command.proto.Payment;
import com.kasjan.command.proto.Restaurant;
import com.kasjan.common.event.OrderEvent;
import jakarta.inject.Singleton;
import java.time.Duration;

@Singleton
public class TaskScheduler {
  private final Scheduler scheduler;

  public TaskScheduler(final Scheduler scheduler) {
    this.scheduler = scheduler;
  }

  public void sendEvent(final OrderEvent orderEvent) {
    scheduler.schedule(
        Tasks.OUTBOX_SEND_ORDER_EVENT.getName(),
        orderEvent.getEventId(),
        orderEvent
    );
  }

  public void sendValidatePaymentCommand(final Payment.PaymentCommand command) {
    scheduler.schedule(
        Tasks.OUTBOX_SEND_VALIDATE_PAYMENT.getName(),
        command.getCommandId(),
        command
    );
  }

  public void sendVoidPaymentCommand(final Payment.PaymentCommand command) {
    scheduler.schedule(
        Tasks.OUTBOX_SEND_VOID_PAYMENT.getName(),
        command.getCommandId(),
        command
    );
  }

  public void sendUnassingCourierCommand(final Courier.UnassingCourierCommand command) {
    scheduler.schedule(
        Tasks.OUTBOX_SEND_UNASSIGN_COURIER.getName(),
        command.getCommandId(),
        command
    );
  }

  public void sendCourierAssignCommand(final Courier.FindCouriersForOrderCommand command) {
    scheduler.schedule(
        Tasks.OUTBOX_SEND_ASSIGN_COURIER.getName(),
        command.getCommandId(),
        command
    );
  }

  public void checkPaymentAuthorized(final String orderId, final String xRayId) {
    final var taskName = Tasks.CHECK_ORDER_PAYMENT_AUTHORIZED;
    scheduler.schedule(
        taskName.getName(),
        id(orderId, taskName),
        orderTask(orderId, xRayId),
        Duration.ofSeconds(30)
    );
  }

  public void checkPaymentVoided(final String orderId, final String xRayId) {
    scheduler.schedule(
        Tasks.CHECK_ORDER_PAYMENT_VOIDED.getName(),
        id(orderId, Tasks.CHECK_ORDER_PAYMENT_VOIDED),
        orderTask(orderId, xRayId),
        Duration.ofSeconds(30)
    );
  }

  public void sendValidateRestaurantCommand(final Restaurant.ValidateRestaurantCommand command) {
    scheduler.schedule(
        Tasks.OUTBOX_SEND_VALIDATE_RESTAURANT.getName(),
        command.getCommandId(),
        command
    );
  }

  public void checkRestaurantValidated(final String orderId, final String xRayId) {
    scheduler.schedule(
        Tasks.CHECK_RESTAURANT_VALIDATED.getName(),
        id(orderId, Tasks.CHECK_RESTAURANT_VALIDATED),
        orderTask(orderId, xRayId),
        Duration.ofMinutes(1)
    );
  }

  public void checkCourierAssigned(final String orderId, final String xRayId) {
    scheduler.schedule(
        Tasks.CHECK_COURIER_ASSIGNED.getName(),
        id(orderId, Tasks.CHECK_COURIER_ASSIGNED),
        orderTask(orderId, xRayId),
        Duration.ofMinutes(20)
    );
  }

  public void checkCourierUnassigned(final String orderId, final String xRayId) {
    scheduler.schedule(
        Tasks.CHECK_COURIER_UNASSIGNED.getName(),
        id(orderId, Tasks.CHECK_COURIER_UNASSIGNED),
        orderTask(orderId, xRayId),
        Duration.ofMinutes(1)
    );
  }

  public void checkCourierTookOrder(final String orderId, final String xRayId) {
    scheduler.schedule(
        Tasks.CHECK_COURIER_TOOK_ORDER.getName(),
        id(orderId, Tasks.CHECK_COURIER_TOOK_ORDER),
        orderTask(orderId, xRayId),
        Duration.ofMinutes(10)
    );
  }

  public void checkOrderDelivered(final String orderId, final String xRayId) {
    scheduler.schedule(
        Tasks.CHECK_ORDER_DELIVERED.getName(),
        id(orderId, Tasks.CHECK_ORDER_DELIVERED),
        orderTask(orderId, xRayId),
        Duration.ofMinutes(60)
    );
  }

  public void checkOrderCanceled(final String orderId, final String xRayId) {
    scheduler.schedule(
        Tasks.CHECK_ORDER_CANCELLED.getName(),
        id(orderId, Tasks.CHECK_ORDER_CANCELLED),
        orderTask(orderId, xRayId),
        Duration.ofMinutes(10)
    );
  }

  private OrderTask orderTask(final String orderId, final String xRayId) {
    return new OrderTask(orderId, xRayId);
  }

  private String id(final String id, final Tasks taskName) {
    return String.format("%s_%s", taskName.getName(), id);
  }
}
