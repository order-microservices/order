package com.kasjan.order;

import com.kasjan.Scheduler;
import com.kasjan.flow.MicronautTransactionRunner;
import com.kasjan.order.config.JacksonMapper;
import com.kasjan.order.repository.OrderRepository;
import io.micronaut.context.annotation.Bean;
import io.micronaut.context.annotation.Factory;
import io.micronaut.context.annotation.Replaces;
import io.micronaut.context.annotation.Requires;
import io.micronaut.data.connection.ConnectionOperations;
import io.micronaut.transaction.TransactionOperations;
import java.sql.Connection;
import java.time.Duration;
import java.util.concurrent.Executors;

@Factory
@Requires(env = SchedulerTransactionTest.ENV)
public class SchedulerTransactionTestBeans {

  @Bean(preDestroy = "shutdown")
  @Replaces(value = Scheduler.class/*, named = "check-event-scheduler"*/)
  public Scheduler customScheduler(
      final ConnectionOperations<Connection> connectionOperations,
      final OrderRepository orderRepository,
      final TransactionOperations<Connection> transactionOperations,
      final JacksonMapper jacksonMapper
  ) {
    return Scheduler.builder()
        .connectionOperations(connectionOperations)
        .transactionRunner(new MicronautTransactionRunner(transactionOperations))
        .executor(Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors()))
        .task(
            "custom-task",
            new SchedulerTransactionTest.TestSchedulerTask(orderRepository)
        )
        .retryStrategy(task -> Duration.ofSeconds(30).toMillis())
        .mapper(jacksonMapper)
        .build();
  }
}
