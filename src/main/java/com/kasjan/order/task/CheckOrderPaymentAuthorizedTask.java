package com.kasjan.order.task;

import com.kasjan.flow.Handler;
import com.kasjan.model.Context;
import com.kasjan.order.entity.Order;
import com.kasjan.order.entity.OrderStatusChain;
import com.kasjan.order.repository.OrderRepository;
import com.kasjan.order.repository.OrderStatusChainRepository;
import com.kasyan.common.model.OrderStatus;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class CheckOrderPaymentAuthorizedTask implements Handler<String> {

  private final OrderRepository orderRepository;
  private final OrderStatusChainRepository orderStatusChainRepository;
  private final Clock clock;

  @Override
  public boolean handle(final Context<String> context) {
    try {
      final var orderId = context.getData();
      final var orderOpt = orderRepository.findById(orderId);
      if (orderOpt.isEmpty()) {
        log.warn("Order not found by id: {}", orderId);
        return true;
      }
      final var order = orderOpt.get();
      final var isPaymentAuthExists = orderStatusChainRepository.findAllByOrderId(orderId, order.getCreatedAt())
          .stream()
          .anyMatch(chain -> chain.getStatus() == OrderStatus.PAYMENT_AUTHORIZED);

      if (!isPaymentAuthExists) {
        log.info("Order {} not authorized", orderId);
        setManualReview(order);
      }

      return true;
    } catch (final Exception e) {
      log.error("Failed to check order payment authorization", e);
      return false;
    }
  }

  @Override
  public Class<String> dataClazz() {
    return String.class;
  }

  private void setManualReview(final Order order) {
    order.setStatus(OrderStatus.MANUAL_REVIEW);
    orderRepository.save(order);

    final var chain = new OrderStatusChain();
    chain.setOrderId(order.getId());
    chain.setStatus(OrderStatus.MANUAL_REVIEW);
    chain.setCreatedAt(clock.instant());
    orderStatusChainRepository.save(chain);
  }
}
