package com.kasjan.order.task;

import com.kasjan.common.event.OrderEvent;
import com.kasjan.flow.Finish;
import com.kasjan.model.Context;
import com.kasjan.order.repository.OrderAndOrderStatusRepository;
import com.kasjan.order.repository.OrderRepository;
import com.kasjan.common.model.OrderStatus;
import io.micronaut.context.BeanProvider;
import jakarta.inject.Singleton;
import java.time.Clock;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Singleton
public class CheckPaymentAuthorizedTask extends AbstractOrderTask {

  private final BeanProvider<TaskScheduler> taskScheduler;
  private final OrderRepository orderRepository;
  private final OrderAndOrderStatusRepository orderAndOrderStatusRepository;
  private final Clock clock;

  public CheckPaymentAuthorizedTask(
      final OrderRepository orderRepository,
      final OrderAndOrderStatusRepository orderAndOrderStatusRepository,
      final BeanProvider<TaskScheduler> taskScheduler,
      final Clock clock
  ) {
    this.orderRepository = orderRepository;
    this.orderAndOrderStatusRepository = orderAndOrderStatusRepository;
    this.taskScheduler = taskScheduler;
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
      if (order.getStatus().isTerminal()) {
        log.info("Order {} finished with status {}", orderId, order.getStatus());
        return new Finish.Success();
      }
      final var isPaymentAuthExists = orderAndOrderStatusRepository.isChainExists(order, OrderStatus.PAYMENT_AUTHORIZED);

      if (!isPaymentAuthExists) {
        log.info("Order {} not authorized. Request to cancel order will be sent.", orderId);
        taskScheduler.get().sendEvent(
            OrderEvent.orderCancelRequested(
                UUID.randomUUID().toString(),
                orderId,
                order.getAccountId(),
                clock.instant()
            ).withXRayId(data.getXRayId())
        );
        return new Finish.Success();
      }
      log.info("Order {} authorized. Ignoring", orderId);

      return new Finish.Success();
    } catch (final Exception e) {
      log.error("Failed to check order payment authorization", e);
      return new Finish.Failed();
    } finally {
      finish();
    }
  }

  @Override
  public Tasks getTask() {
    return Tasks.CHECK_ORDER_PAYMENT_AUTHORIZED;
  }
}
