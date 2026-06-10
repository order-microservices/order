package com.kasjan.order.task;

import com.kasjan.flow.Finish;
import com.kasjan.flow.Handler;
import com.kasjan.model.Context;
import com.kasjan.order.repository.OrderRepository;
import io.micronaut.transaction.annotation.Transactional;
import jakarta.inject.Singleton;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Singleton
public class CheckRestaurantValidatedTask implements Handler<String> {

  private final OrderRepository orderRepository;

  public CheckRestaurantValidatedTask(final OrderRepository orderRepository) {
    this.orderRepository = orderRepository;
  }

  @Override
  @Transactional
  public Finish handle(final Context<String> context) {
    final var orderOpt = orderRepository.findByIdForUpdate(context.getData());
    if (orderOpt.isEmpty()) {
      log.warn("Order not found by id: {}", context.getData());
      return new Finish.Success();
    }
    final var order = orderOpt.get();

    //TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();

    return new Finish.Failed();
  }

  @Override
  public Class<String> dataClazz() {
    return String.class;
  }
}
