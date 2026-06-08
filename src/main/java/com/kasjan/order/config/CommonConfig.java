package com.kasjan.order.config;

import com.kasjan.Scheduler;
import com.kasjan.order.task.CheckOrderPaymentAuthorizedTask;
import com.kasjan.order.task.Tasks;
import com.kasyan.common.commands.GeneralOrderCommand;
import com.kasyan.common.event.GeneralOrderEvent;
import java.time.Clock;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;
import javax.sql.DataSource;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.support.serializer.JsonSerializer;

@Configuration
public class CommonConfig {

  @Value("${spring.kafka.bootstrap-servers}")
  private String bootstrapServers;

  @Bean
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
  }

  @Bean
  public Clock clock() {
    return Clock.systemUTC();
  }

  @Bean(initMethod = "start", destroyMethod = "shutdown")
  public Scheduler scheduler(
      final DataSource dataSource,
      final CheckOrderPaymentAuthorizedTask checkOrderPaymentAuthorizedTask
  ) {
    final var builder = new Scheduler.Builder();
    return builder.dataSource(dataSource)
        .executor(Executors.newCachedThreadPool())
        .task(Tasks.CHECK_ORDER_PAYMENT_AUTHORIZED, checkOrderPaymentAuthorizedTask)
        .build();
  }
}
