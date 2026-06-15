package com.kasjan.order.kafka;

import com.kasjan.common.Headers;
import com.kasjan.common.Topics;
import com.kasjan.common.commands.GeneralOrderCommand;
import com.kasjan.common.event.GeneralOrderEvent;
import io.micronaut.configuration.kafka.annotation.KafkaClient;
import io.micronaut.configuration.kafka.annotation.Topic;
import io.micronaut.messaging.annotation.MessageHeader;

@KafkaClient
public interface KafkaProducer {

  @Topic(Topics.PAYMENT_COMMAND)
  void sendPaymentCommand(GeneralOrderCommand command, @MessageHeader(Headers.X_RAY_ID) String rayId); // TODO: !!!

  @Topic(Topics.RESTAURANT_COMMAND)
  void sendRestaurantCommand(GeneralOrderCommand command, @MessageHeader(Headers.X_RAY_ID) String rayId);

  @Topic(Topics.COURIER_TOPIC)
  void sendCourierCommand(GeneralOrderCommand command, @MessageHeader(Headers.X_RAY_ID) String rayId);

  @Topic(Topics.ORDER_COMMAND)
  void sendOrderCommand(GeneralOrderCommand command, @MessageHeader(Headers.X_RAY_ID) String rayId);

  @Topic(Topics.ORDER_EVENT)
  void sendOrderEvent(GeneralOrderEvent event, @MessageHeader(Headers.X_RAY_ID) String rayId);
}
