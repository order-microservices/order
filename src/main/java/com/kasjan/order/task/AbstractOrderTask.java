package com.kasjan.order.task;

import com.kasjan.common.MdcConstants;
import com.kasjan.model.Context;
import org.slf4j.MDC;

public abstract class AbstractOrderTask implements WithTaskId<OrderTask> {

  @Override
  public Class<OrderTask> dataClazz() {
    return OrderTask.class;
  }

  protected OrderTask start(final Context<OrderTask> context) {
    final var data = context.getData();
    MDC.put(MdcConstants.X_RAY_ID, data.getXRayId());
    MDC.put(MdcConstants.ORDER_ID, data.getOrderId());

    return data;
  }

  protected void finish() {
    MDC.clear();
  }
}
