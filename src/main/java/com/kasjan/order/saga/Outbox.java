package com.kasjan.order.saga;

import com.kasjan.command.proto.Command;
import com.kasjan.command.proto.Courier;
import com.kasjan.command.proto.Payment;
import com.kasjan.command.proto.Restaurant;
import com.kasjan.common.model.Location;
import com.kasjan.common.event.OrderEvent;
import com.kasjan.order.entity.Order;
import com.kasjan.order.task.TaskScheduler;
import jakarta.inject.Singleton;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Singleton
public class Outbox {
  private final TaskScheduler scheduler;
  private final Clock clock;

  public Outbox(final TaskScheduler scheduler, final Clock clock) {
    this.scheduler = scheduler;
    this.clock = clock;
  }

  public void sendEvent(final OrderEvent event) {
    scheduler.sendEvent(event);
  }

  public void sendValidatePaymentCommand(final Payment.PaymentCommand command) {
    scheduler.sendValidatePaymentCommand(command);
  }

  public void sendCancelOrderRequestedEvent(final String orderId, final Instant orderCreatedAt, final String reason, final String xRayId) {
    sendEvent(
        OrderEvent.orderCancelRequested(UUID.randomUUID().toString(), orderId, null, clock.instant(), orderCreatedAt)
            .withXRayId(xRayId)
    );
  }

  public void sendCheckRestaurantCommand(final Restaurant.ValidateRestaurantCommand command) {
    scheduler.sendValidateRestaurantCommand(command);
  }

  public void sendVoidPaymentCommand(final Order order, final String xRayId) {
    final var command = Payment.PaymentCommand.newBuilder()
        .setCommandId(UUID.randomUUID().toString())
        .setOrderId(order.getId())
        .setAccountId(order.getAccountId())
        .setType(com.kasjan.command.proto.Command.CommandType.VOID_PAYMENT)
        .setAmount(order.getAmount())
        .setXRayId(xRayId)
        .setCreatedAt(clock.instant().getEpochSecond());
    scheduler.sendVoidPaymentCommand(
        command.build()
    );
    scheduler.checkPaymentVoided(order.getId(), xRayId);
  }

  public void sendUnassignCourierCommand(final String orderId, final String courierId, final String accountId, final String xRayId) {
    final var command = Courier.UnassingCourierCommand.newBuilder()
        .setCommandId(UUID.randomUUID().toString())
        .setAccountId(accountId)
        .setOrderId(orderId)
        .setCourierId(courierId)
        .setType(com.kasjan.command.proto.Command.CommandType.UNASSIGN_COURIER)
        .setXRayId(xRayId);
    scheduler.sendUnassingCourierCommand(
        command.build()
    );
    scheduler.checkCourierUnassigned(orderId, xRayId);
  }

  public void sendCommandFindCourier(final Order order, final String xRayId) {
    final var commandId = UUID.nameUUIDFromBytes(
        String.format("%s:%s", order.getId(), order.getCreatedAt()).getBytes()
    ).toString();
    final var command = Courier.FindCouriersForOrderCommand.newBuilder()
        .setCommandId(commandId)
        .setOrderId(order.getId())
        .setAccountId(order.getAccountId())
        .setRestaurantId(order.getRestaurantId())
        .setType(com.kasjan.command.proto.Command.CommandType.ASSIGN_COURIER)
        .setXRayId(xRayId)
        .setCommandCreatedAtInMillis(clock.instant().toEpochMilli())
        .setOrderCreatedAtInMillis(order.getCreatedAt().toEpochMilli());
    if (order.getPickUpLocation() != null) {
      command.setPickUpLocation(toProto(order.getPickUpLocation()));
    }
    if (order.getDeliveryLocation() != null) {
      command.setDeliveryLocation(toProto(order.getDeliveryLocation()));
    }
    scheduler.sendCourierAssignCommand(
        command.build()
    );
  }

  private Command.Location toProto(final Location location) {
    return Command.Location.newBuilder()
        .setLatitude(location.latitude())
        .setLongitude(location.longitude())
        .build();
  }
}
