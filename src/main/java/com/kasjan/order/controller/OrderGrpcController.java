package com.kasjan.order.controller;

import com.kasjan.command.proto.Order;
import com.kasjan.command.proto.OrderServiceGrpc;
import com.kasjan.common.MdcConstants;
import com.kasjan.common.model.Location;
import com.kasjan.order.model.OrderDto;
import com.kasjan.order.service.OrderService;
import io.grpc.stub.StreamObserver;
import io.micronaut.security.annotation.Secured;
import jakarta.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import net.logstash.logback.argument.StructuredArguments;
import org.slf4j.MDC;

@Slf4j
@Singleton
public class OrderGrpcController extends OrderServiceGrpc.OrderServiceImplBase {

  private final OrderService orderService;

  public OrderGrpcController(final OrderService orderService) {
    this.orderService = orderService;
  }

  @Override
  @Secured("order:create")
  public void createOrder(
      final Order.CreateOrderCommand request,
      final StreamObserver<Order.CreateOrderCommandResponse> responseObserver
  ) {
    try {
      // TODO: validate request
      // TODO: handle commandId
      MDC.put(MdcConstants.X_RAY_ID, request.getXRayId());
      log.info("Received order request with amount: {}", request.getAmount());
      final var order = orderService.create(
          new OrderDto(
              null,
              null,
              request.getAmount(),
              request.getCurrency(),
              request.getAccountId(),
              request.getRestaurantId(),
              null,
              null,
              new Location(request.getDeliveryLocation().getLatitude(), request.getDeliveryLocation().getLongitude()),
              new Location(request.getPickUpLocation().getLatitude(), request.getPickUpLocation().getLongitude()),
              xRayId(request)
          )
      );
      log.info("Created order with id: {}", StructuredArguments.kv(MdcConstants.ORDER_ID, order.getId()));

      responseObserver.onNext(
          Order.CreateOrderCommandResponse.newBuilder()
              .setId(order.getId())
              .setAccountId(order.getAccountId())
              .setRestaurantId(order.getRestaurantId())
              .setAmount(order.getAmount())
              .setCurrency(order.getCurrency())
              .setOrderStatus(order.getStatus().name())
              .setSuccess(true)
              .build()
      );
    } catch (final Exception e) {
      log.error("Failed to create order", e);
      responseObserver.onNext(
          Order.CreateOrderCommandResponse.newBuilder()
              .setSuccess(false)
              .setErrorMsg(e.getMessage())
              .build()
      );
    } finally {
      MDC.clear();
    }

    responseObserver.onCompleted();
  }

  private String xRayId(final Order.CreateOrderCommand request) {
    if (!request.getXRayId().isBlank()) {
      return request.getXRayId();
    }
    return MDC.get(MdcConstants.X_RAY_ID);
  }
}
