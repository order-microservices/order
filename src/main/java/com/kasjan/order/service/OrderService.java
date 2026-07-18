package com.kasjan.order.service;

import com.kasjan.command.proto.Command;
import com.kasjan.command.proto.Payment;
import com.kasjan.common.event.OrderEvent;
import com.kasjan.order.entity.Order;
import com.kasjan.order.entity.OrderCourier;
import com.kasjan.order.model.OrderDto;
import com.kasjan.order.repository.OrderAndOrderStatusRepository;
import com.kasjan.order.repository.OrderCourierRepository;
import com.kasjan.order.repository.OrderRepository;
import com.kasjan.order.saga.Outbox;
import com.kasjan.common.model.OrderStatus;
import io.micronaut.transaction.annotation.Transactional;
import jakarta.inject.Singleton;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Singleton
public class OrderService {

  private final OrderRepository orderRepository;
  private final OrderAndOrderStatusRepository orderAndOrderStatusRepository;
  private final Clock clock;
  private final Outbox outbox;
  private final OrderCourierRepository orderCourierRepository;

  public OrderService(
      final OrderRepository orderRepository,
      final OrderAndOrderStatusRepository orderAndOrderStatusRepository,
      final Clock clock,
      final Outbox outbox,
      final OrderCourierRepository orderCourierRepository
  ) {
    this.orderRepository = orderRepository;
    this.orderAndOrderStatusRepository = orderAndOrderStatusRepository;
    this.clock = clock;
    this.outbox = outbox;
    this.orderCourierRepository = orderCourierRepository;
  }

  @Transactional
  public Order create(final OrderDto orderDto) {
    final var order = new Order();
    order.setId(UUID.randomUUID().toString());
    order.setAccountId(orderDto.accountId());
    order.setStatus(OrderStatus.NEW);
    order.setAmount(orderDto.amount());
    order.setCurrency(orderDto.currency());
    order.setRestaurantId(orderDto.restaurantId());
    order.setCreatedAt(clock.instant());
    orderAndOrderStatusRepository.save(order);

    outbox.sendEvent(
        OrderEvent.orderCreated(
            UUID.randomUUID().toString(),
            order.getId(),
            order.getAccountId(),
            order.getCreatedAt()
        ).withXRayId(orderDto.xRayId())
    );
    final var command = Payment.PaymentCommand.newBuilder()
        .setCommandId(UUID.randomUUID().toString())
        .setOrderId(order.getId())
        .setAccountId(order.getAccountId())
        .setType(Command.CommandType.VALIDATE_PAYMENT)
        .setAmount(order.getAmount())
        .setXRayId(orderDto.xRayId());
    outbox.sendValidatePaymentCommand(command.build());

    return order;
  }

  public boolean onPaymentValidated(final OrderEvent event, final Order order) {
    final var orderId = event.getOrderId();
    if (isOrderCanNotBeHandled(order)) {
      return false;
    }

    final var isPayed = orderAndOrderStatusRepository.isChainExists(
        order,
        OrderStatus.PAYMENT_AUTHORIZED
    );
    if (!isPayed) {
      orderAndOrderStatusRepository.updateStatus(orderId, OrderStatus.PAYMENT_AUTHORIZED);
      return true;
    }

    return false;
  }

  public boolean onPaymentAuthorizationFailed(final Order order) {
    log.info("Payment for order {} has been failed", order.getId());
    if (isOrderCanNotBeHandled(order)) {
      return false;
    }

    if (order.getStatus() == OrderStatus.PAYMENT_AUTHORIZED) {
      log.info("Order {} already has status PAYMENT_AUTHORIZED", order.getId());
      return false;
    }

    if (order.getStatus() == OrderStatus.PAYMENT_AUTHORIZATION_FAILED) {
      log.info("Order {} already has status PAYMENT_AUTHORIZATION_FAILED", order.getId());
      return false;
    }

    orderAndOrderStatusRepository.updateStatus(order.getId(), OrderStatus.PAYMENT_AUTHORIZATION_FAILED);
    return true;
  }

  public boolean onRestaurantChecked(final OrderEvent event, final Order order) {
    final var orderId = event.getOrderId();
    final var restaurantId = event.getRestaurantId();
    if (isOrderCanNotBeHandled(order)) {
      return false;
    }

    if (!order.getRestaurantId().equals(restaurantId)) {
      log.info("Restaurant changed. Ignoring");
      return false;
    }

    final var isAlreadyChecked = orderAndOrderStatusRepository.isChainExists(
        order,
        OrderStatus.RESTAURANT_CHECKED
    );
    if (isAlreadyChecked) {
      log.info("Restaurant {} already checked", orderId);
      return false;
    }

    orderAndOrderStatusRepository.updateStatus(orderId, OrderStatus.RESTAURANT_CHECKED);
    return true;
  }

