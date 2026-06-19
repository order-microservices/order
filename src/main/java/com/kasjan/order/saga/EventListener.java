package com.kasjan.order.saga;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kasjan.common.Headers;
import com.kasjan.common.Topics;
import com.kasjan.common.event.EventType;
import com.kasjan.common.event.GeneralOrderEvent;
import com.kasjan.common.event.OrderCanceledEvent;
import com.kasjan.common.event.OrderDeliveredEvent;
import com.kasjan.common.event.PaymentValidatedEvent;
import com.kasjan.common.event.PaymentVoidedEvent;
import com.kasjan.common.event.RestaurantCheckFailedEvent;
import com.kasjan.common.event.RestaurantCheckedEvent;
import io.micronaut.configuration.kafka.annotation.KafkaListener;
import io.micronaut.configuration.kafka.annotation.OffsetStrategy;
import io.micronaut.configuration.kafka.annotation.Topic;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.messaging.Acknowledgement;
import io.micronaut.messaging.annotation.MessageHeader;
import java.io.IOException;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;

@Slf4j
@KafkaListener(groupId = "order", offsetStrategy = OffsetStrategy.DISABLED)
public class EventListener {

  private final OrderOrchestrator orderOrchestrator;
  private final ObjectMapper objectMapper = new ObjectMapper();
  private final Map<EventType, Class<? extends GeneralOrderEvent>> eventTypes = Map.of(
      // TODO: order created
      EventType.ORDER_CANCELED, OrderCanceledEvent.class,
      EventType.ORDER_DELIVERED, OrderDeliveredEvent.class,

      EventType.PAYMENT_AUTHORIZED, PaymentValidatedEvent.class,
      EventType.PAYMENT_VALIDATION_FAILED, GeneralOrderEvent.class,
      EventType.PAYMENT_VOIDED, PaymentVoidedEvent.class,
      EventType.RESTAURANT_AVAILABILITY_CHECKED, RestaurantCheckedEvent.class,
      EventType.RESTAURANT_AVAILABILITY_CHECK_FAILED, RestaurantCheckFailedEvent.class
  );

  public EventListener(final OrderOrchestrator orderOrchestrator) {
    this.orderOrchestrator = orderOrchestrator;
  }

  @Topic(Topics.PAYMENT_EVENT)
  public void listenPaymentEvent(
      final byte[] payload,
      @Nullable @MessageHeader(Headers.X_RAY_ID) final String rayId,
      final Acknowledgement ack
  ) throws IOException {
    putRayId(rayId);
    try {
      orderOrchestrator.handleOrderEvent(dispatch(payload));
      ack.ack();
    } finally {
      MDC.remove(Headers.X_RAY_ID);
    }
  }

  @Topic(Topics.ORDER_EVENT)
  public void listenOrderEvent(
      final byte[] payload,
      @Nullable @MessageHeader(Headers.X_RAY_ID) final String rayId,
      final Acknowledgement ack
  ) throws IOException {
    putRayId(rayId);
    try {
      orderOrchestrator.handleOrderEvent(dispatch(payload));
      ack.ack();
    } finally {
      MDC.remove(Headers.X_RAY_ID);
    }
  }

  @Topic(Topics.RESTAURANT_EVENT)
  public void listenRestaurantEvent(
      final byte[] payload,
      @Nullable @MessageHeader(Headers.X_RAY_ID) final String rayId,
      final Acknowledgement ack
  ) throws IOException {
    putRayId(rayId);
    try {
      orderOrchestrator.handleOrderEvent(dispatch(payload));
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

  private GeneralOrderEvent dispatch(final byte[] payload) throws IOException {
    final var node = objectMapper.readTree(payload);
    final var rawType = node.path("type").asText(null);
    if (rawType == null) {
      throw new IllegalArgumentException("Order event type is missing");
    }
    final var type = EventType.valueOf(rawType);
    if (!eventTypes.containsKey(type)) {
      throw new IllegalArgumentException("Unknown order event type: " + type);
    }
    return objectMapper.treeToValue(node, eventTypes.get(type));
  }
}
