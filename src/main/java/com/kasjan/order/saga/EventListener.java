package com.kasjan.order.saga;

import com.kasjan.common.Headers;
import com.kasjan.common.Topics;
import com.kasjan.common.event.OrderEvent;
import io.micronaut.configuration.kafka.annotation.KafkaListener;
import io.micronaut.configuration.kafka.annotation.OffsetStrategy;
import io.micronaut.configuration.kafka.annotation.Topic;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.messaging.Acknowledgement;
import io.micronaut.messaging.annotation.MessageHeader;
import java.io.IOException;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;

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
      @Nullable @MessageHeader(Headers.X_RAY_ID) final String rayId,
      final Acknowledgement ack
  ) {
    putRayId(rayId);
    try {
      orderOrchestrator.handleOrderEvent(event);
      ack.ack();
    } finally {
      MDC.remove(Headers.X_RAY_ID);
    }
  }

  @Topic(Topics.ORDER_EVENT)
  public void listenOrderEvent(
      final OrderEvent event,
      @Nullable @MessageHeader(Headers.X_RAY_ID) final String rayId,
      final Acknowledgement ack
  ) {
    putRayId(rayId);
    try {
      orderOrchestrator.handleOrderEvent(event);
      ack.ack();
    } finally {
      MDC.remove(Headers.X_RAY_ID);
    }
  }

  @Topic(Topics.RESTAURANT_EVENT)
  public void listenRestaurantEvent(
      final OrderEvent event,
      @Nullable @MessageHeader(Headers.X_RAY_ID) final String rayId,
      final Acknowledgement ack
  ) throws IOException {
    putRayId(rayId);
    try {
      orderOrchestrator.handleOrderEvent(event);
      ack.ack();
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
