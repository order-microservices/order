package com.kasjan.order.saga;

import com.kasjan.common.event.OrderEvent;
import com.kasjan.order.kafka.KafkaProducer;
import jakarta.inject.Singleton;
import java.time.Instant;

@Singleton
public class SagaEventPublisher {
  private final KafkaProducer kafkaProducer;

  public SagaEventPublisher(final KafkaProducer kafkaProducer) {
    this.kafkaProducer = kafkaProducer;
  }

  public void orderCanceled(final String orderId, final String accountId, final double amount) {
    kafkaProducer.sendOrderEvent(OrderEvent.orderCanceled(orderId, accountId, amount));
  }

  public void orderDelivered(
      final String orderId,
      final String accountId,
      final String restaurantId,
      final String courierId,
      final double amount
  ) {
    kafkaProducer.sendOrderEvent(OrderEvent.orderDelivered(orderId, accountId, restaurantId, courierId, amount));
  }

  public void orderCreated(final String orderId, final String accountId, final Instant createdAt) {
    kafkaProducer.sendOrderEvent(OrderEvent.orderCreated(orderId, accountId, createdAt));
  }
}
