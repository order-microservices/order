package com.kasjan.order.task;

import com.kasjan.Scheduler;
import com.kasjan.common.Headers;
import jakarta.inject.Singleton;
import java.time.Duration;
import org.slf4j.MDC;

@Singleton
public class TaskScheduler {
  private final Scheduler scheduler;

  public TaskScheduler(final Scheduler scheduler) {
    this.scheduler = scheduler;
  }

  public void checkPaymentAuthorized(final String orderId) {
    final var taskName = Tasks.CHECK_ORDER_PAYMENT_AUTHORIZED;
    scheduler.schedule(
        taskName,
        id(orderId, taskName),
        orderTask(orderId),
        Duration.ofSeconds(30)
    );
  }

  public void checkPaymentVoided(final String orderId) {
    scheduler.schedule(
        Tasks.CHECK_ORDER_PAYMENT_VOIDED,
        id(orderId, Tasks.CHECK_ORDER_PAYMENT_VOIDED),
        orderTask(orderId),
        Duration.ofSeconds(30)
    );
  }

  public void checkRestaurantValidated(final String orderId) {
    scheduler.schedule(
        Tasks.CHECK_RESTAURANT_VALIDATED,
        id(orderId, Tasks.CHECK_RESTAURANT_VALIDATED),
        orderTask(orderId),
        Duration.ofMinutes(1)
    );
  }

  public void checkCourierAssigned(final String orderId) {
    scheduler.schedule(
        Tasks.CHECK_COURIER_ASSIGNED,
        id(orderId, Tasks.CHECK_COURIER_ASSIGNED),
        orderTask(orderId),
        Duration.ofMinutes(1)
    );
  }

  public void checkCourierUnassigned(final String orderId) {
    scheduler.schedule(
        Tasks.CHECK_COURIER_UNASSIGNED,
        id(orderId, Tasks.CHECK_COURIER_UNASSIGNED),
        orderTask(orderId),
        Duration.ofMinutes(1)
    );
  }

  public void checkCourierTookOrder(final String orderId) {
    scheduler.schedule(
        Tasks.CHECK_COURIER_TOOK_ORDER,
        id(orderId, Tasks.CHECK_COURIER_TOOK_ORDER),
        orderTask(orderId),
        Duration.ofMinutes(10)
    );
  }

  public void checkOrderDelivered(final String orderId) {
    scheduler.schedule(
        Tasks.CHECK_ORDER_DELIVERED,
        id(orderId, Tasks.CHECK_ORDER_DELIVERED),
        orderTask(orderId),
        Duration.ofMinutes(60)
    );
  }

  public void checkOrderCanceled(final String orderId) {
    scheduler.schedule(
        Tasks.CHECK_ORDER_CANCELLED,
        id(orderId, Tasks.CHECK_ORDER_CANCELLED),
        orderTask(orderId),
        Duration.ofMinutes(10)
    );
  }

  private OrderTask orderTask(final String orderId) {
    return new OrderTask(orderId, MDC.get(Headers.X_RAY_ID));
  }

  private String id(final String id, final String taskName) {
    return String.format("%s_%s", taskName, id);
  }
}
