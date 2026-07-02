package com.kasjan.order.saga;

import com.kasjan.common.commands.CreateOrderCommand;
import com.kasjan.common.event.OrderEvent;
import com.kasjan.order.entity.Order;
import com.kasjan.order.entity.OrderCourier;
import com.kasjan.order.repository.OrderCourierRepository;
import com.kasjan.order.repository.OrderRepository;
import com.kasjan.order.service.OrderService;
import com.kasjan.order.task.TaskScheduler;
import com.kasjan.common.commands.CancelOrderCommand;
import com.kasjan.common.commands.GeneralOrderCommand;
import com.kasjan.common.model.OrderStatus;
import io.micronaut.transaction.annotation.Transactional;
import jakarta.inject.Singleton;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Singleton
public class OrderOrchestrator {

  private final OrderRepository orderRepository;
  private final OrderCourierRepository orderCourierRepository;
  private final OrderService orderService;
  private final SagaCommandPublisher sagaCommandPublisher;
  private final SagaEventPublisher sagaEventPublisher;
  private final TaskScheduler scheduler;

  public OrderOrchestrator(
      final OrderRepository orderRepository,
      final OrderCourierRepository orderCourierRepository,
      final OrderService orderService,
      final SagaCommandPublisher sagaCommandPublisher,
      final SagaEventPublisher sagaEventPublisher,
      final TaskScheduler scheduler
  ) {
    this.orderRepository = orderRepository;
    this.orderCourierRepository = orderCourierRepository;
    this.orderService = orderService;
    this.sagaCommandPublisher = sagaCommandPublisher;
    this.sagaEventPublisher = sagaEventPublisher;
    this.scheduler = scheduler;
  }

  @Transactional
  public void handleOrderCommand(final GeneralOrderCommand command) {
    switch (command.getType()) {
      case CREATE_ORDER -> handleCreateOrderCommand((CreateOrderCommand) command);
      case CANCEL_ORDER -> handleCancelOrderCommand((CancelOrderCommand) command);
      default -> throw new IllegalStateException("Unknown command: " + command.getType());
    }
  }

  @Transactional
  public void handleOrderEvent(final OrderEvent event) {
    final var type = event.getType();
    final var id = event.getId();
    final var order = findOrder(id);
    switch (type) {
      case PAYMENT_AUTHORIZED -> handlePaymentValidated(event, order);
      case PAYMENT_VALIDATION_FAILED -> handlePaymentValidationFailed(order);
      case PAYMENT_VOIDED -> handlePaymentVoided(order);
      case RESTAURANT_AVAILABILITY_CHECKED -> handleRestaurantAvailabilityChecked(event, order);
      case RESTAURANT_AVAILABILITY_CHECK_FAILED -> handleRestaurantAvailabilityFailed(event, order);
      case COURIER_ASSIGNED -> handleCourierAssigned(event, order);
      case COURIER_UNASSIGNED -> handleCourierUnassigned(event, order);
      case COURIER_TOOK_ORDER -> handleCourierTookDelivery(event, order);
      case ORDER_CANCELED -> log.info("Order {} canceled", id); // TODO: handler
      case ORDER_DELIVERED -> handleOrderDelivered(order);
      default -> throw new IllegalStateException("Unknown event: " + type);
    }
  }

  private Order findOrder(final String orderId) {
    final var orderOpt = orderRepository.findByIdForUpdate(orderId);
    if (orderOpt.isEmpty()) {
      log.warn("Order not found by id: {}", orderId);
      throw new IllegalStateException("Order not found by id: " + orderId);
    }
    return orderOpt.get();
  }

  private void handlePaymentValidated(final OrderEvent event, final Order order) {
    final var isCanBeMoved = orderService.onPaymentValidated(event, order);

    if (!isCanBeMoved) {
      return;
    }

    sagaCommandPublisher.checkRestaurant(order);
  }

  private void handlePaymentValidationFailed(final Order order) {
    final var isCanBeMoved = orderService.onPaymentAuthorizationFailed(order);
    if (isCanBeMoved) {
      sagaCommandPublisher.cancelOrder(order.getId(), "Payment validation failed");
    }
  }

  private void handleRestaurantAvailabilityChecked(final OrderEvent event, final Order order) {
    final var orderId = order.getId();
    log.info("Order {} validated in restaurant {}", orderId, order.getRestaurantId());
    final var isCanBeMoved = orderService.onRestaurantChecked(event, order);
    if (!isCanBeMoved) {
      return;
    }

    sagaCommandPublisher.findCourier(order);
  }

