package com.kasjan.order.task;

import com.kasjan.flow.Finish;
import com.kasjan.flow.Handler;
import com.kasjan.model.Context;
import com.kasjan.order.entity.Order;
import com.kasjan.order.entity.OrderStatusChain;
import com.kasjan.order.repository.OrderRepository;
import com.kasjan.order.repository.OrderStatusChainRepository;
import com.kasyan.common.model.OrderStatus;
import io.micronaut.transaction.annotation.Transactional;
import jakarta.inject.Singleton;
import java.time.Clock;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Singleton
public class CheckOrderPaymentAuthorizedTask implements Handler<String> {

  private final OrderRepository orderRepository;
  private final OrderStatusChainRepository orderStatusChainRepository;
  private final Clock clock;

  public CheckOrderPaymentAuthorizedTask(
      final OrderRepository orderRepository,
      final OrderStatusChainRepository orderStatusChainRepository,
      final Clock clock
  ) {
    this.orderRepository = orderRepository;
    this.orderStatusChainRepository = orderStatusChainRepository;
    this.clock = clock;
  }

  @Override
  @Transactional
  public Finish handle(final Context<String> context) {
    try {
      final var orderId = context.getData();
      final var orderOpt = orderRepository.findByIdForUpdate(orderId);
      if (orderOpt.isEmpty()) {
        log.warn("Order not found by id: {}", orderId);
        return new Finish.Success();
      }
      final var order = orderOpt.get();
      final var orderStatusChains = orderStatusChainRepository.findAllByOrderId(orderId, order.getCreatedAt());
      final var isPaymentAuthExists = orderStatusChains
          .stream()
          .anyMatch(chain -> chain.getStatus() == OrderStatus.PAYMENT_AUTHORIZED);
      final var isManualReviewExists = orderStatusChains
          .stream()
          .anyMatch(chain -> chain.getStatus() == OrderStatus.MANUAL_REVIEW);

      if (isManualReviewExists) {
        log.info("Order {} already has status MANUAL_REVIEW", orderId);
      }

      if (!isPaymentAuthExists && !isManualReviewExists) {
        log.info("Order {} not authorized", orderId);
        setManualReview(order);
      }

      return new Finish.Success();
    } catch (final Exception e) {
      log.error("Failed to check order payment authorization", e);
      //TransactionAspectSupport.currentTransactionStatus().setRollbackOnly(); TODO: ?
      return new Finish.Failed();
    }
  }

  @Override
  public Class<String> dataClazz() {
    return String.class;
  }

  private void setManualReview(final Order order) {
    order.setStatus(OrderStatus.MANUAL_REVIEW);
    orderRepository.updateStatus(order.getId(), OrderStatus.MANUAL_REVIEW);

    final var chain = new OrderStatusChain();
    chain.setOrderId(order.getId());
    chain.setStatus(OrderStatus.MANUAL_REVIEW);
    chain.setCreatedAt(clock.instant());
    orderStatusChainRepository.save(chain);
  }
}
