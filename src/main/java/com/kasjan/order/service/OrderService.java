package com.kasjan.order.service;

import com.kasjan.Scheduler;
import com.kasjan.order.entity.Order;
import com.kasjan.order.entity.OrderCourier;
import com.kasjan.order.kafka.KafkaProducer;
import com.kasjan.order.model.OrderDto;
import com.kasjan.order.repository.OrderAndOrderStatusRepository;
import com.kasjan.order.repository.OrderCourierRepository;
import com.kasjan.order.repository.OrderRepository;
import com.kasjan.order.task.OrderTask;
import com.kasjan.order.task.Tasks;
import com.kasyan.common.Headers;
import com.kasyan.common.commands.ValidatePaymentCommand;
import com.kasyan.common.event.CourierAssignedEvent;
import com.kasyan.common.event.CourierTookOrderEvent;
import com.kasyan.common.event.CourierUnassignedEvent;
import com.kasyan.common.event.PaymentValidatedEvent;
import com.kasyan.common.event.RestaurantCheckFailedEvent;
import com.kasyan.common.event.RestaurantCheckedEvent;
import com.kasyan.common.model.OrderStatus;
import io.micronaut.transaction.annotation.Transactional;
import jakarta.inject.Singleton;
import java.time.Clock;
import java.time.Duration;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;

@Slf4j
@Singleton
public class OrderService {

  private final OrderRepository orderRepository;
  private final OrderAndOrderStatusRepository orderAndOrderStatusRepository;
  private final Clock clock;
  private final Scheduler scheduler;
  private final KafkaProducer kafkaProducer;
  private final OrderCourierRepository orderCourierRepository;

  public OrderService(
      final OrderRepository orderRepository,
      final OrderAndOrderStatusRepository orderAndOrderStatusRepository,
      final Clock clock,
      final Scheduler scheduler,
      final KafkaProducer kafkaProducer,
      final OrderCourierRepository orderCourierRepository
  ) {
    this.orderRepository = orderRepository;
    this.orderAndOrderStatusRepository = orderAndOrderStatusRepository;
    this.clock = clock;
    this.scheduler = scheduler;
    this.kafkaProducer = kafkaProducer;
    this.orderCourierRepository = orderCourierRepository;
  }

  @Transactional
  public OrderDto create(final OrderDto orderDto) {
    // TODO: validate
    // TODO: save into DB
    // TODO: send into topic
    final var order = new Order();
    final String id = UUID.randomUUID().toString();
    log.info("New order with id {}", id);
    order.setId(id);
    order.setUserId(orderDto.userId());
    order.setStatus(OrderStatus.NEW);
    order.setAmount(orderDto.amount());
    order.setCurrency(orderDto.currency());
    order.setRestaurantId(orderDto.restaurantId());
    order.setCreatedAt(clock.instant());
    orderAndOrderStatusRepository.save(order);

    final var command = new ValidatePaymentCommand(
        id,
        orderDto.userId(),
        order.getAmount()
    );
    // TODO: SagaCommandPublisher
    kafkaProducer.sendPaymentCommand(command, MDC.get(Headers.X_RAY_ID)); // TODO: send create order command ?
    scheduleCheckPaymentAuthorizedTask(order.getId());

    return new OrderDto(
        id,
        OrderStatus.NEW,
        orderDto.amount(),
        orderDto.currency(),
        orderDto.userId(),
        orderDto.restaurantId(),
        orderDto.dishId(),
        orderDto.deliveryTime(),
        orderDto.coordinate()
    );
  }

  private void scheduleCheckPaymentAuthorizedTask(final String orderId) {
    scheduler.schedule(
        Tasks.CHECK_ORDER_PAYMENT_AUTHORIZED,
        orderId,
        orderTask(orderId),
        Duration.ofSeconds(30)
    );
  }

  private OrderTask orderTask(final String orderId) {
    return new OrderTask(orderId, MDC.get(Headers.X_RAY_ID));
  }

  public boolean onPaymentValidated(final PaymentValidatedEvent event, final Order order) {
    final var orderId = event.getId();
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

  public boolean onRestaurantChecked(final RestaurantCheckedEvent event, final Order order) {
    final var orderId = event.getId();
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

  public boolean onRestaurantCheckFailed(final RestaurantCheckFailedEvent event, final Order order) {
    final var orderId = event.getId();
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

  public boolean onCourierAssigned(final CourierAssignedEvent event, final Order order) {
    final var orderId = event.getId();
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

  public boolean onUnassignedCourier(final CourierUnassignedEvent event, final Order order) {
    final var orderId = event.getId();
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

  public boolean onCourierTookDelivery(final CourierTookOrderEvent event, final Order order) {
    final var orderId = event.getId();
    if (isOrderCanNotBeHandled(order)) {
      return false;
    }

    final var orderCourierPresent = orderCourierRepository.findByOrderId(orderId)
        .stream()
        .filter(OrderCourier::isAssigned)
        .anyMatch(oc -> oc.getCourierId().equals(event.getCourierId()));
    if (order.getStatus() == OrderStatus.COURIER_ASSIGNED && orderCourierPresent) {
      orderAndOrderStatusRepository.updateStatus(orderId, OrderStatus.COURIER_TOOK_DELIVERY);
      scheduler.schedule(
          Tasks.CHECK_ORDER_DELIVERED,
          orderId,
          orderTask(orderId),
          Duration.ofMinutes(60)
      );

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

  private boolean isOrderCanNotBeHandled(final Order order) {
    final var status = order.getStatus();
    if (status.isTerminal()) {
      log.warn("Order {} is already finished", order.getId());
      return true;
    }
    return false;
  }
}
