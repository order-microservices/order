package com.kasjan.order.service;

import com.kasjan.order.kafka.KafkaProducer;
import com.kasyan.common.Headers;
import com.kasyan.common.commands.GeneralOrderCommand;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;

@Singleton
@RequiredArgsConstructor
public class KafkaCommandProducerService {

  private final KafkaProducer kafkaProducer;

  public void sendCommand(final GeneralOrderCommand command) {
    kafkaProducer.send(command, MDC.get(Headers.X_RAY_ID));
  }
}
