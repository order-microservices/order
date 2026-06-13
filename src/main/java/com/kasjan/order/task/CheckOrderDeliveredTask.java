package com.kasjan.order.task;

import com.kasjan.flow.Finish;
import com.kasjan.model.Context;
import com.kasjan.order.repository.OrderRepository;
import com.kasjan.order.service.KafkaCommandProducerService;
import com.kasyan.common.commands.CancelOrderCommand;
import io.micronaut.transaction.annotation.Transactional;
import jakarta.inject.Singleton;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Singleton
public class CheckOrderDeliveredTask extends AbstractOrderTask {

  private final OrderRepository orderRepository;
  private final KafkaCommandProducerService commandProducerService;

  public CheckOrderDeliveredTask(
      final OrderRepository orderRepository,
      final KafkaCommandProducerService commandProducerService
  ) {
    this.orderRepository = orderRepository;
    this.commandProducerService = commandProducerService;
  }

  @Override
  @Transactional(readOnly = true)
  public Finish handle(final Context<OrderTask> context) {
    try {
      final var data = start(context);
      final var orderId = data.getOrderId();
      final var orderOpt = orderRepository.findByIdForUpdate(orderId);
      if (orderOpt.isEmpty()) {
        return new Finish.Success();
      }
      final var order = orderOpt.get();
      if (order.getStatus().isTerminal()) {
        log.info("Order {} finished with status {}", orderId, order.getStatus());
        return new Finish.Success();
      }
      commandProducerService.sendCommand(
          new CancelOrderCommand(orderId, "Order was not delivered")
      );

      return new Finish.Success();
    } finally {
      finish();
    }
  }
}
