package com.kasjan.order.saga;

import com.kasjan.Scheduler;
import com.kasjan.order.entity.Order;
import com.kasjan.order.kafka.KafkaProducer;
import com.kasjan.order.task.OrderTask;
import com.kasjan.order.task.Tasks;
import com.kasjan.common.Headers;
import com.kasjan.common.commands.AssignCourierCommand;
import com.kasjan.common.commands.CancelOrderCommand;
import com.kasjan.common.commands.CheckRestaurantAvailabilityCommand;
import com.kasjan.common.commands.CreateOrderCommand;
import com.kasjan.common.commands.UnassingCourierCommand;
import com.kasjan.common.commands.ValidatePaymentCommand;
import com.kasjan.common.commands.VoidPaymentCommand;
import jakarta.inject.Singleton;
import java.time.Duration;
import java.util.List;
import org.slf4j.MDC;

@Singleton
public class SagaCommandPublisher {
  private final Scheduler scheduler;
  private final KafkaProducer kafkaProducer;

  public SagaCommandPublisher(final Scheduler scheduler, final KafkaProducer kafkaProducer) {
    this.scheduler = scheduler;
    this.kafkaProducer = kafkaProducer;
  }

  public void createOrder(
      final String id,
      final String userId,
      final String restaurantId,
      final Double amount,
      final String currency
  ) {
    kafkaProducer.sendOrderCommand(
        new CreateOrderCommand(id, restaurantId, userId, amount, currency),
        MDC.get(Headers.X_RAY_ID)
    );
  }

  public void validatePayment(final Order order) {
    final var command = new ValidatePaymentCommand(
        order.getId(),
        order.getUserId(),
        order.getAmount()
    );
    kafkaProducer.sendPaymentCommand(command, MDC.get(Headers.X_RAY_ID));
    final var taskName = Tasks.CHECK_ORDER_PAYMENT_AUTHORIZED;
    scheduler.schedule(
        taskName,
        taskName + order.getId(),
        orderTask(order.getId()),
        Duration.ofSeconds(30)
    );
  }

  public void cancelOrder(final String orderId, final String reason) {
    kafkaProducer.sendOrderCommand(
        new CancelOrderCommand(orderId, reason), MDC.get(Headers.X_RAY_ID)
    );
    scheduler.schedule(
        Tasks.CHECK_ORDER_CANCELLED,
        "check-order-cancelled_" + orderId,
        orderTask(orderId),
        Duration.ofMinutes(10)
    );
  }

  public void checkRestaurant(final Order order) {
    final var orderId = order.getId();
    final var command = new CheckRestaurantAvailabilityCommand(
        orderId,
        order.getUserId(),
        order.getRestaurantId(),
        List.of()// TODO: dishes
    );
    kafkaProducer.sendRestaurantCommand(command, MDC.get(Headers.X_RAY_ID));
    scheduler.schedule(
        Tasks.CHECK_RESTAURANT_VALIDATED,
        "check-restaurant_" + orderId,
        orderTask(orderId),
        Duration.ofMinutes(1)
    );
  }

  public void voidPayment(final String orderId) {
    kafkaProducer.sendPaymentCommand(
        new VoidPaymentCommand(orderId),
        MDC.get(Headers.X_RAY_ID)
    );
    scheduler.schedule(
        Tasks.CHECK_ORDER_PAYMENT_VOIDED,
        orderId,
        orderTask(orderId),
        Duration.ofSeconds(30)
    );
  }

  public void unassignCourier(final String orderId, final String courierId) {
    kafkaProducer.sendCourierCommand(
        new UnassingCourierCommand(orderId, courierId),
        MDC.get(Headers.X_RAY_ID)
    );
    scheduler.schedule(
        Tasks.CHECK_COURIER_UNASSIGNED,
        orderId,
        orderTask(orderId),
        Duration.ofMinutes(1)
    );
  }

  public void findCourier(final Order order) {
    final var findCourierCommand = new AssignCourierCommand(order.getId(), order.getUserId(), order.getRestaurantId(), null);
    kafkaProducer.sendCourierCommand(findCourierCommand, MDC.get(Headers.X_RAY_ID));
    scheduler.schedule(
        Tasks.CHECK_COURIER_ASSIGNED,
        order.getId(),
        orderTask(order.getId()),
        Duration.ofMinutes(1)
    );
  }

  private OrderTask orderTask(final String orderId) {
    return new OrderTask(orderId, MDC.get(Headers.X_RAY_ID));
  }
}
