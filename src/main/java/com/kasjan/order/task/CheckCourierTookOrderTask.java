package com.kasjan.order.task;

import com.kasjan.command.proto.Courier;
import com.kasjan.flow.Finish;
import com.kasjan.model.Context;
import com.kasjan.order.entity.Order;
import com.kasjan.order.entity.OrderStatusChain;
import com.kasjan.order.repository.OrderRepository;
import com.kasjan.order.repository.OrderStatusChainRepository;
import com.kasjan.common.model.OrderStatus;
import io.micronaut.context.BeanProvider;
import io.micronaut.transaction.annotation.Transactional;
import jakarta.inject.Singleton;
import java.time.Clock;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Singleton
public class CheckCourierTookOrderTask extends AbstractOrderTask {

  private final Clock clock;
  private final OrderRepository orderRepository;
  private final OrderStatusChainRepository orderStatusChainRepository;
  private final BeanProvider<TaskScheduler> taskScheduler;

  public CheckCourierTookOrderTask(
      final Clock clock,
      final OrderRepository orderRepository,
      final OrderStatusChainRepository orderStatusChainRepository,
      final BeanProvider<TaskScheduler> taskScheduler
  ) {
    this.clock = clock;
    this.orderRepository = orderRepository;
    this.orderStatusChainRepository = orderStatusChainRepository;
    this.taskScheduler = taskScheduler;
  }

  @Override
  @Transactional
  public Finish handle(final Context<OrderTask> context) {
    try {
      final var data = start(context);
      log.info("Checking if order {} has courier took order", data.getOrderId());
      final var orderId = data.getOrderId();
      final var orderOpt = orderRepository.findByIdForUpdate(orderId);
      if (orderOpt.isEmpty()) {
        log.warn("Order not found by id: {}", orderId);
        return new Finish.Success();
      }
      final var order = orderOpt.get();
      final var orderCourierId = order.getOrderCourierId();
      if (orderCourierId == null) {
        log.info("Order {} has no assigned courier", orderId);
        return new Finish.Success();
      }
      final OrderStatus status = order.getStatus();

      if (status == OrderStatus.MANUAL_REVIEW) {
        log.info("Order {} is in manual review", orderId);
        return new Finish.Success();
      }
      if (status.isTerminal()) {
        log.info("Order {} finished with status {}", orderId, status);
        return new Finish.Success();
      }
      if (status == OrderStatus.COURIER_TOOK_DELIVERY) {
        if (orderCourierId.equals(order.getOrderCourierId())) {
          log.info("Courier {} took order {}", order.getOrderCourierId(), orderId);
        } else {
          log.info("Courier changed. Ignoring");
        }

        return new Finish.Success();
      }

      if (order.getOrderCourierId() == null) {
        log.info("Courier has been unassigned the order {}", orderId);
        return new Finish.Failed();
      }
      if (status == OrderStatus.COURIER_ASSIGNED && orderCourierId.equals(order.getOrderCourierId())) { // didn't take in appropriate time
        log.info("Courier {} will be unassigned from order {}", order.getOrderCourierId(), orderId);
        unassignCourier(order, order.getOrderCourierId(), data.getXRayId());
        return new Finish.Success();
      }

      return new Finish.Failed();
    } finally {
      finish();
    }
  }

  private void unassignCourier(final Order order, final String courierId, final String xRayId) {
    orderRepository.unassignCourier(order.getId());

    final var orderStatusChain = new OrderStatusChain();
    orderStatusChain.setOrderId(order.getId());
    orderStatusChain.setStatus(OrderStatus.COURIER_UNASSIGNED);
    orderStatusChain.setCreatedAt(clock.instant());
    orderStatusChainRepository.save(orderStatusChain);

    final var command = Courier.UnassingCourierCommand.newBuilder()
        .setCommandId(UUID.randomUUID().toString())
        .setOrderId(order.getId())
        .setCourierId(courierId)
        .setType(com.kasjan.command.proto.Command.CommandType.UNASSIGN_COURIER);
    if (xRayId != null && !xRayId.isBlank()) {
      command.setXRayId(xRayId);
    }
    taskScheduler.get().sendUnassingCourierCommand(command.build());
  }

  @Override
  public Tasks getTask() {
    return Tasks.CHECK_COURIER_TOOK_ORDER;
  }
}
