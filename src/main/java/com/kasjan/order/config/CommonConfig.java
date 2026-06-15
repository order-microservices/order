package com.kasjan.order.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kasjan.Scheduler;
import com.kasjan.order.task.CheckCourierAssignedTask;
import com.kasjan.order.task.CheckCourierUnassignedTask;
import com.kasjan.order.task.CheckCourierTookOrderTask;
import com.kasjan.order.task.CheckOrderCancelledTask;
import com.kasjan.order.task.CheckOrderDeliveredTask;
import com.kasjan.order.task.CheckPaymentAuthorizedTask;
import com.kasjan.order.task.CheckOrderPaymentVoidedTask;
import com.kasjan.order.task.CheckRestaurantValidatedTask;
import com.kasjan.order.task.Tasks;
import io.micronaut.context.annotation.Bean;
import io.micronaut.context.annotation.Factory;
import io.micronaut.context.annotation.Primary;
import io.micronaut.context.event.BeanCreatedEvent;
import io.micronaut.context.event.BeanCreatedEventListener;
import io.micronaut.core.annotation.NonNull;
import io.micronaut.data.connection.ConnectionOperations;
import jakarta.inject.Singleton;
import java.sql.Connection;
import java.time.Clock;
import java.util.concurrent.Executors;
import org.apache.kafka.clients.producer.KafkaProducer;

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
      final ConnectionOperations<Connection> connectionOperations,
      final CheckPaymentAuthorizedTask checkPaymentAuthorizedTask,
      final CheckRestaurantValidatedTask checkRestaurantValidatedTask,
      final CheckCourierAssignedTask checkCourierAssignedTask,
      final CheckCourierUnassignedTask checkCourierUnassignedTask,
      final CheckCourierTookOrderTask checkCourierTookOrderTask,
      final CheckOrderDeliveredTask checkOrderDeliveredTask,
      final CheckOrderCancelledTask checkOrderCancelledTask,
      final CheckOrderPaymentVoidedTask checkOrderPaymentVoidedTask
  ) {
    final var builder = new Scheduler.Builder();
    return builder.connectionOperations(connectionOperations)
        .executor(Executors.newCachedThreadPool())
        .task(Tasks.CHECK_ORDER_PAYMENT_AUTHORIZED,
              checkPaymentAuthorizedTask
        )
        .task(Tasks.CHECK_RESTAURANT_VALIDATED, checkRestaurantValidatedTask)
        .task(Tasks.CHECK_COURIER_ASSIGNED, checkCourierAssignedTask)
        .task(Tasks.CHECK_COURIER_UNASSIGNED, checkCourierUnassignedTask)
        .task(Tasks.CHECK_COURIER_TOOK_ORDER, checkCourierTookOrderTask)
        .task(Tasks.CHECK_ORDER_DELIVERED, checkOrderDeliveredTask)
        .task(Tasks.CHECK_ORDER_CANCELLED, checkOrderCancelledTask)
        .task(Tasks.CHECK_ORDER_PAYMENT_VOIDED, checkOrderPaymentVoidedTask)
        .build();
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

  static class KafkaProducerInitializer implements BeanCreatedEventListener<KafkaProducer> {
    @Override
    public KafkaProducer onCreated(@NonNull final BeanCreatedEvent<KafkaProducer> event) {
      final var kafkaProducer = event.getBean();

      return null;
    }
  }
}
