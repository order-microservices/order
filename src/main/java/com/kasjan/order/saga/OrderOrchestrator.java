package com.kasjan.order.saga;

import com.kasjan.command.proto.Command;
import com.kasjan.command.proto.Restaurant;
import com.kasjan.common.MdcConstants;
import com.kasjan.common.event.OrderEvent;
import com.kasjan.order.entity.Event;
import com.kasjan.order.entity.Order;
import com.kasjan.order.entity.OrderCourier;
import com.kasjan.order.repository.EventsRepository;
import com.kasjan.order.repository.OrderCourierRepository;
import com.kasjan.order.repository.OrderRepository;
import com.kasjan.order.service.OrderService;
import com.kasjan.common.model.OrderStatus;
import com.kasjan.order.task.TaskScheduler;
import io.micronaut.transaction.annotation.Transactional;
import jakarta.inject.Singleton;
import java.time.Clock;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;

@Slf4j
@Singleton
public class OrderOrchestrator {

  private final OrderRepository orderRepository;
  private final OrderCourierRepository orderCourierRepository;
  private final OrderService orderService;
  private final Outbox outbox;
  private final EventsRepository eventsRepository;
  private final Clock clock;
  private final TaskScheduler taskScheduler;

  public OrderOrchestrator(
      final OrderRepository orderRepository,
      final OrderCourierRepository orderCourierRepository,
      final OrderService orderService,
      final Outbox outbox,
      final EventsRepository eventsRepository,
      final Clock clock, final TaskScheduler taskScheduler
  ) {
    this.orderRepository = orderRepository;
    this.orderCourierRepository = orderCourierRepository;
    this.orderService = orderService;
    this.outbox = outbox;
    this.eventsRepository = eventsRepository;
    this.clock = clock;
    this.taskScheduler = taskScheduler;
  }

