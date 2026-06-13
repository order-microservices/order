package com.kasjan.order.task;

import com.kasjan.flow.Finish;
import com.kasjan.flow.Handler;
import com.kasjan.model.Context;
import com.kasjan.order.repository.OrderRepository;
import com.kasjan.order.service.KafkaCommandProducerService;
import com.kasyan.common.commands.CancelOrderCommand;
import com.kasyan.common.model.OrderStatus;
import io.micronaut.transaction.annotation.Transactional;
import jakarta.inject.Singleton;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Singleton
public class CheckRestaurantValidatedTask implements Handler<CheckRestaurantValidatedTask.Data> {

  private final OrderRepository orderRepository;
  private final KafkaCommandProducerService commandProducerService;

  public CheckRestaurantValidatedTask(
      final OrderRepository orderRepository,
      final KafkaCommandProducerService commandProducerService
  ) {
    this.orderRepository = orderRepository;
    this.commandProducerService = commandProducerService;
  }

  @Override
  @Transactional
  public Finish handle(final Context<Data> context) {
    final var data = context.getData();
    final var restaurantId = data.restaurantId();
    final var orderId = data.orderId();
    final var orderOpt = orderRepository.findByIdForUpdate(orderId);
    if (orderOpt.isEmpty()) {
      log.warn("Order not found by id: {}", orderId);
      return new Finish.Success();
    }
    final var order = orderOpt.get();
    if (order.getStatus().isTerminal()) {
      log.info("Order {} finished with status {}", order.getId(), order.getStatus());
      return new Finish.Success();
    }
    if (order.getStatus() == OrderStatus.RESTAURANT_CHECKED) {
      if (restaurantId.equals(order.getRestaurantId())) {
        // cancel order
        log.info("Canceling order since restaurant didn't validate it");
        commandProducerService.sendCommand(new CancelOrderCommand(orderId, "Restaurant didn't validate order"));
      } else {
        log.info("Restaurant changed. Ignoring");
      }
    }

    //TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();

    return new Finish.Failed();
  }

  @Override
  public Class<Data> dataClazz() {
    return Data.class;
  }

  public record Data(String orderId, String restaurantId) {
  }
}
