package com.kasjan.order.task;

import com.kasjan.flow.Handler;

public abstract class AbstractOrderTask implements Handler<String> {

  @Override
  public Class<String> dataClazz() {
    return String.class;
  }
}