  public boolean onRestaurantCheckFailed(final OrderEvent event, final Order order) {
    final var orderId = event.getOrderId();
    final var restaurantId = event.getRestaurantId();
    if (isOrderCanNotBeHandled(order)) {
      return false;
    }
    if (order.getRestaurantId().equals(restaurantId) && order.getStatus() == OrderStatus.PAYMENT_AUTHORIZED) {
      orderAndOrderStatusRepository.updateStatus(orderId, OrderStatus.CANCELING);
      return true;
    }

    return false;
  }

  public boolean onCourierAssigned(final OrderEvent event, final Order order) {
    final var orderId = event.getOrderId();
    final var courierId = event.getCourierId();
    if (isOrderCanNotBeHandled(order)) {
      return false;
    }

    if (order.getStatus() == OrderStatus.COURIER_ASSIGNED) {
      log.info("Courier already assigned to order {}", orderId);
      return false;
    }

    if (order.getStatus() == OrderStatus.COURIER_TOOK_DELIVERY) {
      log.info("Courier already took delivery for order {}. Ignoring.", orderId);
      return false;
    }

    if (order.getStatus() == OrderStatus.RESTAURANT_CHECKED && order.getOrderCourierId() == null) {
      orderRepository.assignCourier(orderId, courierId);
      orderAndOrderStatusRepository.updateStatus(orderId, OrderStatus.COURIER_ASSIGNED);
      return true;
    }

    return false;
  }

  public boolean onUnassignedCourier(final OrderEvent event, final Order order) {
    final var orderId = event.getOrderId();
    final var courierId = event.getCourierId();
    if (isOrderCanNotBeHandled(order)) {
      return false;
    }

    final var orderCourierPresent = orderCourierRepository.findByOrderId(orderId)
        .stream()
        .filter(OrderCourier::isAssigned)
        .anyMatch(oc -> oc.getCourierId().equals(courierId));
    if (order.getStatus() == OrderStatus.COURIER_ASSIGNED && orderCourierPresent) {
      orderAndOrderStatusRepository.updateStatus(orderId, OrderStatus.COURIER_UNASSIGNED);
      orderCourierRepository.unassignCourier(order.getOrderCourierId());
      return true;
    }

    return false;
  }

  public boolean onCourierTookDelivery(final OrderEvent event, final Order order) {
    final var orderId = event.getOrderId();
    if (isOrderCanNotBeHandled(order)) {
      return false;
    }

    final var orderCourierPresent = orderCourierRepository.findByOrderId(orderId)
        .stream()
        .filter(OrderCourier::isAssigned)
        .anyMatch(oc -> oc.getCourierId().equals(event.getCourierId()));
    if (order.getStatus() == OrderStatus.COURIER_ASSIGNED && orderCourierPresent) {
      orderAndOrderStatusRepository.updateStatus(orderId, OrderStatus.COURIER_TOOK_DELIVERY);

      return true;
    }

    return false;
  }

  public boolean onPaymentVoided(final Order order) {
    if (isOrderCanNotBeHandled(order)) {
      return false;
    }
    if (order.getStatus() == OrderStatus.PAYMENT_AUTHORIZED || order.getStatus() == OrderStatus.CANCELING) {
      orderAndOrderStatusRepository.updateStatus(order.getId(), OrderStatus.PAYMENT_VOIDED);
      return true;
    }

    return false;
  }

  public boolean onOrderDelivered(final Order order) {
    if (isOrderCanNotBeHandled(order)) {
      return false;
    }
    if (order.getStatus() == OrderStatus.COURIER_TOOK_DELIVERY) {
      orderAndOrderStatusRepository.updateStatus(order.getId(), OrderStatus.DELIVERED);
      return true;
    }

    return false;
  }

  public void cancelOrder(final Order order) {
    orderAndOrderStatusRepository.updateStatus(order.getId(), OrderStatus.CANCELED);
  }

  public void cancelingOrder(final Order order) {
    orderRepository.canceling(order.getId());
    orderAndOrderStatusRepository.updateStatus(order.getId(), OrderStatus.CANCELING);
  }

  public void manualReview(final Order order) {
    orderAndOrderStatusRepository.updateStatus(order.getId(), OrderStatus.MANUAL_REVIEW);
  }

  public List<OrderCourier> findOrderCouriersById(final String id) {
    return orderCourierRepository.findByOrderId(id);
  }

  private boolean isOrderCanNotBeHandled(final Order order) {
    final var status = order.getStatus();
    if (status.isTerminal()) {
      log.warn("Order {} is already finished", order.getId());
      return true;
    }
    return false;
  }
}
