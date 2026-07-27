package com.kasjan.order.saga;

import com.kasjan.common.Topics;
import com.kasjan.common.event.OrderEvent;
import io.micronaut.configuration.kafka.annotation.KafkaListener;
import io.micronaut.configuration.kafka.annotation.OffsetStrategy;
import io.micronaut.configuration.kafka.annotation.Topic;
import io.micronaut.messaging.Acknowledgement;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@KafkaListener(groupId = "order", offsetStrategy = OffsetStrategy.DISABLED)
public class EventListener {

  private final OrderOrchestrator orderOrchestrator;

  public EventListener(final OrderOrchestrator orderOrchestrator) {
    this.orderOrchestrator = orderOrchestrator;
  }

  @Topic(Topics.PAYMENT_EVENT)
  public void listenPaymentEvent(
      final OrderEvent event,
      final Acknowledgement ack
  ) {
    orderOrchestrator.handleOrderEvent(event);
    ack.ack();
  }

  @Topic(Topics.ORDER_EVENT)
  public void listenOrderEvent(
      final OrderEvent event,
      final Acknowledgement ack
  ) {
    orderOrchestrator.handleOrderEvent(event);
    ack.ack();
  }

  @Topic(Topics.RESTAURANT_EVENT)
  public void listenRestaurantEvent(
      final OrderEvent event,
      final Acknowledgement ack
  ) {
    orderOrchestrator.handleOrderEvent(event);
    ack.ack();
  }

  @Topic(Topics.COURIER_EVENT)
  public void listenCourierEvent(
      final OrderEvent event,
      final Acknowledgement ack
  ) {
    orderOrchestrator.handleOrderEvent(event);
    ack.ack();
  }
}
