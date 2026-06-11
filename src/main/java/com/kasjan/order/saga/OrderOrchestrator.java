package com.kasjan.order.saga;

import com.kasjan.Scheduler;
import com.kasjan.order.entity.Order;
import com.kasjan.order.entity.OrderCourier;
import com.kasjan.order.entity.OrderStatusChain;
import com.kasjan.order.repository.OrderCourierRepository;
import com.kasjan.order.repository.OrderDishRepository;
import com.kasjan.order.repository.OrderRepository;
import com.kasjan.order.repository.OrderStatusChainRepository;
import com.kasjan.order.service.KafkaCommandProducerService;
import com.kasjan.order.task.Tasks;
import com.kasyan.common.commands.CheckRestaurantAvailabilityCommand;
import com.kasyan.common.commands.FindCourierCommand;
import com.kasyan.common.event.CourierAssignedEvent;
import com.kasyan.common.event.GeneralOrderEvent;
import com.kasyan.common.model.OrderStatus;
import io.micronaut.transaction.annotation.Transactional;
import jakarta.inject.Singleton;
import java.time.Clock;
import java.time.Duration;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;

@Slf4j
@Singleton
public class OrderOrchestrator {

  private final KafkaCommandProducerService commandProducerService;
  private final OrderRepository orderRepository;
  private final OrderStatusChainRepository orderStatusChainRepository;
  private final OrderDishRepository orderDishRepository;
  private final OrderCourierRepository orderCourierRepository;
  private final Clock clock;
  private final Scheduler scheduler;

  public OrderOrchestrator(
      final KafkaCommandProducerService commandProducerService,
      final OrderRepository orderRepository,
      final OrderStatusChainRepository orderStatusChainRepository,
      final OrderDishRepository orderDishRepository, final OrderCourierRepository orderCourierRepository,
      final Clock clock,
      final Scheduler scheduler
  ) {
    this.commandProducerService = commandProducerService;
    this.orderRepository = orderRepository;
    this.orderStatusChainRepository = orderStatusChainRepository;
    this.orderDishRepository = orderDishRepository;
    this.orderCourierRepository = orderCourierRepository;
    this.clock = clock;
    this.scheduler = scheduler;
  }

  @Transactional
  public void handleOrderEvent(final GeneralOrderEvent event) {
    final var type = event.getType();
    final var id = event.getId();
    final var orderOpt = orderRepository.findByIdForUpdate(id);
    if (orderOpt.isEmpty()) {
      log.warn("Order not found by id: {}", id);
      throw new IllegalStateException("Order not found by id: " + id);
    }
    final var order = orderOpt.get();
    switch (type) {
      case PAYMENT_AUTHORIZED -> handlePaymentValidated(order);
      case PAYMENT_VALIDATION_FAILED -> handlePaymentValidationFailed(order);
      case RESTAURANT_AVAILABILITY_CHECKED -> handleRestaurantAvailabilityChecked(order);
      // TODO: restaurant not available
      case COURIER_ASSIGNED -> handleCourierAssigned(order, (CourierAssignedEvent) event);
      case COURIER_UNASSIGNED -> handleCourierUnAssigned(order);
      case COURIER_TOOK_ORDER -> {

      }
      // TODO: courier founded
      // TODO: courier took delivery
      // TODO: delivered
      // TODO: cancelled_by_client
      default -> {

      }
    }
  }

  private void handlePaymentValidated(final Order order) {
    final var id = order.getId();
    log.info("Payment for order {} has been validated", id);
    if (isTerminalOrManualReview(order)) {
      return;
    }
    saveOrderStatus(order, OrderStatus.PAYMENT_AUTHORIZED);
    final var orderDishes = orderDishRepository.findByOrderId(order.getId());

    final var command = new CheckRestaurantAvailabilityCommand(
        id,
        order.getUserId(),
        order.getRestaurantId(),
        orderDishes.stream()
            .map(d -> new CheckRestaurantAvailabilityCommand.Dish(d.getDishId(), d.getQuantity()))
            .toList()
    );
    commandProducerService.sendCommand(command);
    scheduler.schedule(
        Tasks.CHECK_RESTAURANT_VALIDATED,
        id,
        id,
        Duration.ofMinutes(5)
    );
  }

