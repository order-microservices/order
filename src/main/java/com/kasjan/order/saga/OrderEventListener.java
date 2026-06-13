package com.kasjan.order.saga;

import com.kasyan.common.Headers;
import com.kasyan.common.Topics;
import com.kasyan.common.event.GeneralOrderEvent;
import io.micronaut.configuration.kafka.annotation.KafkaListener;
import io.micronaut.configuration.kafka.annotation.Topic;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.messaging.annotation.MessageHeader;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;

@Slf4j
@KafkaListener(groupId = "order")
public class OrderEventListener {

  private final OrderOrchestrator orderOrchestrator;

  public OrderEventListener(final OrderOrchestrator orderOrchestrator) {
    this.orderOrchestrator = orderOrchestrator;
  }

  @Topic(Topics.ORDER_EVENT)
  public void listen(final GeneralOrderEvent event, @Nullable @MessageHeader(Headers.X_RAY_ID) final String rayId) {
    putRayId(rayId);
    try {
      orderOrchestrator.handleOrderEvent(event);
    } finally {
      MDC.remove(Headers.X_RAY_ID);
    }
  }

  private void putRayId(final String rayId) {
    if (rayId != null) {
      MDC.put(Headers.X_RAY_ID, rayId);
    }
  }
}
