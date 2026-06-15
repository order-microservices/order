package com.kasjan.order.saga;

import com.kasjan.order.entity.Order;
import com.kasjan.order.kafka.KafkaProducer;
import com.kasjan.order.task.OrderTask;
import com.kasjan.order.task.TaskScheduler;
import com.kasjan.common.Headers;
import com.kasjan.common.commands.AssignCourierCommand;
import com.kasjan.common.commands.CancelOrderCommand;
import com.kasjan.common.commands.CheckRestaurantAvailabilityCommand;
import com.kasjan.common.commands.CreateOrderCommand;
import com.kasjan.common.commands.UnassingCourierCommand;
import com.kasjan.common.commands.ValidatePaymentCommand;
import com.kasjan.common.commands.VoidPaymentCommand;
import jakarta.inject.Singleton;
import java.util.List;
import org.slf4j.MDC;

@Singleton
public class SagaCommandPublisher {
  private final TaskScheduler scheduler;
  private final KafkaProducer kafkaProducer;

  public SagaCommandPublisher(final TaskScheduler scheduler, final KafkaProducer kafkaProducer) {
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
        new CreateOrderCommand(id, restaurantId, userId, amount, currency)
    );
  }

  public void validatePayment(final String orderId, final String userId, final Double amount) {
    final var command = new ValidatePaymentCommand(
        orderId,
        userId,
        amount
    );
    kafkaProducer.sendPaymentCommand(command);
    scheduler.checkPaymentAuthorized(orderId);
  }

  public void cancelOrder(final String orderId, final String reason) {
    kafkaProducer.sendOrderCommand(
        new CancelOrderCommand(orderId, reason)
    );
    scheduler.checkOrderCanceled(orderId);
  }

  public void checkRestaurant(final Order order) {
    final var orderId = order.getId();
    final var command = new CheckRestaurantAvailabilityCommand(
        orderId,
        order.getUserId(),
        order.getRestaurantId(),
        List.of()// TODO: dishes
    );
    kafkaProducer.sendRestaurantCommand(command);
    scheduler.checkRestaurantValidated(orderId);
  }

  public void voidPayment(final String orderId) {
    kafkaProducer.sendPaymentCommand(new VoidPaymentCommand(orderId));
    scheduler.checkPaymentVoided(orderId);
  }

  public void unassignCourier(final String orderId, final String courierId) {
    kafkaProducer.sendCourierCommand(new UnassingCourierCommand(orderId, courierId));
    scheduler.checkCourierUnassigned(orderId);
  }

  public void findCourier(final Order order) {
    final var findCourierCommand = new AssignCourierCommand(order.getId(), order.getUserId(), order.getRestaurantId(), null);
    kafkaProducer.sendCourierCommand(findCourierCommand);
    scheduler.checkCourierAssigned(order.getId());
  }

  private OrderTask orderTask(final String orderId) {
    return new OrderTask(orderId, MDC.get(Headers.X_RAY_ID));
  }
}