  @Transactional
  public void handleOrderEvent(final OrderEvent event) {
    try {
      MDC.put(MdcConstants.X_RAY_ID, event.getXRayId());
      MDC.put(MdcConstants.ORDER_ID, event.getOrderId());
      final var isSaved = saveEvent(event);
      if (!isSaved) {
        log.debug("Event {} with type {} has been handled already", event.getEventId(), event.getType());
        return;
      }
      final var type = event.getType();
      final var id = event.getOrderId();
      final var order = findOrder(id);
      switch (type) {
        case PAYMENT_AUTHORIZED -> handlePaymentValidated(event, order);
        case PAYMENT_VALIDATION_FAILED -> handlePaymentValidationFailed(event, order);
        case PAYMENT_VOIDED -> handlePaymentVoided(event, order);
        case RESTAURANT_AVAILABILITY_CHECKED -> handleRestaurantAvailabilityChecked(event, order);
        case RESTAURANT_AVAILABILITY_CHECK_FAILED -> handleRestaurantAvailabilityFailed(event, order);
        case COURIER_ASSIGNED -> handleCourierAssigned(event, order);
        case COURIER_UNASSIGNED -> handleCourierUnassigned(event, order);
        case COURIER_TOOK_ORDER -> handleCourierTookDelivery(event, order);
        case ORDER_CREATED -> handleOrderCreated(event, order);
        case ORDER_CANCEL_REQUESTED -> handleRequestedCancelOrderEvent(event, order);
        case ORDER_CANCELED -> log.info("Order {} canceled", id); // TODO: handler
        case ORDER_DELIVERED -> handleOrderDelivered(event, order);
        case MANUAL_REVIEW_REQUESTED -> handleManualReviewRequested(order);
        default -> log.error("Unknown event type {}", type);
      }
    } finally {
      MDC.clear();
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

  private void handleOrderCreated(final OrderEvent event, final Order order) {
    log.info("Handle order created event for order: {}", order.getId());
    taskScheduler.checkPaymentAuthorized(order.getId(), event.getXRayId());
  }

  private void handlePaymentValidated(final OrderEvent event, final Order order) {
    final var isCanBeMoved = orderService.onPaymentValidated(event, order);

    if (!isCanBeMoved) {
      return;
    }

    taskScheduler.checkRestaurantValidated(order.getId(), event.getXRayId());
    final var command = Restaurant.ValidateRestaurantCommand.newBuilder()
        .setCommandId(UUID.randomUUID().toString())
        .setOrderId(order.getId())
        .setAccountId(order.getAccountId())
        .setRestaurantId(order.getRestaurantId())
        .setType(Command.CommandType.CHECK_RESTAURANT_AVAILABILITY)
        .setXRayId(event.getXRayId());
    outbox.sendCheckRestaurantCommand(command.build());
  }

  private void handlePaymentValidationFailed(final OrderEvent event, final Order order) {
    final var isCanBeMoved = orderService.onPaymentAuthorizationFailed(order);
    if (isCanBeMoved) {
      outbox.sendCancelOrderRequestedEvent(order.getId(), "Payment validation failed", event.getXRayId());
    }
  }

  private void handleRestaurantAvailabilityChecked(final OrderEvent event, final Order order) {
    final var orderId = order.getId();
    log.info("Order {} validated in restaurant {}", orderId, order.getRestaurantId());
    final var isCanBeMoved = orderService.onRestaurantChecked(event, order);
    if (!isCanBeMoved) {
      return;
    }

    taskScheduler.checkCourierAssigned(order.getId(), event.getXRayId());
    outbox.sendCommandFindCourier(order, event.getXRayId());
  }

  private void handleRestaurantAvailabilityFailed(final OrderEvent event, final Order order) {
    final var isCanBeMoved = orderService.onRestaurantCheckFailed(event, order);
    if (!isCanBeMoved) {
      return;
    }

    outbox.sendCancelOrderRequestedEvent(order.getId(), "Restaurant is not available", event.getXRayId());
  }

  private void handleCourierAssigned(final OrderEvent event, final Order order) {
    final var orderId = event.getOrderId();

    final var isCanBeMoved = orderService.onCourierAssigned(event, order);
    if (!isCanBeMoved) {
      return;
    }

    taskScheduler.checkCourierTookOrder(orderId, event.getXRayId());
  }

  private void handleCourierUnassigned(final OrderEvent event, final Order order) {
    final var orderId = order.getId();
    final var isCanBeMoved = orderService.onUnassignedCourier(event, order);
    if (!isCanBeMoved) {
      return;
    }

    log.info("Find new courier for order {}", orderId);
    outbox.sendCommandFindCourier(order, event.getXRayId());
  }

  private void handleCourierTookDelivery(final OrderEvent event, final Order order) {
    final var orderId = event.getOrderId();
    final var isCanBeMoved = orderService.onCourierTookDelivery(event, order);
    if (!isCanBeMoved) {
      return;
    }

    taskScheduler.checkOrderDelivered(orderId, event.getXRayId());
  }

  private void handleOrderDelivered(final OrderEvent event, final Order order) {
    final var isCanBeMoved = orderService.onOrderDelivered(order);
    if (isCanBeMoved) {
      final var orderCourier = orderService.findOrderCouriersById(order.getId())
          .stream()
          .filter(OrderCourier::isAssigned)
          .findFirst()
          .orElseThrow(() -> new IllegalStateException("Order courier not assigned"));
      outbox.sendEvent(
          OrderEvent.orderDelivered(
              order.getId(),
              order.getAccountId(),
              order.getRestaurantId(),
              orderCourier.getCourierId(),
              order.getAmount()
          ).withXRayId(event.getXRayId())
      );
    }
  }

  private void handleManualReviewRequested(final Order order) {
    log.info("Order {} manual review requested", order.getId());
    orderService.manualReview(order);
  }

  private void handlePaymentVoided(final OrderEvent event, final Order order) {
    final var isCanBeMoved = orderService.onPaymentVoided(order);
    if (!isCanBeMoved) {
      return;
    }

    cancelSilently(order, event.getXRayId());
  }

  private void handleRequestedCancelOrderEvent(final OrderEvent event, final Order order) {
    final var orderId = event.getOrderId();
    log.info("Canceling order {}", orderId);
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
      cancelSilently(order, event.getXRayId());
      return;
    }

    orderService.cancelingOrder(order);
    if (status == OrderStatus.PAYMENT_AUTHORIZED || status == OrderStatus.COURIER_UNASSIGNED) {
      outbox.sendVoidPaymentCommand(order, event.getXRayId());
    } else if (status == OrderStatus.COURIER_ASSIGNED) {
      final var orderCourier = orderCourierRepository.findById(order.getOrderCourierId());
      outbox.sendUnassignCourierCommand(orderId, orderCourier.getCourierId(), event.getXRayId());
    } else {
      outbox.sendEvent(OrderEvent.manualReviewRequested(orderId, order.getAccountId(), event.getXRayId()));
    }
  }

  private void cancelSilently(final Order order, final String xRayId) {
    orderService.cancelOrder(order);
    outbox.sendEvent(
        OrderEvent.orderCanceled(order.getId(), order.getAccountId(), order.getAmount()).withXRayId(xRayId)
    );
  }

  private boolean saveEvent(final OrderEvent event) {
    final var entity = new Event();
    entity.setEventId(event.getEventId());
    entity.setAggregateId(event.getOrderId());
    entity.setType(event.getType());
    entity.setCreatedAt(clock.instant());
    return eventsRepository.save(entity) == 1;
  }
}
