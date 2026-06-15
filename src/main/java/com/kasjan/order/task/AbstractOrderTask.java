package com.kasjan.order.task;

import com.kasjan.flow.Handler;
import com.kasjan.model.Context;
import com.kasjan.common.Headers;
import org.slf4j.MDC;

public abstract class AbstractOrderTask implements Handler<OrderTask> {

  @Override
  public Class<OrderTask> dataClazz() {
    return OrderTask.class;
  }

  protected OrderTask start(final Context<OrderTask> context) {
    final var data = context.getData();
    if (data != null && data.getXRayId() != null) {
      MDC.put(Headers.X_RAY_ID, data.getXRayId());
    }
    return data;
  }

  protected void finish() {
    MDC.remove(Headers.X_RAY_ID);
  }
}
