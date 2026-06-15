package com.kasjan.order.saga;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kasjan.common.Headers;
import com.kasjan.common.Topics;
import com.kasjan.common.commands.CancelOrderCommand;
import com.kasjan.common.commands.CommandType;
import com.kasjan.common.commands.CreateOrderCommand;
import com.kasjan.common.commands.GeneralOrderCommand;
import io.micronaut.configuration.kafka.annotation.KafkaListener;
import io.micronaut.configuration.kafka.annotation.OffsetStrategy;
import io.micronaut.configuration.kafka.annotation.Topic;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.messaging.Acknowledgement;
import io.micronaut.messaging.annotation.MessageHeader;
import jakarta.inject.Singleton;
import java.util.Map;
import org.slf4j.MDC;

@Singleton
@KafkaListener(groupId = "order", offsetStrategy = OffsetStrategy.DISABLED)
public class OrderCommandListener {

  private final ObjectMapper objectMapper;
  private final OrderOrchestrator orderOrchestrator;
  private final Map<CommandType, Class<? extends GeneralOrderCommand>> commandTypes = Map.of(
      CommandType.CREATE_ORDER, CreateOrderCommand.class,
      CommandType.CANCEL_ORDER, CancelOrderCommand.class
  );

  public OrderCommandListener(final OrderOrchestrator orderOrchestrator, final ObjectMapper objectMapper) {
    this.objectMapper = objectMapper;
    this.orderOrchestrator = orderOrchestrator;
  }

  @Topic(Topics.ORDER_COMMAND)
  public void listenCommands(
      final byte[] payload,
      @Nullable @MessageHeader(Headers.X_RAY_ID) final String rayId,
      final Acknowledgement ack
  ) throws Exception {
    try {
      putRayId(rayId);
      dispatch(payload);
      ack.ack();
    } finally {
      MDC.clear();
    }
  }

  private void dispatch(final byte[] payload) throws Exception {
    final var node = objectMapper.readTree(payload);
    final var type = commandType(node);
    if (!commandTypes.containsKey(type)) {
      throw new IllegalArgumentException("Unknown order command type: " + type);
    }
    final var commandClass = commandTypes.get(type);
    orderOrchestrator.handleOrderCommand(toCommand(node, commandClass));
  }

  private CommandType commandType(final JsonNode node) {
    final var type = node.path("type").asText(null);
    if (type == null) {
      throw new IllegalArgumentException("Order command type is missing");
    }
    return CommandType.valueOf(type);
  }

  private <T> T toCommand(final JsonNode node, final Class<T> commandClass) throws Exception {
    return objectMapper.treeToValue(node, commandClass);
  }

  private void putRayId(final String rayId) {
    if (rayId != null) {
      MDC.put(Headers.X_RAY_ID, rayId);
    }
  }
}
