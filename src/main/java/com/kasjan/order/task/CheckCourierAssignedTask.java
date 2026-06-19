package com.kasjan.order.task;

import com.kasjan.common.commands.CancelOrderCommand;
import com.kasjan.common.model.OrderStatus;
import com.kasjan.flow.Finish;
import com.kasjan.model.Context;
import com.kasjan.order.kafka.KafkaProducer;
import com.kasjan.order.repository.OrderRepository;
import io.micronaut.transaction.annotation.Transactional;
import jakarta.inject.Singleton;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Singleton
public class CheckCourierAssignedTask extends AbstractOrderTask {

  private final OrderRepository orderRepository;
  private final KafkaProducer kafkaProducer;

  public CheckCourierAssignedTask(final OrderRepository orderRepository, final KafkaProducer kafkaProducer) {
    this.orderRepository = orderRepository;
    this.kafkaProducer = kafkaProducer;
  }

  @Override
  @Transactional
  public Finish handle(final Context<OrderTask> context) {
    try {
      final var data = start(context);
      final var orderOpt = orderRepository.findByIdForUpdate(data.getOrderId());
      if (orderOpt.isEmpty()) {
        log.warn("Order not found by id: {}", data.getOrderId());
        return new Finish.Success();
      }
      final var order = orderOpt.get();
      if (order.getStatus().isTerminal()) {
        log.info("Order {} finished with status {}", order.getId(), order.getStatus());
        return new Finish.Success();
      }
      if (order.getStatus() == OrderStatus.COURIER_ASSIGNED) {
        log.info("Order {} already has courier assigned", order.getId());
        return new Finish.Success();
      }
      kafkaProducer.sendOrderCommand(new CancelOrderCommand(order.getId(), "Order not assigned to courier"));

      return new Finish.Success();
    } finally {
      finish();
    }
  }
}
