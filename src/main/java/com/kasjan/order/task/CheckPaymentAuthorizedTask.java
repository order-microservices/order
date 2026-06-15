package com.kasjan.order.task;

import com.kasjan.flow.Finish;
import com.kasjan.model.Context;
import com.kasjan.order.kafka.KafkaProducer;
import com.kasjan.order.repository.OrderAndOrderStatusRepository;
import com.kasjan.order.repository.OrderRepository;
import com.kasjan.common.Headers;
import com.kasjan.common.commands.CancelOrderCommand;
import com.kasjan.common.model.OrderStatus;
import io.micronaut.transaction.annotation.Transactional;
import jakarta.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;

@Slf4j
@Singleton
public class CheckPaymentAuthorizedTask extends AbstractOrderTask {

  private final KafkaProducer kafkaProducer;
  private final OrderRepository orderRepository;
  private final OrderAndOrderStatusRepository orderAndOrderStatusRepository;

  public CheckPaymentAuthorizedTask(
      final OrderRepository orderRepository,
      final OrderAndOrderStatusRepository orderAndOrderStatusRepository,
      final KafkaProducer kafkaProducer
  ) {
    this.orderRepository = orderRepository;
    this.orderAndOrderStatusRepository = orderAndOrderStatusRepository;
    this.kafkaProducer = kafkaProducer;
  }

  @Override
  @Transactional
  public Finish handle(final Context<OrderTask> context) {
    try {
      final var data = start(context);
      final var orderId = data.getOrderId();
      final var orderOpt = orderRepository.findByIdForUpdate(orderId);
      if (orderOpt.isEmpty()) {
        log.warn("Order not found by id: {}", orderId);
        return new Finish.Success();
      }
      final var order = orderOpt.get();
      if (order.getStatus().isTerminal()) {
        log.info("Order {} finished with status {}", orderId, order.getStatus());
        return new Finish.Success();
      }
      final var isPaymentAuthExists = orderAndOrderStatusRepository.isChainExists(order, OrderStatus.PAYMENT_AUTHORIZED);

      if (!isPaymentAuthExists) {
        log.info("Order {} not authorized", orderId);
        final var cancelOrderCommand = new CancelOrderCommand(orderId, "Order not authorized");
        kafkaProducer.sendOrderCommand(
            cancelOrderCommand,// TODO: reason enum
            MDC.get(Headers.X_RAY_ID)
        );
      }
      log.info("Order {} authorized. Ignoring", orderId);

      return new Finish.Success();
    } catch (final Exception e) {
      log.error("Failed to check order payment authorization", e);
      //TransactionAspectSupport.currentTransactionStatus().setRollbackOnly(); TODO: ?
      return new Finish.Failed();
    } finally {
      finish();
    }
  }
}
