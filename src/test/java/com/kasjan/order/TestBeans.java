package com.kasjan.order;

import com.kasjan.order.kafka.KafkaProducer;
import io.micronaut.context.annotation.Factory;
import io.micronaut.context.annotation.Replaces;
import io.micronaut.context.annotation.Requires;
import jakarta.inject.Singleton;

import static org.mockito.Mockito.mock;

@Factory
@Requires(env = "test")
class TestBeans {

  @Singleton
  @Replaces(KafkaProducer.class)
  KafkaProducer kafkaProducer() {
    return mock(KafkaProducer.class);
  }
}
