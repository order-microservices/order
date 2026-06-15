package com.kasjan.order.saga;

import com.kasjan.order.kafka.KafkaProducer;
import com.kasjan.common.event.OrderCanceledEvent;
import com.kasjan.common.event.OrderDeliveredEvent;
import jakarta.inject.Singleton;

@Singleton
public class SagaEventPublisher {
  private final KafkaProducer kafkaProducer;

  public SagaEventPublisher(final KafkaProducer kafkaProducer) {
    this.kafkaProducer = kafkaProducer;
  }

  public void orderCanceled(final String orderId) {
    kafkaProducer.sendOrderEvent(new OrderCanceledEvent(orderId));
  }

  public void orderDelivered(final String orderId) {
    kafkaProducer.sendOrderEvent(new OrderDeliveredEvent(orderId));
  }
}
