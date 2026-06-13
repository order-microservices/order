package com.kasjan.order.saga;

import com.kasjan.order.kafka.KafkaProducer;
import com.kasyan.common.Headers;
import com.kasyan.common.event.OrderCanceledEvent;
import com.kasyan.common.event.OrderDeliveredEvent;
import jakarta.inject.Singleton;
import org.slf4j.MDC;

@Singleton
public class SagaEventPublisher {
  private final KafkaProducer kafkaProducer;

  public SagaEventPublisher(final KafkaProducer kafkaProducer) {
    this.kafkaProducer = kafkaProducer;
  }

  public void orderCanceled(final String orderId) {
    kafkaProducer.sendOrderEvent(
        new OrderCanceledEvent(orderId),
        MDC.get(Headers.X_RAY_ID)
    );
  }

  public void orderDelivered(final String orderId) {
    kafkaProducer.sendOrderEvent(
        new OrderDeliveredEvent(orderId),
        MDC.get(Headers.X_RAY_ID)
    );
  }
}
