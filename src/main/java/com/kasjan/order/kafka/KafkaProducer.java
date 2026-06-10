package com.kasjan.order.kafka;

import com.kasyan.common.Headers;
import com.kasyan.common.Topics;
import com.kasyan.common.commands.GeneralOrderCommand;
import io.micronaut.configuration.kafka.annotation.KafkaClient;
import io.micronaut.configuration.kafka.annotation.Topic;
import io.micronaut.http.annotation.Header;

@KafkaClient
public interface KafkaProducer {

  @Topic(Topics.PAYMENT_TOPIC)
  void sendPayment(GeneralOrderCommand command, @Header(Headers.X_RAY_ID) String rayId);

  @Topic(Topics.RESTAURANT_TOPIC)
  void sendRestaurant(GeneralOrderCommand command, @Header(Headers.X_RAY_ID) String rayId);

  @Topic(Topics.COURIER_TOPIC)
  void sendCourier(GeneralOrderCommand command, @Header(Headers.X_RAY_ID) String rayId);

}
