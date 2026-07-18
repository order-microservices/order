package com.kasjan.order;

import com.kasjan.Scheduler;
import com.kasjan.common.model.OrderStatus;
import com.kasjan.flow.Finish;
import com.kasjan.flow.Handler;
import com.kasjan.flow.MicronautTransactionRunner;
import com.kasjan.model.Context;
import com.kasjan.order.entity.Order;
import com.kasjan.order.kafka.KafkaProducer;
import com.kasjan.order.repository.OrderRepository;
import com.kasjan.order.task.Tasks;
import io.micronaut.context.annotation.Bean;
import io.micronaut.data.connection.ConnectionOperations;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import io.micronaut.context.annotation.Factory;
import io.micronaut.context.annotation.Replaces;
import io.micronaut.transaction.TransactionOperations;
import io.micronaut.transaction.annotation.Transactional;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.Executors;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.mock;

@Slf4j
@Factory
@MicronautTest(transactional = false)
public class SchedulerTransactionTest {
  @Inject
  private TestTransaction testTransaction;
  @Inject
  private ConnectionOperations<Connection> connectionOperations;
  @Inject
  private OrderRepository orderRepository;
  @Inject
  private Scheduler customScheduler;
  @Inject
  private TransactionOperations<Connection> transactionOperations;

  public static final String ORDER_ID = "order-id";

  @AfterEach
  public void afterEach() {
    removeTasks();
    removeOrders();
  }

  @Factory
  static class TestBeans {
    @Singleton
    @Replaces(KafkaProducer.class)
    KafkaProducer kafkaProducer() {
      return mock(KafkaProducer.class);
    }
  }

  @Test
  public void test() throws Exception {
    try {
      testTransaction.run(true);
    } catch (Exception e) {
      log.error("Error", e);
    }
    final var ordersCount = connectionOperations.executeRead(status -> {
      final var connection = status.getConnection();
      try {
        final var statement = connection.prepareStatement("SELECT count(*) FROM orders");
        final var resultSet = statement.executeQuery();
        resultSet.next();
        return resultSet.getLong(1);
      } catch (SQLException e) {
        throw new RuntimeException(e);
      }
    });
    Assertions.assertEquals(0, ordersCount);
    final var tasksCount = connectionOperations.executeRead(status -> {
      final var connection = status.getConnection();
      try {
        final var statement = connection.prepareStatement("SELECT count(*) FROM task");
        final var resultSet = statement.executeQuery();
        resultSet.next();
        return resultSet.getLong(1);
      } catch (SQLException e) {
        throw new RuntimeException(e);
      }
    });
    Assertions.assertEquals(0, tasksCount);
  }

  @Test
  public void testSchedulerTaskRunningInTransaction() throws Exception {
    writeOrder();

    customScheduler.schedule(
        "custom-task",
        ORDER_ID,
        ORDER_ID,
        Duration.ofSeconds(1)
    );

    Thread.sleep(3_000);

    final var status = transactionOperations.executeWrite(connection -> orderRepository.findByIdForUpdate(ORDER_ID).get().getStatus());
    Assertions.assertEquals(OrderStatus.NEW, status);
  }



  @Bean(preDestroy = "shutdown")
  @Replaces(value = Scheduler.class/*, named = "check-event-scheduler"*/)
  public Scheduler customScheduler(
      final ConnectionOperations<Connection> connectionOperations,
      final OrderRepository orderRepository,
      final TransactionOperations<Connection> transactionOperations
  ) {
    final var scheduler = Scheduler.builder()
        .connectionOperations(connectionOperations)
        .transactionRunner(new MicronautTransactionRunner(transactionOperations))
        .executor(Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors()))
        .task(
            "custom-task",
            new TestSchedulerTask(orderRepository)
        )
        .retryStrategy(task -> Duration.ofSeconds(30).toMillis())
        .build();
    scheduler.start();
    return scheduler;
  }

  static class TestSchedulerTask implements Handler<String> {

    private final OrderRepository orderRepository;

    TestSchedulerTask(final OrderRepository orderRepository) {
      this.orderRepository = orderRepository;
    }

    @Override
    public Finish handle(final Context<String> context) {
      final var orderId = context.getData();
      orderRepository.updateStatus(orderId, OrderStatus.CANCELED);

      if (true) {
        throw new RuntimeException("test");
      }

      return Finish.SUCCESS;
    }

    @Override
    public Class<String> dataClazz() {
      return String.class;
    }
  }

  @Singleton
  public static class TestTransaction {
    private final Scheduler scheduler;
    private final OrderRepository orderRepository;

    public TestTransaction(final Scheduler scheduler, final OrderRepository orderRepository) {
      this.scheduler = scheduler;
      this.orderRepository = orderRepository;
    }

    @Transactional
    public void run(final boolean fail) throws Exception {
      final var order = new Order();
      order.setId(ORDER_ID);
      order.setAccountId("account-id");
      order.setStatus(OrderStatus.NEW);
      order.setAmount(100.0);
      order.setCurrency("USD");
      order.setRestaurantId("restaurant-id");
      order.setCreatedAt(Instant.now());

      orderRepository.save(order);
      scheduler.schedule(
          Tasks.CHECK_ORDER_PAYMENT_AUTHORIZED.getName(), order.getId(), order.getId(),
          Duration.ofSeconds(60)
      );
      if (fail) {
        throw new RuntimeException("test");
      }
    }
  }

  private void removeOrders() {
    connectionOperations.executeWrite(cs -> {
      final var connection = cs.getConnection();
      try {
        connection.prepareStatement("delete from orders").executeUpdate();
      } catch (SQLException e) {
        throw new RuntimeException(e);
      }
      return null;
    });
  }

  private void removeTasks() {
    connectionOperations.executeWrite(cs -> {
      final var connection = cs.getConnection();
      try {
        connection.prepareStatement("delete from task").executeUpdate();
      } catch (SQLException e) {
        throw new RuntimeException(e);
      }
      return null;
    });
  }

  private void writeOrder() {
    connectionOperations.executeWrite(status -> {
      final var connection = status.getConnection();

      try (final var statement = connection.prepareStatement("""
      INSERT INTO orders(
          id,
          user_id,
          status,
          amount,
          currency,
          restaurant_id,
          created_at
      )
      VALUES (?, ?, ?, ?, ?, ?, ?)
      """)) {

        statement.setString(1, ORDER_ID);
        statement.setString(2, "account-id");
        statement.setString(3, OrderStatus.NEW.name());
        statement.setDouble(4, 100.0);
        statement.setString(5, "USD");
        statement.setString(6, "restaurant-id");
        statement.setTimestamp(7, Timestamp.from(Instant.now()));
        statement.executeUpdate();

        return null;
      } catch (SQLException e) {
        throw new RuntimeException(e);
      }
    });
  }
}
