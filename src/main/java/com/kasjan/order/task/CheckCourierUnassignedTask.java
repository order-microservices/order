package com.kasjan.order.task;

import com.kasjan.flow.Finish;
import com.kasjan.model.Context;
import com.kasjan.order.repository.OrderRepository;
import com.kasjan.common.model.OrderStatus;
import io.micronaut.transaction.annotation.Transactional;
import jakarta.inject.Singleton;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Singleton
public class CheckCourierUnassignedTask extends AbstractOrderTask { // TODO: what to do here?

  private final OrderRepository orderRepository;

  public CheckCourierUnassignedTask(final OrderRepository orderRepository) {
    this.orderRepository = orderRepository;
  }

  @Override
  @Transactional(readOnly = true)
  public Finish handle(final Context<OrderTask> context) {
    try {
      final var data = start(context);
      final var orderId = data.getOrderId();
      final var orderOpt = orderRepository.findByIdForUpdate(orderId);
      if (orderOpt.isEmpty()) {
        log.warn("Order not found by id: {}", orderId);
        return new Finish.Success();
      }

      final var order = orderOpt.get();
      if (order.getStatus().isTerminal() || order.getStatus() == OrderStatus.COURIER_UNASSIGNED) {
        return new Finish.Success();
      }

      log.info("Order {} courier is not unassigned yet. Status: {}", orderId, order.getStatus());
      return new Finish.Failed();
    } finally {
      finish();
    }
  }

  @Override
  public Tasks getTask() {
    return Tasks.CHECK_COURIER_UNASSIGNED;
  }
}