  private void handlePaymentValidationFailed(final Order order) {
    log.info("Payment for order {} has been failed", order.getId());

    if (order.getStatus() == OrderStatus.PAYMENT_AUTHORIZED) {
      log.info("Order {} already has status PAYMENT_AUTHORIZED", order.getId());
      return;
    }

    if (order.getStatus() == OrderStatus.PAYMENT_AUTHORIZATION_FAILED) {
      log.info("Order {} already has status PAYMENT_AUTHORIZATION_FAILED", order.getId());
      return;
    }

    saveOrderStatus(order, OrderStatus.PAYMENT_AUTHORIZATION_FAILED);
  }

  private void handleRestaurantAvailabilityChecked(final Order order) {
    final var id = order.getId();
    log.info("Order {} validated in restaurant {}", id, order.getRestaurantId());
    saveOrderStatus(order, OrderStatus.RESTAURANT_CHECKED);

    final var findCourierCommand = new FindCourierCommand(id, order.getUserId(), order.getRestaurantId(), null);
    commandProducerService.sendCommand(findCourierCommand);
  }

  private void handleCourierAssigned(final Order order, final CourierAssignedEvent event) {
    final var orderId = order.getId();
    MDC.put("courierId", event.getCourierId());
    log.info("Order {} assigned to courier {}", orderId, event.getCourierId());
    if (isTerminalOrManualReview(order)) {
      return;
    }

    boolean isAlreadyAssigned = orderCourierRepository.findByOrderId(orderId)
        .stream()
        .anyMatch(oc -> oc.getCourierId().equals(event.getCourierId()) && oc.isAssigned());

    if (isAlreadyAssigned && (order.getStatus() == OrderStatus.COURIER_ASSIGNED || order.getStatus() == OrderStatus.COURIER_TOOK_DELIVERY)) {
      log.info("Courier assigned. Ignoring");
      return;
    }

    saveOrderStatus(order, OrderStatus.COURIER_ASSIGNED);
    OrderCourier orderCourier = new OrderCourier();
    orderCourier.setOrderId(orderId);
    orderCourier.setCourierId(event.getCourierId());
    orderCourier.setAssigned(true);
    orderCourier.setCreatedAt(clock.instant());

    final var orderCourierId = orderCourierRepository.save(orderCourier);
    orderRepository.assignCourier(orderId, orderCourierId);
    scheduler.schedule(
        Tasks.CHECK_COURIER_TOOK_ORDER,
        orderCourierId,
        orderCourierId,
        Duration.ofMinutes(10)
    );
  }

  private void handleCourierUnAssigned(final Order order) {
    final var orderId = order.getId();
    if (isTerminalOrManualReview(order)) {
      return;
    }

    log.info("Find new courier for order {}", orderId);
    final var findCourierCommand = new FindCourierCommand(orderId, order.getUserId(), order.getRestaurantId(), null);

    commandProducerService.sendCommand(findCourierCommand);
  }

  private void saveOrderStatus(final Order order, final OrderStatus status) {
    order.setStatus(status);
    orderRepository.updateStatus(order.getId(), status);

    final var chain = new OrderStatusChain();
    chain.setOrderId(order.getId());
    chain.setStatus(status);
    chain.setCreatedAt(clock.instant());
    orderStatusChainRepository.save(chain);
  }

  private boolean isTerminalOrManualReview(final Order order) {
    final var orderId = order.getId();
    final var status = order.getStatus();
    if (status.isTerminal()) {
      log.info("Order {} already has terminal status", orderId);
      return true;
    }
    if (status == OrderStatus.COURIER_ASSIGNED) {
      log.info("Courier already assigned to order {}", orderId);
      return true;
    }

    return false;
  }
}
