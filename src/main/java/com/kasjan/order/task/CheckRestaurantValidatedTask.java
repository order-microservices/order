package com.kasjan.order.task;

import com.kasjan.common.event.OrderEvent;
import com.kasjan.flow.Finish;
import com.kasjan.model.Context;
import com.kasjan.order.repository.OrderRepository;
import com.kasjan.common.model.OrderStatus;
import io.micronaut.context.BeanProvider;
import io.micronaut.transaction.annotation.Transactional;
import jakarta.inject.Singleton;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Singleton
public class CheckRestaurantValidatedTask extends AbstractOrderTask {

  private final OrderRepository orderRepository;
  private final BeanProvider<TaskScheduler> taskScheduler;

  public CheckRestaurantValidatedTask(
      final OrderRepository orderRepository,
      final BeanProvider<TaskScheduler> taskScheduler
  ) {
    this.orderRepository = orderRepository;
    this.taskScheduler = taskScheduler;
  }

  @Override
  @Transactional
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
      if (order.getStatus().isTerminal()) {
        log.info("Order {} finished with status {}", order.getId(), order.getStatus());
        return new Finish.Success();
      }
      if (order.getStatus() == OrderStatus.PAYMENT_AUTHORIZED) {
        log.info("Canceling order since restaurant didn't validate it");
        taskScheduler.get().sendEvent(
            OrderEvent.orderCancelRequested(
                UUID.randomUUID().toString(),
                orderId,
                order.getAccountId()
            ).withXRayId(data.getXRayId())
        );
      }

      return new Finish.Success();
    } finally {
      finish();
    }
  }

  @Override
  public Tasks getTask() {
    return Tasks.CHECK_RESTAURANT_VALIDATED;
  }
}
