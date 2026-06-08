package com.kasjan.order.saga;

import com.kasyan.common.Headers;
import com.kasyan.common.Topics;
import com.kasyan.common.event.GeneralOrderEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderSagaListener {

  private final OrderOrchestrator orderOrchestrator;

  @KafkaListener(topics = Topics.ORDER_SAGA_TOPIC, groupId = "order", containerFactory = "kafkaListenerContainerFactory")
  public void listenPayments(@Payload final GeneralOrderEvent event, @Header(Headers.X_RAY_ID) final String rayId) {
    MDC.put(Headers.X_RAY_ID, rayId);
    try {
      orderOrchestrator.handleOrderEvent(event);
    } finally {
      MDC.remove(Headers.X_RAY_ID);
    }
  }
}
