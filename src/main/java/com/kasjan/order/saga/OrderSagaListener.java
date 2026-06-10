package com.kasjan.order.saga;

import com.kasyan.common.Headers;
import com.kasyan.common.Topics;
import com.kasyan.common.event.GeneralOrderEvent;
import io.micronaut.configuration.kafka.annotation.KafkaListener;
import io.micronaut.configuration.kafka.annotation.Topic;
import io.micronaut.http.annotation.Header;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;

@Slf4j
@KafkaListener(groupId = "order")
public class OrderSagaListener {

  private final OrderOrchestrator orderOrchestrator;

  public OrderSagaListener(final OrderOrchestrator orderOrchestrator) {
    this.orderOrchestrator = orderOrchestrator;
  }

  @Topic(Topics.ORDER_SAGA_TOPIC)
  public void listenPayments(final GeneralOrderEvent event, @Header(Headers.X_RAY_ID) final String rayId) {
    MDC.put(Headers.X_RAY_ID, rayId);
    try {
      orderOrchestrator.handleOrderEvent(event);
    } finally {
      MDC.remove(Headers.X_RAY_ID);
    }
  }
}
