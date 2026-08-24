package com.kasjan.order.task;

import com.kasjan.common.event.OrderEvent;
import com.kasjan.flow.Finish;
import com.kasjan.model.Context;
import com.kasjan.order.repository.OrderRepository;
import com.kasjan.common.model.OrderStatus;
import com.kasjan.order.saga.Outbox;
import io.micronaut.context.BeanProvider;
import jakarta.inject.Singleton;
import java.time.Clock;
import java.time.Duration;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Singleton
public class CheckOrderPaymentVoidedTask extends AbstractOrderTask {

  private final OrderRepository orderRepository;
  private final BeanProvider<Outbox> outbox;
  private final Clock clock;

  public CheckOrderPaymentVoidedTask(
      final OrderRepository orderRepository,
      final BeanProvider<Outbox> outbox,
      final Clock clock
  ) {
    this.orderRepository = orderRepository;
    this.outbox = outbox;
    this.clock = clock;

  }

  @Override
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
      if (order.getStatus().isTerminal() || order.getStatus() == OrderStatus.PAYMENT_VOIDED) {
        return new Finish.Success();
      }

      if (order.getStatus() == OrderStatus.PAYMENT_AUTHORIZED && context.getRetries() > 3) {
        outbox.get().sendEvent(
            OrderEvent.manualReviewRequested(orderId, order.getAccountId(), data.getXRayId(), clock.instant(), order.getCreatedAt())
        );
        return new Finish.Success();
      }

      log.info("Order {} payment is not voided yet. Status: {}", orderId, order.getStatus());
      return new Finish.Reschedule(context.getShift().multipliedBy(2));
    } finally {
      finish();
    }
  }

  @Override
  public Tasks getTask() {
    return Tasks.CHECK_ORDER_PAYMENT_VOIDED;
  }
}
