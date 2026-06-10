package com.kasjan.order.service;

import com.kasjan.Scheduler;
import com.kasjan.order.entity.Order;
import com.kasjan.order.entity.OrderStatusChain;
import com.kasjan.order.model.OrderDto;
import com.kasjan.order.repository.OrderRepository;
import com.kasjan.order.repository.OrderStatusChainRepository;
import com.kasjan.order.task.Tasks;
import com.kasyan.common.commands.ValidatePaymentCommand;
import com.kasyan.common.model.OrderStatus;
import jakarta.inject.Singleton;
import java.time.Clock;
import java.time.Duration;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Singleton
public class OrderService {

  private final KafkaCommandProducerService kafkaProducerService;
  private final OrderRepository orderRepository;
  private final OrderStatusChainRepository orderStatusChainRepository;
  private final Clock clock;
  private final Scheduler scheduler;

  public OrderService(
      final KafkaCommandProducerService kafkaProducerService,
      final OrderRepository orderRepository,
      final OrderStatusChainRepository orderStatusChainRepository,
      final Clock clock,
      final Scheduler scheduler
  ) {
    this.kafkaProducerService = kafkaProducerService;
    this.orderRepository = orderRepository;
    this.orderStatusChainRepository = orderStatusChainRepository;
    this.clock = clock;
    this.scheduler = scheduler;
  }

  public OrderDto create(final OrderDto orderDto) {
    // TODO: validate
    // TODO: save into DB
    // TODO: send into topic
    final var order = new Order();
    final String id = UUID.randomUUID().toString();
    log.info("New order with id {}", id);
    order.setId(id);
    order.setUserId(orderDto.getUserId());
    order.setStatus(OrderStatus.NEW);
    order.setAmount(orderDto.getAmount());
    order.setCurrency(orderDto.getCurrency());
    order.setRestaurantId(orderDto.getRestaurantId());
    order.setCreatedAt(clock.instant());
    orderRepository.save(order);

    final var orderStatusChain = new OrderStatusChain();
    orderStatusChain.setOrderId(id);
    orderStatusChain.setStatus(order.getStatus());
    orderStatusChain.setCreatedAt(order.getCreatedAt());
    orderStatusChainRepository.save(orderStatusChain);

    final var command = new ValidatePaymentCommand(
        id,
        orderDto.getUserId(),
        order.getAmount()
    );
    kafkaProducerService.sendCommand(command);
    orderDto.setId(id);
    orderDto.setStatus(OrderStatus.NEW);
    scheduleCheckPaymentAuthorizedTask(order.getId());

    return orderDto;
  }

  private void scheduleCheckPaymentAuthorizedTask(final String orderId) {
    scheduler.schedule(
        Tasks.CHECK_ORDER_PAYMENT_AUTHORIZED,
        orderId,
        orderId,
        Duration.ofSeconds(30)
    );
  }
}
