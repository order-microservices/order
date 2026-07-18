package com.kasjan.order.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.kasjan.Scheduler;
import com.kasjan.flow.MicronautTransactionRunner;
import com.kasjan.order.task.WithTaskId;
import io.micronaut.context.annotation.Bean;
import io.micronaut.context.annotation.Factory;
import io.micronaut.context.annotation.Primary;
import io.micronaut.context.event.BeanCreatedEvent;
import io.micronaut.context.event.BeanCreatedEventListener;
import io.micronaut.core.annotation.NonNull;
import io.micronaut.data.connection.ConnectionOperations;
import io.micronaut.transaction.TransactionOperations;
import jakarta.inject.Singleton;
import java.sql.Connection;
import java.time.Clock;
import java.util.List;
import java.util.concurrent.Executors;

@Factory
public class CommonConfig {

  @Bean
  public ObjectMapper objectMapper() {
    return new ObjectMapper();
  }

  @Bean
  @Primary
  public Clock clock() {
    return Clock.systemUTC();
  }

  @Bean(preDestroy = "shutdown")
  public Scheduler scheduler(
      final TransactionOperations<Connection> transactionOperations,
      final ConnectionOperations<Connection> connectionOperations,
      final List<WithTaskId<?>> handlers
  ) {
    final var builder = new Scheduler.Builder();
    handlers.forEach(h -> builder.task(h.getTaskName(), h));
    return builder.connectionOperations(connectionOperations)
        .executor(Executors.newCachedThreadPool())
        .retryStrategy(new RetryStrategyImpl())
        .transactionRunner(new MicronautTransactionRunner(transactionOperations))
        .mapper(jacksonMapper())
        .build();
  }

  @Bean
  public JacksonMapper jacksonMapper() {
    ObjectMapper objectMapper = new ObjectMapper();
    objectMapper.registerModule(new JavaTimeModule());
    return new JacksonMapper(objectMapper);
  }

  @Singleton
  static class SchedulerInitializer implements BeanCreatedEventListener<Scheduler> {

    @Override
    public Scheduler onCreated(@NonNull final BeanCreatedEvent<Scheduler> event) {
      final var scheduler = event.getBean();
      scheduler.start();
      return scheduler;
    }
  }
}
