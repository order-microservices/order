package com.kasjan.order.service;

import com.kasjan.order.kafka.KafkaProducer;
import com.kasyan.common.Headers;
import com.kasyan.common.commands.CommandType;
import com.kasyan.common.commands.GeneralOrderCommand;
import jakarta.inject.Singleton;
import org.slf4j.MDC;

@Singleton
public class KafkaCommandProducerService {

  private final KafkaProducer kafkaProducer;

  public KafkaCommandProducerService(final KafkaProducer kafkaProducer) {
    this.kafkaProducer = kafkaProducer;
  }

  public void sendCommand(final GeneralOrderCommand command) {
    final var rayId = MDC.get(Headers.X_RAY_ID);
    if (command.getType() == CommandType.VALIDATE_PAYMENT) {
      kafkaProducer.sendPayment(command, rayId);
    } else if (command.getType() == CommandType.CHECK_RESTAURANT_AVAILABILITY) {
      kafkaProducer.sendRestaurant(command, rayId);
    } else if (command.getType() == CommandType.FIND_COURIER) {
      kafkaProducer.sendCourier(command, rayId);
    } else {
      throw new IllegalArgumentException("Unsupported command type: " + command.getType());
    }
  }
}
