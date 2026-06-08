package com.kasjan.order.service;

import com.kasyan.common.Headers;
import com.kasyan.common.Topics;
import com.kasyan.common.commands.CheckRestaurantAvailabilityCommand;
import com.kasyan.common.commands.FindCourierCommand;
import com.kasyan.common.commands.GeneralOrderCommand;
import com.kasyan.common.commands.ValidatePaymentCommand;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.header.internals.RecordHeader;
import org.slf4j.MDC;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class KafkaCommandProducerService {
  private final KafkaTemplate<String, GeneralOrderCommand> orderCommandKafkaTemplate;

  public void sendCommand(final ValidatePaymentCommand command) {
    final var record = record(command, Topics.RESTAURANT_TOPIC);

    orderCommandKafkaTemplate.send(record);
  }

  public void sendCommand(final CheckRestaurantAvailabilityCommand command) {
    final var record = record(command, Topics.RESTAURANT_TOPIC);

    orderCommandKafkaTemplate.send(record);
  }

  public void sendCommand(final FindCourierCommand command) {
    final var record = record(command, Topics.RESTAURANT_TOPIC);

    orderCommandKafkaTemplate.send(record);
  }

  private ProducerRecord<String, GeneralOrderCommand> record(final GeneralOrderCommand command, final String topic) {
    return new ProducerRecord<>(
        topic,
        null,
        null,
        null,
        command,
        List.of(new RecordHeader(Headers.X_RAY_ID, MDC.get(Headers.X_RAY_ID).getBytes()))
    );
  }
}
