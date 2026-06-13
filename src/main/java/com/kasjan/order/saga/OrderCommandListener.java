package com.kasjan.order.saga;

import com.kasyan.common.Headers;
import com.kasyan.common.Topics;
import com.kasyan.common.commands.GeneralOrderCommand;
import io.micronaut.configuration.kafka.annotation.KafkaListener;
import io.micronaut.configuration.kafka.annotation.Topic;
import io.micronaut.http.annotation.Header;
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
  public void listenCommands(final GeneralOrderCommand command, @Header(Headers.X_RAY_ID) final String rayId) {
    try {
      MDC.put(Headers.X_RAY_ID, rayId);
      switch (command.getType()) {
        case CANCEL_ORDER -> orderOrchestrator.handleOrderCommand(command);
        default -> throw new IllegalStateException("Unknown command: " + command.getType());
      }
    } finally {
      MDC.clear();
    }
  }
}
