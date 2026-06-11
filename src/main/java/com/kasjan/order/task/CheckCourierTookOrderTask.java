package com.kasjan.order.task;

import com.kasjan.flow.Finish;
import com.kasjan.flow.Handler;
import com.kasjan.model.Context;
import com.kasjan.order.entity.Order;
import com.kasjan.order.entity.OrderCourier;
import com.kasjan.order.repository.OrderCourierRepository;
import com.kasjan.order.repository.OrderRepository;
import com.kasjan.order.service.KafkaCommandProducerService;
import com.kasyan.common.commands.UnassingCourierCommand;
import com.kasyan.common.model.OrderStatus;
import io.micronaut.transaction.annotation.Transactional;
import jakarta.inject.Singleton;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Singleton
public class CheckCourierTookOrderTask implements Handler<String> {

  private final OrderRepository orderRepository;
  private final OrderCourierRepository orderCourierRepository;
  private final KafkaCommandProducerService commandProducerService;

  public CheckCourierTookOrderTask(
      final OrderRepository orderRepository,
      final OrderCourierRepository orderCourierRepository,
      final KafkaCommandProducerService commandProducerService
  ) {
    this.orderRepository = orderRepository;
    this.orderCourierRepository = orderCourierRepository;
    this.commandProducerService = commandProducerService;
  }

  @Override
  @Transactional
  public Finish handle(final Context<String> context) {
    final var orderCourierId = context.getData();
    final var orderCourierOpt = orderCourierRepository.findByIdForUpdate(orderCourierId);
    if (orderCourierOpt.isEmpty()) {
      log.warn("OrderCourier not found by id: {}", orderCourierId);
      return new Finish.Success();
    }
    final OrderCourier orderCourier = orderCourierOpt.get();
    final var orderId = orderCourier.getOrderId();
    final var orderOpt = orderRepository.findByIdForUpdate(orderId);
    if (orderOpt.isEmpty()) {
      log.warn("Order not found by id: {}", context.getData());
      return new Finish.Success();
    }
    final var order = orderOpt.get();
    final OrderStatus status = order.getStatus();

    if (status == OrderStatus.MANUAL_REVIEW) {
      log.info("Order {} is in manual review", orderId);
      return new Finish.Success();
    }
    if (status.isTerminal()) {
      log.info("Order {} finished with status {}", orderId, status);
      return new Finish.Success();
    }
    if (status == OrderStatus.COURIER_TOOK_DELIVERY && orderCourierId.equals(order.getOrderCourierId())) {
      log.info("Courier {} took order {}", orderCourier.getCourierId(), orderId);
      return new Finish.Success();
    }
    if (!orderCourier.isAssigned()) {
      log.info("Courier has been unassigned the order {}", orderId);
      return new Finish.Success();
    }
    if (status == OrderStatus.COURIER_ASSIGNED) { // didn't take in appropriate time
      log.info("Courier {} will be unassigned from order {}", orderCourier.getCourierId(), orderId);
      unassignCourier(order);
      return new Finish.Success();
    }

    return new Finish.Success();
  }

  @Override
  public Class<String> dataClazz() {
    return String.class;
  }

  private void unassignCourier(final Order order) {
    orderRepository.unassignCourier(order.getId());
    orderCourierRepository.unassignCourier(order.getOrderCourierId());
    commandProducerService.sendCommand(
        new UnassingCourierCommand(order.getId())
    );
  }
}
