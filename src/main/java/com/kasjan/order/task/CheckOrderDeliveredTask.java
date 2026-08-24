package com.kasjan.order.task;

import com.kasjan.common.event.OrderEvent;
import com.kasjan.flow.Finish;
import com.kasjan.model.Context;
import com.kasjan.order.repository.OrderRepository;
import io.micronaut.context.BeanProvider;
import io.micronaut.transaction.annotation.Transactional;
import jakarta.inject.Singleton;
import java.time.Clock;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Singleton
public class CheckOrderDeliveredTask extends AbstractOrderTask {

  private final OrderRepository orderRepository;
  private final BeanProvider<TaskScheduler> taskScheduler;
  private final Clock clock;

  public CheckOrderDeliveredTask(
      final OrderRepository orderRepository,
      final BeanProvider<TaskScheduler> taskScheduler,
      final Clock clock
  ) {
    this.orderRepository = orderRepository;
    this.taskScheduler = taskScheduler;
    this.clock = clock;
  }

  @Override
  @Transactional(readOnly = true)
  public Finish handle(final Context<OrderTask> context) {
    try {
      final var data = start(context);
      final var orderId = data.getOrderId();
      final var orderOpt = orderRepository.findByIdForUpdate(orderId);
      if (orderOpt.isEmpty()) {
        return new Finish.Success();
      }
      final var order = orderOpt.get();
      if (order.getStatus().isTerminal()) {
        log.info("Order {} finished with status {}", orderId, order.getStatus());
        return new Finish.Success();
      }
      taskScheduler.get().sendEvent(
          OrderEvent.manualReviewRequested(
              order.getId(),
              order.getAccountId(),
              data.getXRayId(),
              clock.instant(),
              order.getCreatedAt()
          )
      );

      return new Finish.Success();
    } finally {
      finish();
    }
  }

  @Override
  public Tasks getTask() {
    return Tasks.CHECK_ORDER_DELIVERED;
  }
}
