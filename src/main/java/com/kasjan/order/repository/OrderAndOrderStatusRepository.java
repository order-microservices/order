package com.kasjan.order.repository;

import com.kasjan.order.entity.Order;
import com.kasjan.order.entity.OrderStatusChain;
import com.kasyan.common.model.OrderStatus;
import jakarta.inject.Singleton;
import java.time.Clock;

@Singleton
public class OrderAndOrderStatusRepository {
  private final Clock clock;
  private final OrderRepository orderRepository;
  private final OrderStatusChainRepository orderStatusChainRepository;

  public OrderAndOrderStatusRepository(
      final Clock clock,
      final OrderRepository orderRepository,
      final OrderStatusChainRepository orderStatusChainRepository
  ) {
    this.clock = clock;
    this.orderRepository = orderRepository;
    this.orderStatusChainRepository = orderStatusChainRepository;
  }

  public void updateStatus(final String orderId, final OrderStatus status) {
    orderRepository.updateStatus(orderId, status);

    OrderStatusChain chain = new OrderStatusChain();
    chain.setOrderId(orderId);
    chain.setStatus(status);
    chain.setCreatedAt(clock.instant());
    orderStatusChainRepository.save(chain);
  }

  public void save(final Order order) {
    orderRepository.save(order);

    OrderStatusChain chain = new OrderStatusChain();
    chain.setOrderId(order.getId());
    chain.setStatus(order.getStatus());
    chain.setCreatedAt(order.getCreatedAt());

    orderStatusChainRepository.save(chain);
  }

  public boolean isChainExists(final Order order, final OrderStatus status) {
    return orderStatusChainRepository.findAllByOrderId(order.getId(), order.getCreatedAt())
        .stream()
        .anyMatch(chain -> chain.getStatus() == status);
  }
}
