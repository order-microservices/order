package com.kasjan.order.kafka;

import com.kasjan.common.Topics;
import com.kasjan.common.event.OrderEvent;
import io.micronaut.configuration.kafka.annotation.KafkaClient;
import io.micronaut.configuration.kafka.annotation.Topic;
import org.apache.kafka.clients.producer.RecordMetadata;

@KafkaClient(
    maxBlock = "5s",
    acks = KafkaClient.Acknowledge.ALL
)
public interface KafkaProducer {

  @Topic(Topics.ORDER_EVENT)
  RecordMetadata sendOrderEvent(OrderEvent event);
}
