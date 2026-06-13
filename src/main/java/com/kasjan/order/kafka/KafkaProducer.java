package com.kasjan.order.kafka;

import com.kasyan.common.Headers;
import com.kasyan.common.Topics;
import com.kasyan.common.commands.GeneralOrderCommand;
import com.kasyan.common.event.GeneralOrderEvent;
import io.micronaut.configuration.kafka.annotation.KafkaClient;
import io.micronaut.configuration.kafka.annotation.Topic;
import io.micronaut.http.annotation.Header;

@KafkaClient
public interface KafkaProducer {

  @Topic(Topics.PAYMENT_COMMAND)
  void sendPaymentCommand(GeneralOrderCommand command, @Header(Headers.X_RAY_ID) String rayId); // TODO: !!!

  @Topic(Topics.RESTAURANT_COMMAND)
  void sendRestaurantCommand(GeneralOrderCommand command, @Header(Headers.X_RAY_ID) String rayId);

  @Topic(Topics.COURIER_TOPIC)
  void sendCourierCommand(GeneralOrderCommand command, @Header(Headers.X_RAY_ID) String rayId);

  @Topic(Topics.ORDER_COMMAND)
  void sendOrderCommand(GeneralOrderCommand command, @Header(Headers.X_RAY_ID) String rayId);

  @Topic(Topics.ORDER_EVENT)
  void sendOrderEvent(GeneralOrderEvent event, @Header(Headers.X_RAY_ID) String rayId);
}
