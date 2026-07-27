package com.kasjan.order.task.command;

import com.kasjan.common.MdcConstants;
import com.kasjan.common.event.OrderEvent;
import com.kasjan.flow.Finish;
import com.kasjan.model.Context;
import com.kasjan.order.kafka.KafkaProducer;
import com.kasjan.order.task.Tasks;
import com.kasjan.order.task.WithTaskId;
import jakarta.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;

@Slf4j
@Singleton
public class SendOrderEventTask implements WithTaskId<OrderEvent> {

  private final KafkaProducer kafkaProducer;

  public SendOrderEventTask(final KafkaProducer kafkaProducer) {
    this.kafkaProducer = kafkaProducer;
  }

  @Override
  public Tasks getTask() {
    return Tasks.OUTBOX_SEND_ORDER_EVENT;
  }

  @Override
  public Finish handle(final Context<OrderEvent> context) {
    try {
      MDC.put(MdcConstants.X_RAY_ID, context.getData().getXRayId());
      MDC.put(MdcConstants.ORDER_ID, context.getData().getOrderId());
      MDC.put(MdcConstants.EXT_ACCOUNT_ID, context.getData().getAccountId());
      log.info("Sending order event {}", context.getData().getOrderId());
      kafkaProducer.sendOrderEvent(context.getData());
      return Finish.SUCCESS;
    } finally {
      MDC.clear();
    }
  }

  @Override
  public Class<OrderEvent> dataClazz() {
    return OrderEvent.class;
  }
}
