package com.kasjan.order.service;

import com.kasjan.order.kafka.KafkaProducer;
import com.kasyan.common.Headers;
import com.kasyan.common.commands.GeneralOrderCommand;
import jakarta.inject.Singleton;
import org.slf4j.MDC;

@Singleton
public class KafkaCommandProducerService { // TODO: remove and only kafka producer ?

  private final KafkaProducer kafkaProducer;

  public KafkaCommandProducerService(final KafkaProducer kafkaProducer) {
    this.kafkaProducer = kafkaProducer;
  }

  public void sendCommand(final GeneralOrderCommand command) { // TODO: order command! rename
    final var rayId = MDC.get(Headers.X_RAY_ID);
    switch (command.getType()) {
      case VALIDATE_PAYMENT:
        kafkaProducer.sendPaymentCommand(command, rayId);
        break;
      case CHECK_RESTAURANT_AVAILABILITY:
        kafkaProducer.sendRestaurantCommand(command, rayId);
        break;
      case ASSIGN_COURIER:
      case UNASSIGN_COURIER:
        kafkaProducer.sendCourierCommand(command, rayId);
        break;
      default:
        throw new IllegalArgumentException("Unsupported command type: " + command.getType());
    }
  }
}