  private void handleRestaurantAvailabilityFailed(final OrderEvent event, final Order order) {
    final var isCanBeMoved = orderService.onRestaurantCheckFailed(event, order);
    if (!isCanBeMoved) {
      return;
    }

    sagaCommandPublisher.cancelOrder(order.getId(), "Restaurant is not available");
  }

  private void handleCourierAssigned(final OrderEvent event, final Order order) {
    final var orderId = event.getId();

    final var isCanBeMoved = orderService.onCourierAssigned(event, order);
    if (!isCanBeMoved) {
      return;
    }

    scheduler.checkCourierTookOrder(orderId);
  }

  private void handleCourierUnassigned(final OrderEvent event, final Order order) {
    final var orderId = order.getId();
    final var isCanBeMoved = orderService.onUnassignedCourier(event, order);
    if (!isCanBeMoved) {
      return;
    }

    if (order.isCanceling()) {
      log.info("Void payment for order {}", orderId);
      sagaCommandPublisher.voidPayment(order);
      return;
    }

    log.info("Find new courier for order {}", orderId);

    sagaCommandPublisher.findCourier(order);
  }

  private void handleCourierTookDelivery(final OrderEvent event, final Order order) {
    final var orderId = event.getId();
    final var isCanBeMoved = orderService.onCourierTookDelivery(event, order);
    if (!isCanBeMoved) {
      return;
    }

    scheduler.checkOrderDelivered(orderId);
  }

  private void handleOrderDelivered(final Order order) {
    final var isCanBeMoved = orderService.onOrderDelivered(order);
    if (isCanBeMoved) {
      final var orderCourier = orderService.findOrderCouriersById(order.getId())
          .stream()
          .filter(OrderCourier::isAssigned)
          .findFirst()
          .orElseThrow(() -> new IllegalStateException("Order courier not assigned"));
      sagaEventPublisher.orderDelivered(order.getId(), order.getAccountId(), order.getRestaurantId(), orderCourier.getCourierId(), order.getAmount());
    }
  }

  private void handlePaymentVoided(final Order order) {
    final var isCanBeMoved = orderService.onPaymentVoided(order);
    if (!isCanBeMoved) {
      return;
    }

    cancelSilently(order);
  }

  private void handleCreateOrderCommand(final CreateOrderCommand command) {
    final var id = command.getOrderId();
    orderRepository.findByIdForUpdate(id)
        .ifPresentOrElse(
            order -> log.warn("Order {} already exists. Ignoring", id),
            () -> {
              final var orderOpt = orderService.save(
                  id,
                  command.getAccountId(),
                  command.getRestaurantId(),
                  command.getAmount(),
                  command.getCurrency()
              );

              if (orderOpt.isPresent()) {
                final var order = orderOpt.get();
                sagaEventPublisher.orderCreated(order.getId(), order.getAccountId(), order.getCreatedAt());
                sagaCommandPublisher.validatePayment(id, command.getAccountId(), command.getAmount());
              }
            }
        );
  }

  private void handleCancelOrderCommand(final CancelOrderCommand command) {
    final var orderId = command.getOrderId();
    log.info("Canceling order {}. Reason: {}", orderId, command.getReason());
    final Order order = findOrder(orderId);
    final var status = order.getStatus();

    if (status.isTerminal()) {
      log.info("Order {} already finished with status {}", orderId, status);
      return;
    }

    if (status.isCanNotBeCancelled()) {
      log.info("Order {} can not be cancelled. Status: {}", orderId, status);
      return;
    }

    if (status.isCanBeCancelledSilently()) {
      cancelSilently(order);
      return;
    }

    orderService.cancelingOrder(order);
    if (status == OrderStatus.PAYMENT_AUTHORIZED || status == OrderStatus.COURIER_UNASSIGNED) {
      sagaCommandPublisher.voidPayment(order);
    } else if (status == OrderStatus.COURIER_ASSIGNED) {
      final var orderCourier = orderCourierRepository.findById(order.getOrderCourierId());
      sagaCommandPublisher.unassignCourier(orderId, orderCourier.getCourierId());
    } else {
      orderService.manualReview(order);
    }
  }

  private void cancelSilently(final Order order) {
    orderService.cancelOrder(order);
    sagaEventPublisher.orderCanceled(order.getId(), order.getAccountId(), order.getAmount());
  }
}
