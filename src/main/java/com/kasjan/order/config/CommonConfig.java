package com.kasjan.order.config;

import com.kasjan.Scheduler;
import com.kasjan.order.task.CheckOrderPaymentAuthorizedTask;
import com.kasjan.order.task.CheckRestaurantValidatedTask;
import com.kasjan.order.task.Tasks;
import com.kasyan.common.commands.GeneralOrderCommand;
import com.kasyan.common.event.GeneralOrderEvent;
import io.micronaut.context.annotation.Bean;
import io.micronaut.context.annotation.Factory;
import io.micronaut.context.annotation.Value;
import io.micronaut.context.event.BeanCreatedEvent;
import io.micronaut.context.event.BeanCreatedEventListener;
import io.micronaut.core.annotation.NonNull;
import jakarta.inject.Singleton;
import java.time.Clock;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;
import javax.sql.DataSource;

@Factory
public class CommonConfig {

  @Value("${spring.kafka.bootstrap-servers}")
  private String bootstrapServers;

  /*@Bean
  public ProducerFactory<String, GeneralOrderEvent> orderEventsProducerFactory() {
    return defaultKafkaProducerFactory();
  }

  @Bean
  public ProducerFactory<String, GeneralOrderCommand> orderCommandsProducerFactory() {
    return defaultKafkaProducerFactory();
  }

  private <T> DefaultKafkaProducerFactory<String, T>  defaultKafkaProducerFactory() {
    final Map<String, Object> configProps = new HashMap<>();
    configProps.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
    configProps.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
    configProps.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, JsonSerializer.class);
    return new DefaultKafkaProducerFactory<>(configProps);
  }

  @Bean
  public KafkaTemplate<String, GeneralOrderEvent> orderEventKafkaTemplate() {
    return new KafkaTemplate<>(orderEventsProducerFactory());
  }

  @Bean
  public KafkaTemplate<String, GeneralOrderCommand> orderCommandKafkaTemplate() {
    return new KafkaTemplate<>(orderCommandsProducerFactory());
  }*/

  @Bean
  public Clock clock() {
    return Clock.systemUTC();
  }

  @Bean(preDestroy = "shutdown")
  public Scheduler scheduler(
      final DataSource dataSource,
      final CheckOrderPaymentAuthorizedTask checkOrderPaymentAuthorizedTask,
      final CheckRestaurantValidatedTask checkRestaurantValidatedTask
  ) {
    final var builder = new Scheduler.Builder();
    return builder.dataSource(dataSource)
        .executor(Executors.newCachedThreadPool())
        .task(Tasks.CHECK_ORDER_PAYMENT_AUTHORIZED, checkOrderPaymentAuthorizedTask)
        .task(Tasks.CHECK_RESTAURANT_VALIDATED, checkRestaurantValidatedTask)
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
}
