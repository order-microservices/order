package com.kasjan.order.saga;

import com.kasyan.common.Headers;
import com.kasyan.common.Topics;
import com.kasyan.common.commands.CancelOrderCommand;
import io.micronaut.configuration.kafka.annotation.KafkaListener;
import io.micronaut.configuration.kafka.annotation.Topic;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.messaging.annotation.MessageHeader;
import jakarta.inject.Singleton;
import org.slf4j.MDC;

@Singleton
@KafkaListener(groupId = "order")
public class OrderCommandListener {

  private final OrderOrchestrator orderOrchestrator;

  public OrderCommandListener(final OrderOrchestrator orderOrchestrator) {
    this.orderOrchestrator = orderOrchestrator;
  }

  @Topic(Topics.ORDER_COMMAND)
  public void listenCommands(final CancelOrderCommand command, @Nullable @MessageHeader(Headers.X_RAY_ID) final String rayId) {
    try {
      putRayId(rayId);
      orderOrchestrator.handleOrderCommand(command);
    } finally {
      MDC.clear();
    }
  }

  private void putRayId(final String rayId) {
    if (rayId != null) {
      MDC.put(Headers.X_RAY_ID, rayId);
    }
  }
}
