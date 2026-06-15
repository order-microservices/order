package com.kasjan.order.kafka;

import com.kasjan.common.Topics;
import com.kasjan.common.commands.GeneralOrderCommand;
import com.kasjan.common.event.GeneralOrderEvent;
import io.micronaut.configuration.kafka.annotation.KafkaClient;
import io.micronaut.configuration.kafka.annotation.Topic;

@KafkaClient
public interface KafkaProducer {

  @Topic(Topics.PAYMENT_COMMAND)
  void sendPaymentCommand(GeneralOrderCommand command);

  @Topic(Topics.RESTAURANT_COMMAND)
  void sendRestaurantCommand(GeneralOrderCommand command);

  @Topic(Topics.COURIER_TOPIC)
  void sendCourierCommand(GeneralOrderCommand command);

  @Topic(Topics.ORDER_COMMAND)
  void sendOrderCommand(GeneralOrderCommand command);

  @Topic(Topics.ORDER_EVENT)
  void sendOrderEvent(GeneralOrderEvent event);
}
